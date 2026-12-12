package dev.ewnry.svc

import android.content.Context
import android.os.Process
import kotlinx.coroutines.*
import java.io.File
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import org.json.*

internal class RootTunnel(private val context:Context,private val port:Int,private val password:String,private val mtu:Int){
 @Volatile private var child:java.lang.Process?=null
 @Volatile private var closed=false
 private val messages=LinkedBlockingQueue<String>(64)
 private val ended=CompletableDeferred<Unit>()
 suspend fun awaitClosed(){ended.await()}
 private fun quote(value:String)="'"+value.replace("'","'\\''")+"'"
 suspend fun open()=withContext(Dispatchers.IO){
  check(!closed){"Root-подключение отменено"}
  val bin=File(context.applicationInfo.nativeLibraryDir,"libsvc-hev.so")
  check(bin.isFile){"Не найден компонент root-подключения"}
  val hash=java.security.MessageDigest.getInstance("SHA-256").digest(bin.readBytes()).joinToString(""){"%02x".format(it)}
  check(hash=="98d86dd1624552ae85a6430245f7a5b78818591f9a3444c85a9892d9e0960382"){"Повреждён компонент root-подключения"}
  val dir=File(context.filesDir,"root-session").apply{mkdirs()}
  val script=File(dir,"session.sh").apply{writeText(context.assets.open("root-tunnel.sh").bufferedReader().use{it.readText()}.replace("\r\n","\n"))}
  require(port in 1024..65535&&mtu in 1280..9000&&password.matches(Regex("[A-Za-z0-9_-]+")))
  val cfg=File(dir,"tunnel.yml").apply{writeText("""
   tunnel:
     name: svcroot0
     mtu: $mtu
     multi-queue: false
     ipv4: 172.30.0.1
     ipv6: 'fdfe:dcba:9876::1'
   socks5:
     address: 127.0.0.1
     port: $port
     udp: 'udp'
     username: svc
     password: '$password'
   misc:
     log-file: null
     log-level: error
     connect-timeout: 10000
  """.trimIndent()+"\n")}
  val split=UiStore(context,false)
  val uids=if(split.product=="SVC"&&split.splitApps!="all")SplitTunnel.rootUids(split)else emptyList()
  require(split.product!="SVC"||split.splitApps!="include"||uids.isNotEmpty()){"Выберите хотя бы одно приложение для VPN"}
  val splitMode=if(split.product=="SVC")split.splitApps else "all"
  val share=if(split.product=="SVC"&&LanSharing.enabled(split))LanSharing.downstream(split)else null
  val subnet=share?.let{a->require(a.prefix in 8..30);val bytes=java.net.InetAddress.getByName(a.address).address;val number=bytes.fold(0L){value,b->(value shl 8)or(b.toLong()and 255)};val mask=(0xffffffffL shl(32-a.prefix))and 0xffffffffL;val network=number and mask;(3 downTo 0).joinToString("."){((network shr(it*8))and 255).toString()}+"/${a.prefix}"}?:"-"
  val command=listOf("/system/bin/sh",script.absolutePath,bin.absolutePath,cfg.absolutePath,context.applicationInfo.uid.toString(),Process.myPid().toString(),splitMode,uids.joinToString(",").ifBlank{"-"},share?.device?:"-",subnet).joinToString(" ",transform=::quote)
  val process=listOf("su","/system/bin/su","/system/xbin/su","/sbin/su","/debug_ramdisk/su","/su/bin/su").firstNotNullOfOrNull{path->
   try{ProcessBuilder(path,"-c",command).redirectErrorStream(true).start()}catch(_:java.io.IOException){null}
  }?:error("Требуется root-доступ. Разрешите SVC в менеджере root.")
  child=process
  if(closed){process.outputStream.close();process.destroy();error("Root-подключение отменено")}
  Thread({try{process.inputStream.bufferedReader().useLines{lines->lines.forEach{line->if(!messages.offer(line.take(200))){messages.poll();messages.offer(line.take(200))}}}}catch(_:Exception){}finally{ended.complete(Unit)}},"svc-root-status").apply{isDaemon=true;start()}
  try{await("READY")}catch(e:Throwable){close();throw e}
 }
 suspend fun activate(){
  withContext(Dispatchers.IO){check(!closed);child?.outputStream?.apply{write("ACTIVATE\n".toByteArray());flush()}?:error("Root-подключение не запущено")}
  await("ACTIVE")
 }
 private suspend fun await(expected:String){
  try{withTimeout(35_000){
   while(true){
    val line=runInterruptible(Dispatchers.IO){messages.poll(1,TimeUnit.SECONDS)}
    if(line==expected)return@withTimeout
    if(line?.startsWith("ERROR")==true)error(when(line.substringAfter("ERROR ")){
     "root-session-busy","routing-table-busy","interface-busy"->"Root-подключение уже занято. Отключите другой туннель и повторите."
     "tunnel-helper-exited","tunnel-interface-missing"->"Root не разрешил создать туннель на этом устройстве."
     else->"Не удалось настроить root-подключение"
    })
    if(child?.isAlive!=true)error("Требуется root-доступ. Разрешите SVC в менеджере root.")
   }
  }}catch(e:TimeoutCancellationException){error("Не получен root-доступ. Разрешите SVC в менеджере root и повторите.")}
 }
 fun close(){
  closed=true
  child?.let{process->
   runCatching{process.outputStream.apply{write("STOP\n".toByteArray());flush();close()}}
   runCatching{if(!process.waitFor(5,TimeUnit.SECONDS))process.destroy()}
  };child=null
  File(context.filesDir,"root-session/tunnel.yml").delete()
 }
 companion object{
  fun config(source:String,port:Int,password:String):String{
   val c=JSONObject(source)
   val sniffing=c.optJSONArray("inbounds")?.optJSONObject(0)?.optJSONObject("sniffing")
   val inbound=JSONObject().put("tag","svc-tun").put("listen","127.0.0.1").put("port",port).put("protocol","socks").put("settings",JSONObject().put("auth","password").put("accounts",JSONArray().put(JSONObject().put("user","svc").put("pass",password))).put("udp",true).put("ip","127.0.0.1")).put("sniffing",JSONObject().put("enabled",true).put("routeOnly",true).put("destOverride",JSONArray(listOf("http","tls","quic"))))
   if(sniffing!=null)inbound.put("sniffing",JSONObject(sniffing.toString()))
   c.put("inbounds",JSONArray().put(inbound))
   if(!c.has("dns"))c.put("dns",JSONObject().put("servers",JSONArray().put("https://1.1.1.1/dns-query")))
   val out=c.getJSONArray("outbounds");var tag="svc-root-dns"
   while((0 until out.length()).any{out.getJSONObject(it).optString("tag")==tag})tag+="_"
   out.put(JSONObject().put("tag",tag).put("protocol","dns"))
   val route=c.optJSONObject("routing")?:JSONObject();val old=route.optJSONArray("rules")?:JSONArray()
   val rules=JSONArray().put(JSONObject().put("type","field").put("inboundTag",JSONArray().put("svc-tun")).put("port","53").put("outboundTag",tag))
   for(i in 0 until old.length())rules.put(old.get(i));route.put("rules",rules);c.put("routing",route)
   return c.toString()
  }
 }
}
