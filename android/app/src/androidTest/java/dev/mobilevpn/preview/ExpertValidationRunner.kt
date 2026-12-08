package dev.mobilevpn.preview

import android.app.Instrumentation
import android.os.Bundle
import android.content.*
import org.json.*
import libv2ray.*

class ExpertValidationRunner:Instrumentation(){
 override fun onCreate(arguments:Bundle?){super.onCreate(arguments);start()}
 override fun onStart(){
  val result=Bundle();val context=targetContext
  try{
   go.Seq.setContext(context.applicationContext);Libv2ray.initCoreEnv(context.filesDir.absolutePath,"")
   val sourceStore=UiStore(context,restoreProfiles=false)
   val servers=ProfileRepository.restore(context,sourceStore.subscriptions.map{it.name})
   val isolated=object:ContextWrapper(context){override fun getApplicationContext():Context=this;override fun getSharedPreferences(name:String,mode:Int)=super.getSharedPreferences("expert-validation-$name",mode)}
   val prefs=isolated.getSharedPreferences("ui-preview",0);prefs.edit().clear().commit()
   val settings=UiStore(isolated,restoreProfiles=false);settings.toggle("expert",true)
   settings.text("mode","Полный");settings.text("expertMtu","1420");settings.text("expertBlockIPv6","true");settings.text("expertDnsCache","false");settings.text("expertDnsQuery","UseIP");settings.text("expertFragment","true");settings.text("expertNoise","true")
   val outcomes=mutableListOf<String>()
   for(protocol in listOf("vless","hysteria")){
    val server=servers.first{it.protocol.contains(protocol,true)}
    val source=ProfileRepository.config(server.id)!!
    val config=JSONObject(ConfigAssembler.build(source,settings))
    check(config.getJSONArray("inbounds").getJSONObject(0).getJSONObject("settings").getInt("mtu")==1420)
    check(config.getJSONObject("dns").getString("queryStrategy")=="UseIPv4")
    check(config.getJSONObject("dns").getBoolean("disableCache"))
    val out=config.getJSONArray("outbounds")
    val masks=(0 until out.length()).mapNotNull{out.getJSONObject(it).optJSONObject("streamSettings")?.optJSONObject("finalmask")}
    check(masks.any{it.optJSONArray(if(protocol=="vless")"tcp"else"udp")?.toString()?.contains(if(protocol=="vless")"fragment"else"noise")==true})
    config.put("inbounds",JSONArray())
    val core=Libv2ray.newCoreController(object:CoreCallbackHandler{override fun startup()=0L;override fun shutdown()=0L;override fun onEmitStatus(code:Long,status:String)=0L})
    try{core.startLoop(config.toString(),-1);check(core.isRunning)}finally{core.stopLoop()}
    settings.toggle("expert",false)
    val normal=JSONObject(ConfigAssembler.build(source,settings));check(normal.getJSONArray("inbounds").getJSONObject(0).getJSONObject("settings").getInt("mtu")==1500)
    settings.toggle("expert",true);outcomes.add(protocol+":PASS")
   }
   check(runCatching{ExpertConfig.range("200-10",1,4096)}.isFailure)
   prefs.edit().clear().commit()
   result.putString("stream","PASS expert MTU/IPv6/DNS/fragment/noise native config + basic-mode isolation: "+outcomes.joinToString(","))
  }catch(e:Throwable){result.putString("stream","FAIL expert: "+e.javaClass.simpleName+": "+e.message.orEmpty().replace(Regex("https?://\\S+"),"[URL]").replace(Regex("[A-Za-z0-9_+/=-]{36,}"),"[secret]").takeLast(900))}
  context.getSharedPreferences("vpn-diagnostics",0).edit().putString("expert-test",result.getString("stream")).commit();finish(-1,result)
 }
}
