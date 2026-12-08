package dev.mobilevpn.preview

import android.app.Instrumentation
import android.os.Bundle
import libv2ray.*
import org.json.*

class TunConfigRunner:Instrumentation(){
 override fun onCreate(arguments:Bundle?){super.onCreate(arguments);start()}
 override fun onStart(){
  val result=Bundle();var core:CoreController?=null
  try{
   val c=targetContext;go.Seq.setContext(c.applicationContext);Libv2ray.initCoreEnv(c.filesDir.absolutePath,"")
   val store=UiStore(c,restoreProfiles=false);val restored=ProfileRepository.restore(c,store.subscriptions.map{it.name});val source=ProfileRepository.config(store.selected)?:ProfileRepository.config(restored.first().id)!!
   val config=JSONObject(ConfigAssembler.build(source,store));config.put("inbounds",JSONArray())
   core=Libv2ray.newCoreController(object:CoreCallbackHandler{override fun startup()=0L;override fun shutdown()=0L;override fun onEmitStatus(code:Long,status:String)=0L})
   core.startLoop(config.toString(),-1)
   result.putString("stream","PASS assembled profile starts without TUN; mode="+store.mode+"; DNS="+store.dns)
  }catch(e:Throwable){
   val msg=e.message.orEmpty().replace(Regex("https?://\\S+"),"[URL]").replace(Regex("[0-9a-fA-F]{8}-[0-9a-fA-F-]{27,}"),"[UUID]").replace(Regex("[A-Za-z0-9_+/=-]{36,}"),"[secret]").takeLast(900)
   result.putString("stream","FAIL assembled profile: "+msg)
  }finally{runCatching{core?.stopLoop()}}
  finish(android.app.Activity.RESULT_OK,result)
 }
}
