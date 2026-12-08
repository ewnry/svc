package dev.mobilevpn.preview

import android.app.Instrumentation
import android.os.Bundle
import libv2ray.*
import org.json.*

class CoreSmokeRunner:Instrumentation(){
 override fun onCreate(arguments:Bundle?){super.onCreate(arguments);start()}
 override fun onStart(){
  val result=Bundle()
  try{
   val context=targetContext
   go.Seq.setContext(context.applicationContext)
   Libv2ray.initCoreEnv(context.filesDir.absolutePath,"")
   val version=Libv2ray.checkVersionX();check(version.isNotBlank())
   val sample="""{"remarks":"Smoke fixture","outbounds":[{"protocol":"freedom","tag":"direct"}]}"""
   check(ProfileRepository.parse("smoke-fixture",sample).size==1)
   check(runCatching{ProfileRepository.parse("smoke-fixture","[]")}.isFailure)
   check(runCatching{ProfileRepository.parse("smoke-fixture","{\"outbounds\":[]}")}.isFailure)
   val vless=SubscriptionDecoder.decode("vless://00000000-0000-4000-8000-000000000001@example.com:443?security=tls&type=grpc&serviceName=test#Test")
   check(vless.getJSONObject(0).getJSONArray("outbounds").getJSONObject(0).getJSONObject("streamSettings").getString("network")=="grpc")
   check(SubscriptionDecoder.decode(android.util.Base64.encodeToString("trojan://test@example.com:443#Test".toByteArray(),android.util.Base64.NO_WRAP)).length()==1)
   check(runCatching{SubscriptionDecoder.decode("vless://invalid@example.com:443")}.isFailure)
   val key=android.util.Base64.encodeToString(ByteArray(32){(it+1).toByte()},android.util.Base64.NO_WRAP)
   val wg=SubscriptionDecoder.decode("[Interface]\nPrivateKey = $key\nAddress = 10.1.1.2/32\n[Peer]\nPublicKey = $key\nEndpoint = 192.0.2.1:51820\nAllowedIPs = 0.0.0.0/0\nPersistentKeepalive = 25")
   check(wg.getJSONObject(0).getJSONArray("outbounds").getJSONObject(0).getString("protocol")=="wireguard")
   check(runCatching{SubscriptionDecoder.decode("[Interface]\nPostUp = forbidden")}.isFailure)
   val name="smoke-test-only";SecureLinks.save(context,name,sample);check(SecureLinks.load(context,name)==sample)
   context.getSharedPreferences("subscription-links",0).edit().remove(name).commit()
   val controller=Libv2ray.newCoreController(object:CoreCallbackHandler{override fun startup()=0L;override fun shutdown()=0L;override fun onEmitStatus(code:Long,status:String)=0L})
   try{controller.startLoop(sample,-1);check(controller.isRunning)}finally{controller.stopLoop()}
   check(!controller.isRunning)
   val prefs=context.getSharedPreferences("ui-preview",0)
   val sources=JSONArray(prefs.getString("subscriptions","[]"));var sourceName:String?=null
   for(i in 0 until sources.length()){val candidate=sources.getString(i);if(SecureLinks.load(context,candidate)?.startsWith("https://")==true){sourceName=candidate;break}}
   var live="No saved HTTPS subscription available"
   if(sourceName!=null){
    live=kotlinx.coroutines.runBlocking{ kotlinx.coroutines.withTimeout(150000){
     val batch=ProfileRepository.refresh(context,sourceName!!)
     check(batch.servers.isNotEmpty())
     val profile=ProfileRepository.config(batch.servers.first().id)!!
     val modes=listOf("default","double","keepalive")
     val outcomes=mutableListOf<String>()
     for(mode in modes){try{val value=ProbeEngine.run(context,profile,ProbeOptions("GET",mode,"https://www.gstatic.com/generate_204",1,"latency"));outcomes.add(mode+":"+(if(value.millis!=null)"PASS"else"NO_RESPONSE"))}catch(_:Throwable){outcomes.add(mode+":NO_RESPONSE")}}
     val head=runCatching{ProbeEngine.run(context,profile,ProbeOptions("HEAD","default","https://www.gstatic.com/generate_204",1,"latency"))}.getOrNull()
     val internet=runCatching{ProbeEngine.run(context,profile,ProbeOptions("REAL","default","https://www.gstatic.com/generate_204",1,"latency"))}.getOrNull()
     val dead="""{"outbounds":[{"tag":"proxy","protocol":"vless","settings":{"vnext":[{"address":"192.0.2.1","port":443,"users":[{"id":"00000000-0000-4000-8000-000000000001","encryption":"none"}]}]},"streamSettings":{"network":"tcp","security":"tls","tlsSettings":{"serverName":"example.com"}}}]}"""
     val cancelStart=android.os.SystemClock.elapsedRealtime()
     try{kotlinx.coroutines.withTimeout(750){ProbeEngine.run(context,dead,ProbeOptions("GET","default","https://www.gstatic.com/generate_204",1,"latency"))};error("Probe did not cancel")}catch(_:kotlinx.coroutines.TimeoutCancellationException){}
     check(android.os.SystemClock.elapsedRealtime()-cancelStart<5000)
     "Subscription profiles="+batch.servers.size+"; proxy GET "+outcomes.joinToString(",")+"; HEAD="+(head?.millis!=null)+"; multi-site="+(internet?.report?.lineSequence()?.firstOrNull()?:"failed")+"; cancellation=PASS"

    }}
   }
   result.putString("stream","PASS: native core $version; JSON/VLESS/Trojan/base64/WireGuard parser validation; encrypted storage; core start/stop. No VPN interface opened. $live")
   finish(android.app.Activity.RESULT_OK,result)
  }catch(e:Throwable){result.putString("stream","FAIL: "+e.javaClass.simpleName);finish(android.app.Activity.RESULT_CANCELED,result)}
 }
}
