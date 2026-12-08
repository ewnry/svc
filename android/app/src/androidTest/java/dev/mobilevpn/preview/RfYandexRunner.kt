package dev.mobilevpn.preview

import android.app.Instrumentation
import android.os.Bundle
import android.content.*
import java.net.*
import java.io.*
import javax.net.ssl.*
import libv2ray.*
import org.json.*

class RfYandexRunner:Instrumentation(){
 override fun onCreate(args:Bundle?){super.onCreate(args);start()}
 override fun onStart(){
  val report=mutableListOf<String>();val c=targetContext
  try{
   val original=UiStore(c,false);val servers=ProfileRepository.restore(c,original.subscriptions.map{it.name});val source=ProfileRepository.config(original.selected)?:ProfileRepository.config(servers.first().id)!!
   val isolated=object:ContextWrapper(c){override fun getApplicationContext():Context=this;override fun getSharedPreferences(name:String,mode:Int)=super.getSharedPreferences("rf-yandex-$name",mode)}
   val dst=isolated.getSharedPreferences("ui-preview",0);val edit=dst.edit().clear()
   for((k,v) in c.getSharedPreferences("ui-preview",0).all)when(v){is String->edit.putString(k,v);is Boolean->edit.putBoolean(k,v);is Int->edit.putInt(k,v);is Long->edit.putLong(k,v);is Float->edit.putFloat(k,v);is Set<*>->edit.putStringSet(k,v.filterIsInstance<String>().toSet())};edit.commit()
   for(kind in listOf("current-rf","basic-rf")){
    val settings=UiStore(isolated,false);settings.text("mode",if(kind=="full")"Полный"else"Обход РФ");settings.toggle("expert",kind!="basic-rf"&&original.expert)
    val cfg=JSONObject(ConfigAssembler.build(source,settings));val port=ServerSocket(0,1,InetAddress.getByName("127.0.0.1")).use{it.localPort}
    cfg.put("inbounds",JSONArray().put(JSONObject().put("tag","svc-tun").put("listen","127.0.0.1").put("port",port).put("protocol","socks").put("settings",JSONObject().put("auth","noauth").put("udp",true).put("ip","127.0.0.1")).put("sniffing",JSONObject().put("enabled",true).put("routeOnly",true).put("destOverride",JSONArray(listOf("http","tls","quic"))))))
    cfg.put("stats",JSONObject());cfg.put("policy",JSONObject().put("system",JSONObject().put("statsOutboundUplink",true).put("statsOutboundDownlink",true)))
    val core=Libv2ray.newCoreController(object:CoreCallbackHandler{override fun startup()=0L;override fun shutdown()=0L;override fun onEmitStatus(code:Long,status:String)=0L})
    try{
     core.startLoop(cfg.toString(),-1)
     for(host in listOf("ya.ru","yandex.ru","gosuslugi.ru","vk.com","mail.ru","ozon.ru","wildberries.ru","sberbank.ru","www.wikipedia.org","github.com","www.gstatic.com","api.ipify.org")){
      val address:String?=null
      for(target in listOfNotNull(host,address)){
       core.queryAllOutboundTrafficStats()
       val answer=runCatching{https(port,host,target)}.fold({it},{it.javaClass.simpleName+":"+it.message?.take(70)})
       val stats=core.queryAllOutboundTrafficStats();val tags=stats.split(';').mapNotNull{entry->val p=entry.split(',');if(p.size==3&&(p[2].toLongOrNull()?:0)>0)when{p[0].startsWith("svc-direct")->"direct";p[0].startsWith("svc-block")->"block";else->"proxy/dns"}else null}.distinct()
       report.add("$kind $host ${if(target==host)"domain"else"IP+SNI"}: $answer tags=$tags")
      }
     }
    }finally{core.stopLoop()}
    c.getSharedPreferences("vpn-diagnostics",0).edit().putString("rf-yandex-audit",report.joinToString("\n")).commit()
   }
  }catch(e:Throwable){report.add("FAIL "+e.javaClass.simpleName+": "+e.message?.take(100))}
  val out=Bundle();out.putString("stream",report.joinToString("\n"));c.getSharedPreferences("vpn-diagnostics",0).edit().putString("rf-yandex-audit",report.joinToString("\n")).commit();finish(-1,out)
 }
 private fun socket(port:Int)=Socket("127.0.0.1",port).apply{soTimeout=8000;getOutputStream().write(byteArrayOf(5,1,0));check(getInputStream().read()==5&&getInputStream().read()==0)}
 private fun exact(input:InputStream,n:Int)=ByteArray(n).also{var at=0;while(at<n){val read=input.read(it,at,n-at);check(read>0);at+=read}}
 private fun bound(input:InputStream):Pair<String,Int>{val head=exact(input,4);check(head[1].toInt()==0){"SOCKS "+head[1]};val host=when(head[3].toInt()){1->InetAddress.getByAddress(exact(input,4)).hostAddress!!;3->String(exact(input,input.read()));4->InetAddress.getByAddress(exact(input,16)).hostAddress!!;else->error("SOCKS address")};val p=exact(input,2);return host to ((p[0].toInt()and 255)*256+(p[1].toInt()and 255))}
 private fun https(port:Int,host:String,target:String):String{
  val s=socket(port)
  s.use{
   val bytes=target.toByteArray();s.getOutputStream().write(byteArrayOf(5,1,0,3,bytes.size.toByte())+bytes+byteArrayOf(1,-69));bound(s.getInputStream())
   val ssl=(SSLSocketFactory.getDefault() as SSLSocketFactory).createSocket(s,host,443,true) as SSLSocket
   ssl.use{it.soTimeout=8000;it.sslParameters=it.sslParameters.apply{endpointIdentificationAlgorithm="HTTPS"};it.startHandshake();it.outputStream.write("GET / HTTP/1.1\r\nHost: $host\r\nConnection: close\r\n\r\n".toByteArray());return it.inputStream.bufferedReader().readLine().orEmpty()}
  }
 }
 private fun dns(port:Int,host:String):List<String>{
  socket(port).use{s->
   s.getOutputStream().write(byteArrayOf(5,3,0,1,0,0,0,0,0,0));val endpoint=bound(s.getInputStream())
   DatagramSocket().use{udp->udp.soTimeout=8000
    val query=byteArrayOf(0x12,0x34,1,0,0,1,0,0,0,0,0,0)+host.split('.').flatMap{listOf(it.length.toByte())+it.toByteArray().toList()}.toByteArray()+byteArrayOf(0,0,1,0,1)
    val data=byteArrayOf(0,0,0,1,1,1,1,1,0,53)+query;udp.send(DatagramPacket(data,data.size,InetAddress.getByName(endpoint.first),endpoint.second))
    val receive=DatagramPacket(ByteArray(4096),4096);udp.receive(receive);val b=receive.data;val offset=when(b[3].toInt()){1->10;4->22;else->7+(b[4].toInt()and 255)}
    check((b[offset+3].toInt()and 15)==0){"DNS rcode "+(b[offset+3].toInt()and 15)}
    val count=(b[offset+6].toInt()and 255)*256+(b[offset+7].toInt()and 255);var at=offset+12
    fun skip(){while(true){val n=b[at++].toInt()and 255;if(n==0)break;if(n and 192==192){at++;break};at+=n}}
    skip();at+=4;val addresses=mutableListOf<String>()
    repeat(count){skip();val type=(b[at].toInt()and 255)*256+(b[at+1].toInt()and 255);val len=(b[at+8].toInt()and 255)*256+(b[at+9].toInt()and 255);at+=10;if(type==1&&len==4)addresses.add(InetAddress.getByAddress(b.copyOfRange(at,at+4)).hostAddress!!);at+=len}
    return addresses
   }
  }
 }
}
