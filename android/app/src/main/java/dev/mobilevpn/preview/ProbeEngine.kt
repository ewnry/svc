package dev.mobilevpn.preview

import android.content.Context
import android.os.SystemClock
import kotlinx.coroutines.*
import libv2ray.*
import okhttp3.*
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.json.*
import java.io.IOException
import java.net.*
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

 data class ProbeOptions(val method:String,val mode:String,val url:String,val concurrency:Int,val display:String){
 companion object{fun from(store:UiStore)=ProbeOptions(store.preference("probeMethod","REAL"),(if(store.expert)store.preference("probeMode","default")else"default"),store.preference("probeUrl","https://www.gstatic.com/generate_204"),store.preference("probeConcurrency","4").toIntOrNull()?.coerceIn(1,16)?:4,store.preference("probeDisplay","latency"))}
 }
 data class ProbeResult(val millis:Int?,val failure:String?=null,val report:String?=null)
 object ProbeEngine{
 suspend fun run(context:Context,source:String,options:ProbeOptions):ProbeResult=withContext(Dispatchers.IO){
  when(options.method){"TCP"->tcp(source);"ICMP"->icmp(source);else->http(context,source,options)}
 }
 private fun endpoint(source:String):Pair<String,Int>{
  val out=JSONObject(source).getJSONArray("outbounds")
  for(i in 0 until out.length()){
   val o=out.getJSONObject(i);if(o.optString("protocol") in listOf("freedom","blackhole","dns"))continue
   val settings=o.optJSONObject("settings")?:continue
   for(field in listOf("vnext","servers")){val server=settings.optJSONArray(field)?.optJSONObject(0);if(server!=null&&server.optString("address").isNotBlank())return server.getString("address") to server.getInt("port")}
   if(settings.optString("address").isNotBlank())return settings.getString("address") to settings.getInt("port")
   settings.optJSONArray("peers")?.optJSONObject(0)?.optString("endpoint")?.takeIf{it.isNotBlank()}?.let{val uri=URI("udp://$it");return uri.host to uri.port}
  }
  error("Нет отдельного адреса для TCP/ICMP")
 }
 private suspend fun tcp(source:String):ProbeResult{
  val (host,port)=endpoint(source);require(port in 1..65535)
  val socket=Socket()
  return coroutineScope{
   val cleanup=launch(Dispatchers.IO,start=CoroutineStart.UNDISPATCHED){try{awaitCancellation()}finally{socket.close()}}
   try{val start=SystemClock.elapsedRealtimeNanos();socket.connect(InetSocketAddress(host,port),8000);ensureActive();ProbeResult(elapsed(start))}finally{cleanup.cancel();socket.close()}
  }
 }
 private suspend fun icmp(source:String):ProbeResult{
  val address=InetAddress.getAllByName(endpoint(source).first).first().hostAddress?:error("Нет IP")
  val process=ProcessBuilder("/system/bin/ping",if(address.contains(':'))"-6"else"-4","-n","-c","1","-W","5",address).redirectErrorStream(true).start()
  return coroutineScope{
   val cleanup=launch(Dispatchers.IO,start=CoroutineStart.UNDISPATCHED){try{awaitCancellation()}finally{process.destroy()}}
   try{val text=process.inputStream.bufferedReader().use{it.readText()};check(process.waitFor()==0){"ICMP не ответил"};ensureActive();val time=Regex("time[=<]([0-9.]+)").find(text)?.groupValues?.get(1)?.toDoubleOrNull()?:error("Нет времени ICMP");ProbeResult(time.toInt().coerceAtLeast(1))}finally{cleanup.cancel();process.destroy()}
  }
 }
 private fun elapsed(start:Long)=((SystemClock.elapsedRealtimeNanos()-start)/1_000_000).toInt().coerceAtLeast(1)
 private suspend fun http(context:Context,source:String,options:ProbeOptions):ProbeResult{
  val url=options.url.toHttpUrl();require(url.isHttps){"Проверочный URL должен быть HTTPS"}
  val config=JSONObject(source);ExpertConfig.transport(config,UiStore(context,restoreProfiles=false));config.put("log",JSONObject().put("loglevel","none"));config.remove("api");config.remove("metrics")
  val out=config.getJSONArray("outbounds");val proxy=(0 until out.length()).map{out.getJSONObject(it)}.first{it.optString("protocol") !in listOf("freedom","blackhole","dns")}
  if(proxy.optString("tag").isBlank())proxy.put("tag","svc-probe-proxy")
  val routing=config.optJSONObject("routing")?:JSONObject();val balancer=routing.optJSONArray("balancers")?.optJSONObject(0)?.optString("tag").orEmpty()
  val rule=JSONObject().put("type","field").put("network","tcp,udp");if(balancer.isNotBlank())rule.put("balancerTag",balancer)else rule.put("outboundTag",proxy.getString("tag"))
  routing.put("rules",JSONArray().put(rule));config.put("routing",routing)
  val port=ServerSocket(0,1,InetAddress.getByName("127.0.0.1")).use{it.localPort}
  config.put("inbounds",JSONArray().put(JSONObject().put("tag","svc-probe").put("listen","127.0.0.1").put("port",port).put("protocol","socks").put("settings",JSONObject().put("auth","noauth").put("udp",false))))
  CoreAssets.ensure(context);Libv2ray.initCoreEnv(context.filesDir.absolutePath,"")
  val core=Libv2ray.newCoreController(object:CoreCallbackHandler{override fun startup()=0L;override fun shutdown()=0L;override fun onEmitStatus(code:Long,status:String)=0L})
  val pool=ConnectionPool(if(options.mode=="keepalive")1 else 0,1,TimeUnit.MINUTES)
  val client=OkHttpClient.Builder().proxy(Proxy(Proxy.Type.SOCKS,InetSocketAddress("127.0.0.1",port))).connectionPool(pool).protocols(listOf(Protocol.HTTP_1_1)).connectTimeout(8,TimeUnit.SECONDS).readTimeout(8,TimeUnit.SECONDS).callTimeout(12,TimeUnit.SECONDS).followRedirects(false).followSslRedirects(false).build()
  try{
   core.startLoop(config.toString(),-1);currentCoroutineContext().ensureActive()
   if(options.method=="REAL"){
    val targets=listOf("https://www.gstatic.com/generate_204","https://cp.cloudflare.com/generate_204","https://ya.ru/","https://www.wikipedia.org/","https://api.ipify.org?format=json")
    val reports=mutableListOf<String>();val timings=mutableListOf<Int>();var ip="";var outside=false;var russian=false
    for(target in targets){
     currentCoroutineContext().ensureActive()
     val request=Request.Builder().url(target).get().header("Cache-Control","no-cache").header("Connection","close").build()
     try{
      var actualIp=""
      val ms=measure(client,request,"GET"){body->if(request.url.host=="api.ipify.org"){val value=JSONObject(body.toString(Charsets.UTF_8)).getString("ip");require(value.matches(Regex("[0-9a-fA-F:.]+"))&&value.length<=45);actualIp=value}}
      reports.add("${request.url.host}: $ms мс");timings.add(ms)
      if(actualIp.isNotEmpty())ip=actualIp
      if(request.url.host=="ya.ru")russian=true else if(request.url.host!="api.ipify.org")outside=true
     }catch(e:CancellationException){throw e}catch(_:Throwable){reports.add("${request.url.host}: нет корректного ответа")}
    }
    val complete=russian&&outside&&ip.isNotEmpty()
    val status=if(complete)"Интернет проверен"else if(timings.isNotEmpty())"Частичный доступ"else"Нет доступа"
    val report=status+"\n"+reports.joinToString("\n")+if(ip.isNotEmpty())"\nВнешний IP: $ip"else""
    return ProbeResult(if(timings.isNotEmpty())timings.sorted()[timings.size/2]else null,if(timings.isEmpty())"Нет доступа"else null,report)
   }
   val request= Request.Builder().url(url).method(if(options.method=="HEAD")"HEAD"else"GET",null).header("Cache-Control","no-cache").apply{if(options.mode!="keepalive")header("Connection","close")}.build()
   val first=measure(client,request,options.method)
   val value=if(options.mode in listOf("double","keepalive"))measure(client,request,options.method)else first
   return ProbeResult(value)
  }finally{
   client.dispatcher.cancelAll();pool.evictAll();client.dispatcher.executorService.shutdown()
   withContext(NonCancellable+Dispatchers.IO){runCatching{core.stopLoop()}}
  }
 }
 private suspend fun measure(client:OkHttpClient,request:Request,method:String,inspect:(ByteArray)->Unit={}):Int=suspendCancellableCoroutine{continuation->
  val start=SystemClock.elapsedRealtimeNanos();val call=client.newCall(request)
  continuation.invokeOnCancellation{call.cancel()}
  call.enqueue(object:Callback{
   override fun onFailure(call:Call,e:IOException){if(continuation.isActive)continuation.resumeWithException(e)}
   override fun onResponse(call:Call,response:Response){
    try{response.use{
     val expected=if(request.url.encodedPath.endsWith("generate_204"))204 else 200
     check(it.code==expected){"HTTP ${it.code}, ожидался $expected"}
     if(method=="GET"){
      val body=it.body?:error("Пустой ответ")
      val bytes=body.byteStream().readNBytes(1024*1024+1)
      check(bytes.size<=1024*1024){"Ответ больше 1 МБ"}
      if(expected==204)check(bytes.isEmpty()){ "Неверный ответ 204" }else check(bytes.isNotEmpty()){ "Пустое содержимое" };inspect(bytes)
     }
    };if(continuation.isActive)continuation.resume(elapsed(start))}catch(e:Throwable){if(continuation.isActive)continuation.resumeWithException(e)}
   }
  })
 }
 }
