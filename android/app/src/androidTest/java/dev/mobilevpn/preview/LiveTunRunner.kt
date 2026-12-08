package dev.mobilevpn.preview

import android.app.Instrumentation
import android.os.*
import android.content.Intent

class LiveTunRunner:Instrumentation(){
 override fun onCreate(arguments:Bundle?){super.onCreate(arguments);start()}
 override fun onStart(){
  val result=Bundle();val context=targetContext
  if(android.net.VpnService.prepare(context)!=null){result.putString("stream","SKIP: Android VPN consent required");finish(-1,result);return}
  val cm=context.getSystemService(android.net.ConnectivityManager::class.java)
  if(cm.allNetworks.any{cm.getNetworkCapabilities(it)?.hasTransport(android.net.NetworkCapabilities.TRANSPORT_VPN)==true}){result.putString("stream","SKIP: another VPN is active");finish(-1,result);return}
  fun awaitState(vararg states:String):String{val deadline=SystemClock.elapsedRealtime()+35000;while(SystemClock.elapsedRealtime()<deadline){Thread.sleep(100);if(VpnStatus.state.value in states)return VpnStatus.state.value};return VpnStatus.state.value}
  val outcomes=mutableListOf<String>()
  try{
   UiStore(context)
   for(mode in listOf("command","notification")){
    if(mode=="notification")VpnControl.notification(context,"disconnected").actions[0].actionIntent.send()else VpnControl.start(context)
    check(awaitState("connected","error")=="connected"){"Start failed: "+context.getSharedPreferences("vpn-diagnostics",0).getString("last-start-error","")}
    val start=SystemClock.elapsedRealtime()
    if(mode=="notification")VpnControl.notification(context,"connected").actions[0].actionIntent.send()else VpnControl.stop(context)
    check(awaitState("disconnected","error")=="disconnected"){"Stop state incorrect"}
    val took=SystemClock.elapsedRealtime()-start;check(took<5000){"Stop took too long"}
    Thread.sleep(500)
    check(cm.allNetworks.none{cm.getNetworkCapabilities(it)?.hasTransport(android.net.NetworkCapabilities.TRANSPORT_VPN)==true}){"VPN network remained after stop"}
    outcomes.add("$mode stop PASS (${took}ms)")
   }
   result.putString("stream","PASS start/stop: "+outcomes.joinToString("; "))
  }catch(e:Throwable){result.putString("stream","FAIL: "+e.message.orEmpty().replace(Regex("https?://\\S+"),"[URL]").replace(Regex("[A-Za-z0-9_+/=-]{36,}"),"[secret]").takeLast(1000))}finally{runCatching{VpnControl.stop(context)}}
  context.getSharedPreferences("vpn-diagnostics",0).edit().putString("test-result",result.getString("stream")).commit()
  finish(-1,result)
 }
}
