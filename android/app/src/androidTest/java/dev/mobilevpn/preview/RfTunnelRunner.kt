package dev.mobilevpn.preview

import android.app.Instrumentation
import android.os.*
import java.io.File

class RfTunnelRunner:Instrumentation(){
 override fun onCreate(args:Bundle?){super.onCreate(args);start()}
 override fun onStart(){
  val c=targetContext;val store=UiStore(c,false);val originalMode=store.mode;val originalBackend=store.backend;val out=Bundle();val gate=File(c.cacheDir,"rf-tunnel-release");val log=mutableListOf<String>()
  fun stage(value:String){c.getSharedPreferences("vpn-diagnostics",0).edit().putString("rf-tunnel-stage",value).commit()}
  fun connected(mode:String,after:Long=-1):Long{
   val deadline=SystemClock.elapsedRealtime()+65000
   while(SystemClock.elapsedRealtime()<deadline){
    if(VpnStatus.state.value=="error")error(VpnStatus.error.value)
    if(VpnStatus.state.value=="connected"&&VpnStatus.routingMode.value==mode&&VpnStatus.started.value>after)return VpnStatus.started.value
    SystemClock.sleep(150)
   };error("Timeout applying mode")
  }
  fun release(){gate.delete();val deadline=SystemClock.elapsedRealtime()+60000;while(!gate.exists()&&SystemClock.elapsedRealtime()<deadline)SystemClock.sleep(200);check(gate.exists());gate.delete()}
  try{
   check(android.net.VpnService.prepare(c)==null);check(!VpnControl.active()){"SVC already active"}
   store.text("rfPreset","svc");store.text("ipv6Mode","auto");
   store.text("backend","Обычный");store.text("mode","Полный");VpnControl.start(c);var started=connected("Полный")
   stage("full");release();log.add("Full tunnel connected")
   store.text("mode","Обход РФ");started=connected("Обход РФ",started)
   stage("rf");release();log.add("RF mode applied live with tunnel restart")
   store.text("ipv6Mode","allow");started=connected("Обход РФ",started)
   stage("rf-allow");release();log.add("IPv6 allow applied live")
   store.text("ipv6Mode","auto");store.text("mode","Полный");connected("Полный",started)
   stage("full-again");release();log.add("Full mode restored live")
   out.putString("stream","PASS "+log.joinToString("; "))
  }catch(e:Throwable){out.putString("stream","FAIL tunnel: ${e.javaClass.simpleName}: ${e.message?.take(160)}")}
  finally{VpnControl.stop(c);SystemClock.sleep(1800);store.text("mode",originalMode);store.text("backend",originalBackend);gate.delete();stage("done")}
  c.getSharedPreferences("vpn-diagnostics",0).edit().putString("rf-tunnel-result",out.getString("stream")).commit();finish(-1,out)
 }
}
