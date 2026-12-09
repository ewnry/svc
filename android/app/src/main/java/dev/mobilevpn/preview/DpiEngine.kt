package dev.mobilevpn.preview

import android.content.Context
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import org.json.*
import java.io.File
import java.net.*
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

data class DpiStrategy(val id:String,val name:String,val origin:String,val args:List<String>,val engine:String="byedpi",val traffic:String="tcp")
object DpiCatalog{
 @Volatile private var cached:List<DpiStrategy>?=null
 fun all(context:Context):List<DpiStrategy> = cached?:synchronized(this){cached?:JSONArray(context.assets.open("dpi-strategies.json").bufferedReader().use{it.readText()}).let{a->List(a.length()){i->val o=a.getJSONObject(i);val args=o.getJSONArray("args");DpiStrategy(o.getString("id"),o.getString("name"),o.getString("origin"),List(args.length()){args.getString(it)},o.optString("engine","byedpi"),o.optString("traffic","tcp"))}}.also{cached=it}}
 fun available(store:UiStore)=all(store.appContext).filter{it.engine!="zapret2"||(store.dpiBackend=="Root"&&DpiRootAccess.granted)}
 fun selected(store:UiStore)=all(store.appContext).firstOrNull{it.id==store.dpiStrategy&&(it.engine!="zapret2"||store.dpiBackend=="Root")}?:all(store.appContext).first{it.engine!="zapret2"}
}
class DpiSession(private val context:Context,private val strategy:DpiStrategy):AutoCloseable{
 var port:Int=0;private set
 private var child:java.lang.Process?=null
 suspend fun open()=withContext(Dispatchers.IO){
  val bin=File(context.applicationInfo.nativeLibraryDir,"libsvc-byedpi.so")
  check(bin.isFile){"Не найден компонент DPI"}
  check(MessageDigest.getInstance("SHA-256").digest(bin.readBytes()).joinToString(""){"%02x".format(it)}=="48ebbbc3e76fef5d7f97ed404756a8db2c947287f9ec421671e09c7a269c6720"){"Повреждён компонент DPI"}
  require(strategy.args.none{it in listOf("-D","--daemon","-E","--transparent","-w","--pidfile","-i","--ip","-p","--port")})
  port=ServerSocket(0,1,InetAddress.getByName("127.0.0.1")).use{it.localPort}
  val script=synchronized(DpiCatalog){File(context.filesDir,"dpi-session-v1.sh").apply{if(!exists())writeText(context.assets.open("dpi-session.sh").bufferedReader().use{it.readText()}.replace("\r\n","\n"))}}
  val startupLog=File(context.cacheDir,"dpi-start-$port.log")
  val process=ProcessBuilder(listOf("/system/bin/sh",script.absolutePath,bin.absolutePath,"-i","127.0.0.1","-p",port.toString(),"-x","0")+strategy.args).redirectErrorStream(true).redirectOutput(startupLog).start();child=process
  try{withTimeout(4000){while(true){ensureActive();check(process.isAlive){"Стратегия не поддерживается ядром: exit ${process.exitValue()} "+runCatching{startupLog.readText().take(400)}.getOrDefault("")};if(runCatching{Socket().use{it.connect(InetSocketAddress("127.0.0.1",port),100)}}.isSuccess)break;delay(40)}}}catch(e:Throwable){close();throw e}
 }
 suspend fun awaitClosed()=withContext(Dispatchers.IO){child?.waitFor()}
 suspend fun check(store:UiStore,sites:List<DpiSite> = DpiSites.selected(store)):DpiResult=withContext(Dispatchers.IO){
  val localPort=ServerSocket(0,1,InetAddress.getByName("127.0.0.1")).use{it.localPort}
  val source=JSONObject(config(store))
  source.put("inbounds",JSONArray().put(JSONObject().put("tag","sdp-check").put("listen","127.0.0.1").put("port",localPort).put("protocol","socks").put("settings",JSONObject().put("auth","noauth").put("udp",false))))
  source.getJSONObject("routing").put("rules",JSONArray().put(JSONObject().put("type","field").put("network","tcp,udp").put("outboundTag","sdp")))
  libv2ray.Libv2ray.initCoreEnv(context.filesDir.absolutePath,"")
  val core=libv2ray.Libv2ray.newCoreController(object:libv2ray.CoreCallbackHandler{override fun startup()=0L;override fun shutdown()=0L;override fun onEmitStatus(code:Long,status:String)=0L})
  try{
   core.startLoop(source.toString(),-1);ensureActive()
   DpiSites.check(context,Proxy(Proxy.Type.SOCKS,InetSocketAddress("127.0.0.1",localPort)),sites)
  }finally{withContext(NonCancellable+Dispatchers.IO){runCatching{core.stopLoop()}}}
 }
 override fun close(){val p=child;child=null;runCatching{p?.outputStream?.apply{write("STOP\n".toByteArray());flush();close()}};if(p!=null&&!p.waitFor(1500,TimeUnit.MILLISECONDS)){p.destroy();if(!p.waitFor(500,TimeUnit.MILLISECONDS))p.destroyForcibly()}}
 fun config(store:UiStore):String{
  CoreAssets.ensure(context)
  val c=JSONObject().put("log",JSONObject().put("loglevel","none"))
  c.put("inbounds",JSONArray().put(JSONObject().put("tag","svc-tun").put("protocol","tun").put("settings",JSONObject().put("name","svc-tun").put("mtu",1500)).put("sniffing",JSONObject().put("enabled",true).put("routeOnly",NetworkAccess.directIpv6Available(context)).put("destOverride",JSONArray(listOf("http","tls"))))))
  c.put("outbounds",JSONArray().put(JSONObject().put("tag","sdp").put("targetStrategy",if(NetworkAccess.directIpv6Available(context))"UseIP"else"UseIPv4").put("protocol","socks").put("settings",JSONObject().put("servers",JSONArray().put(JSONObject().put("address","127.0.0.1").put("port",port))))).put(JSONObject().put("tag","sdp-direct").put("protocol","freedom")).put(JSONObject().put("tag","sdp-dns").put("protocol","dns")))
  c.put("dns",JSONObject().put("queryStrategy",if(NetworkAccess.directIpv6Available(context))"UseIP"else"UseIPv4").put("servers",JSONArray().put(store.preference("dpiDns","https+local://1.1.1.1/dns-query"))))
  c.put("routing",JSONObject().put("domainStrategy","AsIs").put("rules",JSONArray().put(JSONObject().put("type","field").put("port","53").put("outboundTag","sdp-dns")).put(JSONObject().put("type","field").put("ip",JSONArray(listOf("geoip:private"))).put("outboundTag","sdp-direct")).put(JSONObject().put("type","field").put("network","tcp,udp").put("outboundTag","sdp"))))
  return c.toString()
 }
}
data class DpiResult(val passed:Int,val total:Int,val millis:Long?,val error:String?=null,val protocol:String="HTTPS",val sites:List<DpiSiteResult> = emptyList())
object DpiChecks{
 val results=MutableStateFlow<Map<String,DpiResult>>(emptyMap());val current=MutableStateFlow<String?>(null);val done=MutableStateFlow(0);val total=MutableStateFlow(0)
 private val scope=CoroutineScope(SupervisorJob()+Dispatchers.IO);private var job:Job?=null;private var pending:Job?=null
 fun stop(){pending?.cancel();pending=null;job?.cancel()}
 suspend fun check(context:Context,s:DpiStrategy):DpiResult{
  if(s.engine=="tgws")return TgWsSession.check(context)
  if(s.engine=="zapret2"){
   if(VpnControl.active()){val settings=UiStore(context,false);if(settings.product=="SDP"&&DpiCatalog.selected(settings).id==s.id&&VpnStatus.state.value=="connected")return RootDpiSession.measure(context,s.traffic);return DpiResult(0,0,null,"Отключите подключение перед проверкой другой root-стратегии")}
   val root=RootDpiSession(context,s,probeOnly=true)
   return try{root.open();RootDpiSession.measure(context,s.traffic)}catch(e:CancellationException){throw e}catch(e:Exception){context.getSharedPreferences("vpn-diagnostics",0).edit().putString("dpi-root-check-error",e.stackTraceToString().take(1200)).apply();DpiResult(0,0,null,"Не удалось проверить root-стратегию")}finally{root.close()}
  }
  val session=DpiSession(context,s)
  return try{session.open();session.check(UiStore(context,false))}catch(e:CancellationException){throw e}catch(e:Exception){context.getSharedPreferences("vpn-diagnostics",0).edit().putString("dpi-check-error",e.stackTraceToString().take(1200)).apply();DpiResult(0,DpiSites.selected(UiStore(context,false)).size,null,"Не удалось запустить стратегию")}finally{session.close()}
 }
 fun run(store:UiStore,strategies:List<DpiStrategy>,auto:Boolean=false){
  if(job?.isCompleted==false){val old=job!!;old.cancel();pending?.cancel();if(strategies.size==1&&current.value!=strategies.first().id)pending=scope.launch{old.join();withContext(Dispatchers.Main){run(store,strategies,auto)}};return};val candidates=if(auto&&strategies.any{it.engine!="tgws"})strategies.filter{it.engine!="tgws"}else strategies;val allowed=candidates.filter{it.engine!="zapret2"||(store.dpiBackend=="Root"&&DpiRootAccess.granted)};val targets=if(auto)allowed.take(32)else allowed;done.value=0;total.value=targets.size
  job=scope.launch{try{var successes=0;var best:Pair<DpiStrategy,DpiResult>?=null
   for(s in targets){ensureActive();current.value=s.id;val result=check(store.appContext,s);ensureActive();results.value=results.value+(s.id to result);done.value++
    if(result.passed>0&&result.sites.none{it.control&&it.millis==null}&&(result.sites.none{!it.control}||result.sites.any{!it.control&&it.millis!=null})){if(result.passed==result.total)successes++;if(best==null||result.passed>best!!.second.passed||(result.passed==best!!.second.passed&&(result.millis?:Long.MAX_VALUE)<(best!!.second.millis?:Long.MAX_VALUE)))best=s to result}
    if(auto&&successes>=3)break
   }
   if(auto&&best!=null)withContext(Dispatchers.Main){store.text("dpiStrategy",best!!.first.id)}
  }finally{current.value=null}}
 }
}
