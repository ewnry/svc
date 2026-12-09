package dev.mobilevpn.preview
import android.content.Context
import android.os.Process
import kotlinx.coroutines.*
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
class RootDpiSession(private val context:Context,private val strategy:DpiStrategy,private val probeOnly:Boolean=false):AutoCloseable{
 private var child:java.lang.Process?=null
 private val messages=LinkedBlockingQueue<String>(64)
 private fun quote(value:String)="'"+value.replace("'","'\\''")+"'"
 suspend fun open()=withContext(Dispatchers.IO){
  val bin=File(context.applicationInfo.nativeLibraryDir,"libsvc-nfqws2.so")
  check(bin.isFile&&MessageDigest.getInstance("SHA-256").digest(bin.readBytes()).joinToString(""){"%02x".format(it)}=="9eb655ece579569741cf6514fcef4b71838660b0f346b4a43c04cbde2bfca280"){"Повреждён компонент zapret2"}
  val dir=File(context.filesDir,"dpi-root").apply{mkdirs()}
  fun extract(path:String){val names=context.assets.list(path).orEmpty();for(name in names){val asset="$path/$name";if(context.assets.list(asset).orEmpty().isNotEmpty())extract(asset)else{val target=File(dir,asset.removePrefix("dpi-root/"));target.parentFile?.mkdirs();context.assets.open(asset).use{input->target.outputStream().use{input.copyTo(it)}}}}}
  extract("dpi-root")
  val script=File(dir,"session.sh").apply{writeText(context.assets.open("dpi-root-session.sh").bufferedReader().use{it.readText()}.replace("\r\n","\n"))}
  val queue=40000+context.applicationInfo.uid%10000
  val command=mutableListOf(bin.absolutePath,"--qnum=$queue","--debug=0","--uid=${context.applicationInfo.uid}:${context.applicationInfo.uid}","--fwmark=0x40000000","--bind-fix4","--bind-fix6")
  fun mapped(argument:String)=argument.replace("@lua/","@${dir.absolutePath}/lua/").replace(":@bin/",":@${dir.absolutePath}/bin/").replace("=lists/","=${dir.absolutePath}/lists/")
  if(strategy.traffic=="preset"){
   require(strategy.args.all{it.startsWith("--")&&it.substringBefore('=') !in listOf("--uid","--user","--qnum","--fwmark","--daemon","--pidfile","--chdir")})
   command.addAll(strategy.args.map(::mapped))
  }else{
   for(name in listOf("zapret-lib.lua","zapret-antidpi.lua","zapret-auto.lua","zapret-obfs.lua","custom_funcs.lua","fakemultisplit.lua","fakemultidisorder.lua","zapret-multishake.lua","zapret-16kb.lua","zapret-wgobfs.lua","init_vars.lua"))command.add("--lua-init=@"+File(dir,"lua/$name").absolutePath)
   val blobs=org.json.JSONObject(File(dir,"blobs.json").readText());for(key in blobs.keys()){require(key.matches(Regex("[A-Za-z_][A-Za-z0-9_]*")));command.add(mapped("--blob=$key:"+blobs.getString(key)))}
   command.add(when(strategy.traffic){"http80"->"--filter-tcp=80";"tcp"->"--filter-tcp=443";"voice"->"--filter-udp=3478-3481,19302,50000-65535";else->"--filter-udp=443"})
   command.add("--out-range=-n10");command.add("--in-range=x")
   command.add(when(strategy.traffic){"http80"->"--payload=http_req";"tcp"->if(strategy.args.any{it.contains("syndata")})"--payload=empty,tls_client_hello"else"--payload=tls_client_hello";"voice"->"--payload=stun,dtls_client_hello,discord_ip_discovery";else->"--payload=quic_initial"})
   require(strategy.args.all{it.startsWith("--lua-desync=")});command.addAll(strategy.args)
  }
  val args=listOf("/system/bin/sh",script.absolutePath,context.applicationInfo.uid.toString(),Process.myPid().toString(),queue.toString(),strategy.traffic,ports(strategy,"tcp"),ports(strategy,"udp"),if(probeOnly)"1"else"0")+command
  val text=args.joinToString(" ",transform=::quote)
  val process=listOf("su","/system/bin/su","/debug_ramdisk/su").firstNotNullOfOrNull{path->try{ProcessBuilder(path,"-c",text).redirectErrorStream(true).start()}catch(_:java.io.IOException){null}}?:error("Требуется root-доступ")
  child=process
  Thread({runCatching{process.inputStream.bufferedReader().useLines{lines->lines.forEach{messages.offer(it.take(250))}}}},"sdp-root-status").apply{isDaemon=true;start()}
  try{withTimeout(15000){while(true){val line=runInterruptible{messages.poll(250,TimeUnit.MILLISECONDS)};if(line=="READY")break;if(line?.startsWith("ERROR")==true)error("Не удалось включить zapret2: "+line.substringAfter("ERROR "));check(process.isAlive){"zapret2 не запустился"}}}}catch(e:Throwable){close();throw e}
 }
 suspend fun awaitClosed()=withContext(Dispatchers.IO){child?.waitFor()}
 override fun close(){val p=child;child=null;runCatching{p?.outputStream?.apply{write("STOP\n".toByteArray());flush();close()}};if(p!=null&&!p.waitFor(5000,TimeUnit.MILLISECONDS)){p.destroy();if(!p.waitFor(1000,TimeUnit.MILLISECONDS))p.destroyForcibly()}}
 companion object{
  fun ports(strategy:DpiStrategy,protocol:String):String{
   val values=if(strategy.traffic=="preset")strategy.args.filter{it.startsWith("--filter-$protocol=")}.flatMap{it.substringAfter('=').split(',')}else when{
    protocol=="tcp"&&strategy.traffic=="tcp"->listOf("443")
    protocol=="tcp"&&strategy.traffic=="http80"->listOf("80")
    protocol=="udp"&&strategy.traffic=="udp"->listOf("443")
    protocol=="udp"&&strategy.traffic=="voice"->listOf("3478-3481","19302","50000-65535")
    else->emptyList()
   }
   if(values.any{it=="*"||it.startsWith("~")})return "1:65535"
   require(values.all{it.matches(Regex("[0-9]{1,5}(-[0-9]{1,5})?"))&&it.split('-').all{n->n.toInt() in 0..65535}})
   return values.distinct().joinToString(" "){it.replace('-',':')}
  }
  suspend fun health():Long=withContext(Dispatchers.IO){
   val client=okhttp3.OkHttpClient.Builder().connectTimeout(3,TimeUnit.SECONDS).readTimeout(3,TimeUnit.SECONDS).callTimeout(4,TimeUnit.SECONDS).build()
   try{for(url in listOf("https://www.gstatic.com/generate_204","https://cp.cloudflare.com/generate_204")){currentCoroutineContext().ensureActive();val start=android.os.SystemClock.elapsedRealtime();val call=client.newCall(okhttp3.Request.Builder().url(url).build());try{val okay=runInterruptible{call.execute().use{it.code==204}};if(okay)return@withContext android.os.SystemClock.elapsedRealtime()-start}catch(e:CancellationException){call.cancel();throw e}catch(_:Exception){}};-1L}finally{client.connectionPool.evictAll();client.dispatcher.executorService.shutdown()}
  }

  suspend fun measure(context:Context,traffic:String):DpiResult=withContext(Dispatchers.IO){
   if(traffic in listOf("tcp","preset"))return@withContext DpiSites.check(context)
   if(traffic=="udp")return@withContext QuicProbe.check(context)
   if(traffic=="voice")return@withContext StunProbe.check()
   val urls=if(traffic=="http80")listOf("http://www.youtube.com/","http://example.com/")else listOf("https://www.youtube.com/","https://discord.com/","https://www.wikipedia.org/")
   val start=android.os.SystemClock.elapsedRealtime();var count=0
   val client=okhttp3.OkHttpClient.Builder().connectTimeout(3,TimeUnit.SECONDS).readTimeout(3,TimeUnit.SECONDS).callTimeout(4,TimeUnit.SECONDS).followRedirects(false).build()
   try{for(url in urls){currentCoroutineContext().ensureActive();if(traffic=="http80"){
    val host=java.net.URI(url).host
    try{runInterruptible{java.net.Socket().use{socket->socket.soTimeout=3000;socket.connect(java.net.InetSocketAddress(host,80),3000);socket.getOutputStream().write("GET / HTTP/1.1\r\nHost: $host\r\nConnection: close\r\n\r\n".toByteArray());val line=socket.getInputStream().bufferedReader().readLine().orEmpty();if(line.matches(Regex("HTTP/1[.]?[01]? [23][0-9][0-9].*")))count++}}}catch(e:CancellationException){throw e}catch(_:Exception){}
   }else{val call=client.newCall(okhttp3.Request.Builder().url(url).header("Range","bytes=0-1023").build());try{runInterruptible{call.execute().use{if(it.code in 200..399)count++}}}catch(e:CancellationException){call.cancel();throw e}catch(_:Exception){}}}}finally{client.connectionPool.evictAll();client.dispatcher.executorService.shutdown()}
   DpiResult(count,urls.size,if(count>0)(android.os.SystemClock.elapsedRealtime()-start)/count else null,protocol=if(traffic=="http80")"HTTP"else"HTTPS")
  }
 }

}
