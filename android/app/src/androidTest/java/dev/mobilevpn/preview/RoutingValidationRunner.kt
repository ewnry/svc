package dev.mobilevpn.preview

import android.app.Instrumentation
import android.os.Bundle
import android.content.*
import org.json.*
import libv2ray.*

class RoutingValidationRunner:Instrumentation(){
 override fun onCreate(arguments:Bundle?){super.onCreate(arguments);start()}
 override fun onStart(){
  val result=Bundle();val context=targetContext
  try{
   go.Seq.setContext(context.applicationContext);Libv2ray.initCoreEnv(context.filesDir.absolutePath,"")
   val sourceStore=UiStore(context,restoreProfiles=false)
   val restored=ProfileRepository.restore(context,sourceStore.subscriptions.map{it.name})
   val source=ProfileRepository.config(sourceStore.selected)?:ProfileRepository.config(restored.first().id)!!
   val isolated=object:ContextWrapper(context){override fun getApplicationContext():Context=this;override fun getSharedPreferences(name:String,mode:Int)=super.getSharedPreferences("routing-validation-$name",mode)}
   val prefs=isolated.getSharedPreferences("ui-preview",0);prefs.edit().clear().commit()
   val settings=UiStore(isolated,restoreProfiles=false);settings.text("mode","Обход РФ")
   settings.addRule("svc-overlap.invalid","Напрямую");settings.addRule("svc-overlap.invalid","Через VPN");settings.addRule("svc-overlap.invalid","Заблокировать")
   settings.text("mode","Полный")
   val full=JSONObject(ConfigAssembler.build(source,settings)).getJSONObject("routing").getJSONArray("rules")
   check((0 until full.length()).none{val t=full.getJSONObject(it).optString("outboundTag");t.startsWith("svc-block")||t.startsWith("svc-direct")}){"Full mode contains a bypass"}
   settings.text("mode","Обход РФ")
   val outcomes=mutableListOf<String>()
   for(preset in RoutingPresets.all(settings)){
    settings.text("rfPreset",preset.id)
    val config=JSONObject(ConfigAssembler.build(source,settings,preset))
    val rules=config.getJSONObject("routing").getJSONArray("rules")
    val matched=(0 until rules.length()).map{rules.getJSONObject(it)}.filter{it.optJSONArray("domain")?.toString()?.contains("svc-overlap.invalid")==true}.map{r->val tag=r.optString("outboundTag");when{tag.startsWith("svc-block")->"block";tag.startsWith("svc-direct")->"direct";else->"proxy"}}
    check(matched==preset.order(settings)){"Priority mismatch"}
    check(config.getJSONObject("routing").getString("domainStrategy")=="IPIfNonMatch")
    config.put("inbounds",JSONArray())
    val core=Libv2ray.newCoreController(object:CoreCallbackHandler{override fun startup()=0L;override fun shutdown()=0L;override fun onEmitStatus(code:Long,status:String)=0L})
    try{core.startLoop(config.toString(),-1);check(core.isRunning)}finally{core.stopLoop()}
    outcomes.add(preset.id+":PASS")
   }
   val original=RoutingPresets.all(settings).first()
   val custom=original.snapshot(settings).put("id","custom-test").put("name","Проверка")
   RoutingPresets.save(settings,custom)
   check(RoutingPresets.all(UiStore(isolated,restoreProfiles=false)).any{it.id=="custom-test"})
   for(order in listOf("block,direct,proxy","block,proxy,direct","direct,block,proxy","direct,proxy,block","proxy,block,direct","proxy,direct,block")){
    settings.text("route:custom-test:order",order)
    val preset=RoutingPresets.all(settings).first{it.id=="custom-test"}
    val rules=JSONObject(ConfigAssembler.build(source,settings,preset)).getJSONObject("routing").getJSONArray("rules")
    val actual=(0 until rules.length()).map{rules.getJSONObject(it)}.filter{it.optJSONArray("domain")?.toString()?.contains("svc-overlap.invalid")==true}.map{val tag=it.optString("outboundTag");when{tag.startsWith("svc-block")->"block";tag.startsWith("svc-direct")->"direct";else->"proxy"}}
    check(actual.joinToString(",")==order){"Custom priority mismatch"}
   }
   RoutingPresets.delete(settings,"custom-test");check(RoutingPresets.all(settings).none{it.id=="custom-test"})
   outcomes.add("custom CRUD and all 6 orders:PASS")
   prefs.edit().clear().commit()
   result.putString("stream","PASS routing native geodata and conflict priority: "+outcomes.joinToString(","))
  }catch(e:Throwable){result.putString("stream","FAIL routing: "+e.message.orEmpty().replace(Regex("https?://\\S+"),"[URL]").replace(Regex("[A-Za-z0-9_+/=-]{36,}"),"[secret]").takeLast(900))}
  context.getSharedPreferences("vpn-diagnostics",0).edit().putString("routing-test",result.getString("stream")).commit()
  finish(-1,result)
 }
}
