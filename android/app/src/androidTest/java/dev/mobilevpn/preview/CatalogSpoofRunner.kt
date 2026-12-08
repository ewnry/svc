package dev.mobilevpn.preview

import android.app.Instrumentation
import android.os.Bundle
import android.content.*
import org.json.*
import libv2ray.*
import kotlinx.coroutines.*
import java.io.File

class CatalogSpoofRunner:Instrumentation(){
 override fun onCreate(arguments:Bundle?){super.onCreate(arguments);start()}
 override fun onStart(){
  val result=Bundle();val context=targetContext;val fixture=File(context.cacheDir,"quattro-audit.json")
  val outcomes=mutableListOf<String>()
  try{
   val data=fixture.readText();val decoded=SubscriptionDecoder.decode(data)
   val profiles=(0 until decoded.length()).map{decoded.getJSONObject(it)}
   val real=profiles.filter{it.optString("remarks").contains("REALITY",true)}
   check(real.size==11){"Named REALITY count mismatch"}
   check(profiles.size==703){"Catalog size mismatch"}
   val selected=real.first();val hysteria=profiles.first{it.getJSONArray("outbounds").length()==1&&it.getJSONArray("outbounds").getJSONObject(0).optString("protocol")=="hysteria"}
   go.Seq.setContext(context.applicationContext);Libv2ray.initCoreEnv(context.filesDir.absolutePath,"")
   for((label,profile) in listOf("REALITY" to selected,"Hysteria2" to hysteria)){
    val core=Libv2ray.newCoreController(object:CoreCallbackHandler{override fun startup()=0L;override fun shutdown()=0L;override fun onEmitStatus(code:Long,status:String)=0L})
    try{core.startLoop(profile.toString(),-1);check(core.isRunning);outcomes.add("$label native config:PASS")}finally{core.stopLoop()}
    val probe=runCatching{runBlocking{withTimeoutOrNull(35_000){ProbeEngine.run(context,profile.toString(),ProbeOptions("GET","default","https://www.gstatic.com/generate_204",1,"latency"))}}}.getOrNull()
    outcomes.add("$label proxy HTTPS:"+if(probe?.millis!=null)"PASS"else"NO_RESPONSE")
   }
   val isolated=object:ContextWrapper(context){override fun getApplicationContext():Context=this;override fun getSharedPreferences(name:String,mode:Int)=super.getSharedPreferences("spoofer-audit-$name",mode)}
   val prefs=isolated.getSharedPreferences("ui-preview",0);prefs.edit().clear().commit()
   try{
    prefs.edit().putString(DeviceIdentity.prefix("A")+"subscriptionUserAgent","Quattro/1.0/Android").putString(DeviceIdentity.prefix("A")+"identityMode","Свой профиль").putString(DeviceIdentity.prefix("A")+"identityHwid","audit-hwid").putString(DeviceIdentity.prefix("A")+"identityOs","Windows").putString(DeviceIdentity.prefix("A")+"identityModel","Windows PC").commit()
    check(DeviceIdentity.userAgent(isolated,"A")=="Quattro/1.0/Android")
    check(DeviceIdentity.userAgent(isolated,"B")=="Happ/1.0")
    val a=DeviceIdentity.apply(isolated,okhttp3.Request.Builder().url("https://example.com"),"A").build()
    val b=DeviceIdentity.apply(isolated,okhttp3.Request.Builder().url("https://example.com"),"B").build()
    check(a.header("x-hwid")=="audit-hwid"&&a.header("x-device-os")=="Windows")
    check(b.header("x-hwid")==DeviceIdentity.originalId(context)&&b.header("x-device-os")=="Android")
    outcomes.add("per-subscription agent/device isolation:PASS")
   }finally{prefs.edit().clear().commit()}
   outcomes.add("703 profiles / 11 named REALITY:PASS")
  }catch(e:Throwable){outcomes.add("FAIL "+e.javaClass.simpleName+": "+e.message.orEmpty().replace(Regex("https?://\\S+"),"[URL]").replace(Regex("[A-Za-z0-9_+/=-]{30,}"),"[redacted]").take(150))}
  finally{fixture.delete()}
  val report=outcomes.joinToString("\n");context.getSharedPreferences("vpn-diagnostics",0).edit().putString("catalog-spoofer-test",report).commit()
  result.putString("stream",report);finish(-1,result)
 }
}
