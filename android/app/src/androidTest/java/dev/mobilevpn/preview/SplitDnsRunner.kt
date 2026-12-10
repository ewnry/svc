package dev.mobilevpn.preview

import android.app.Instrumentation
import android.content.*
import android.os.*
import libv2ray.*
import org.json.*

class SplitDnsRunner:Instrumentation(){
 override fun onCreate(args:Bundle?){super.onCreate(args);start()}
 override fun onStart(){
  val out=Bundle();val c=targetContext;val log=mutableListOf<String>()
  try{
   go.Seq.setContext(c.applicationContext);Libv2ray.initCoreEnv(c.filesDir.absolutePath,"")
   val isolated=object:ContextWrapper(c){override fun getApplicationContext():Context=this;override fun getSharedPreferences(n:String,m:Int)=super.getSharedPreferences("split-test-$n",m)}
   isolated.getSharedPreferences("ui-preview",0).edit().clear().commit()
   val s=UiStore(isolated,false);s.text("mode","Полный");s.toggle("lan",false)
   s.addRule("direct.example","Напрямую");s.addRule("block.example","Заблокировать");s.addRule("proxy.example","Через VPN")
   val source="""{"outbounds":[{"tag":"proxy","protocol":"socks","settings":{"servers":[{"address":"127.0.0.1","port":9}]}}]}"""
   var count=0
   for(p in DnsProfiles.all)for(t in listOf("doh","dot","plain")){
    if(t=="dot"&&p.dotHost==null)continue
    s.text("dns",p.id);s.text("dnsTransport",t)
    val config=JSONObject(ConfigAssembler.build(source,s));val rules=config.getJSONObject("routing").getJSONArray("rules")
    for((domain,tag) in listOf("direct.example" to "svc-direct","block.example" to "svc-block","proxy.example" to "proxy"))check((0 until rules.length()).map{rules.getJSONObject(it)}.first{it.optJSONArray("domain")?.toString()?.contains(domain)==true}.getString("outboundTag").startsWith(tag))
    if(t=="dot")check((0 until config.getJSONArray("outbounds").length()).map{config.getJSONArray("outbounds").getJSONObject(it)}.any{it.optJSONObject("streamSettings")?.optString("security")=="tls"&&it.getJSONObject("streamSettings").getJSONObject("tlsSettings").getBoolean("allowInsecure")==false})
    config.put("inbounds",JSONArray())
    val core=Libv2ray.newCoreController(object:CoreCallbackHandler{override fun startup()=0L;override fun shutdown()=0L;override fun onEmitStatus(code:Long,status:String)=0L})
    try{core.startLoop(config.toString(),-1);check(core.isRunning)}finally{core.stopLoop()};count++
   }
   log.add("$count DNS provider/transport configurations accepted by native core")
   for(provider in listOf("cloudflare","quad9"))for(transport in listOf("doh","dot")){
    s.text("dns",provider);s.text("dnsTransport",transport)
    val config=JSONObject(ConfigAssembler.build(source,s))
    config.getJSONArray("outbounds").getJSONObject(0).put("protocol","freedom").put("settings",JSONObject())
    val port=java.net.ServerSocket(0).use{it.localPort}
    config.put("inbounds",JSONArray().put(JSONObject().put("tag","svc-tun").put("listen","127.0.0.1").put("port",port).put("protocol","socks").put("settings",JSONObject().put("auth","noauth"))))
    val core=Libv2ray.newCoreController(object:CoreCallbackHandler{override fun startup()=0L;override fun shutdown()=0L;override fun onEmitStatus(code:Long,status:String)=0L})
    try{
     core.startLoop(config.toString(),-1)
     java.net.Socket(java.net.Proxy(java.net.Proxy.Type.SOCKS,java.net.InetSocketAddress("127.0.0.1",port))).use{socket->
      socket.soTimeout=12000;socket.connect(java.net.InetSocketAddress("1.1.1.1",53),8000)
      val query=byteArrayOf(0x12,0x34,1,0,0,1,0,0,0,0,0,0,7)+"example".toByteArray()+byteArrayOf(3)+"com".toByteArray()+byteArrayOf(0,0,1,0,1)
      val output=java.io.DataOutputStream(socket.getOutputStream());output.writeShort(query.size);output.write(query);output.flush()
      val input=java.io.DataInputStream(socket.getInputStream());val length=input.readUnsignedShort();check(length in 12..4096);val response=ByteArray(length);input.readFully(response)
      check(response[0]==0x12.toByte()&&response[1]==0x34.toByte()&&(response[3].toInt() and 15)==0&&(response[6].toInt()!=0||response[7].toInt()!=0)){"DNS answer invalid: $provider/$transport"}
     }
     log.add("$provider/$transport DNS answer verified")
    }finally{core.stopLoop()}
   }

   for(mode in listOf("Обход РФ","Белый список")){
    s.text("mode",mode);s.text("dns","quad9");s.text("dnsTransport","dot")
    val config=JSONObject(ConfigAssembler.build(source,s));config.put("inbounds",JSONArray())
    val core=Libv2ray.newCoreController(object:CoreCallbackHandler{override fun startup()=0L;override fun shutdown()=0L;override fun onEmitStatus(code:Long,status:String)=0L})
    try{core.startLoop(config.toString(),-1);check(core.isRunning)}finally{core.stopLoop()}
   }
   log.add("DoT with RF bypass and whitelist accepted by native core")
   for(bad in listOf("tls://host/path","tls://user:pass@host","https://host:0/dns-query","ftp://host"))check(runCatching{DnsAddress.normalize(bad)}.isFailure)
   val candidate=c.packageManager.getInstalledApplications(0).first{it.uid!=c.applicationInfo.uid&&it.uid>=10000&&c.packageManager.checkPermission(android.Manifest.permission.INTERNET,it.packageName)==android.content.pm.PackageManager.PERMISSION_GRANTED}
   s.text("splitApps","include");s.setSplitPackage(candidate.packageName,true)
   check(candidate.packageName in SplitTunnel.packages(s));check(c.packageName !in SplitTunnel.packages(s))
   val reload=UiStore(isolated,false);check(reload.splitApps=="include"&&candidate.packageName in reload.splitPackages)
   s.setSplitPackage(candidate.packageName,false);check(SplitTunnel.packages(s).isEmpty())
   log.add("site rule actions in Full mode; app selection persistence; invalid DNS rejected")
   out.putString("stream","PASS "+log.joinToString("; "))
  }catch(e:Throwable){out.putString("stream","FAIL ${e.javaClass.simpleName}: ${e.message?.take(350)}")}
  finish(0,out)
 }
}
