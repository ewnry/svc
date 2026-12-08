package dev.mobilevpn.preview

import android.app.Instrumentation
import android.os.*
import android.net.*
import android.content.*
import java.io.File

class RootModeRunner:Instrumentation(){
 override fun onCreate(arguments:Bundle?){super.onCreate(arguments);start()}
 override fun onStart(){
  val out=Bundle();val context=targetContext;val store=UiStore(context,false);val original=store.backend
  val diagnostics=context.getSharedPreferences("vpn-diagnostics",0)
  val release=File(context.cacheDir,"root-audit-release")
  fun stage(value:String){diagnostics.edit().putString("root-audit-stage",value).commit()}
  fun awaitState(vararg states:String,timeout:Long=65000):String{
   val deadline=SystemClock.elapsedRealtime()+timeout
   while(SystemClock.elapsedRealtime()<deadline){val state=VpnStatus.state.value;if(state in states)return state;SystemClock.sleep(150)}
   error("State timeout: "+VpnStatus.state.value)
  }
  fun root(command:String):String{val p=ProcessBuilder("su","-c",command).redirectErrorStream(true).start();val text=p.inputStream.bufferedReader().readText();check(p.waitFor()==0){"Root diagnostic failed"};return text.trim()}
  try{
   check(!VpnControl.active()){"Stop the current SVC connection before audit"}
   val normalAllowed=android.net.VpnService.prepare(context)==null
   release.delete();stage("starting")
   store.text("backend","Root");VpnControl.start(context)
   check(awaitState("connected","error")=="connected"){VpnStatus.error.value}
   val cm=context.getSystemService(ConnectivityManager::class.java)
   check(cm.allNetworks.none{cm.getNetworkCapabilities(it)?.hasTransport(NetworkCapabilities.TRANSPORT_VPN)==true}){"Root created an Android VPN network"}
   check(root("ip route get 1.1.1.1 mark 0x20000000").contains("svcroot0"))
   check(root("ip -6 route get 2606:4700:4700::1111 mark 0x20000000").contains("svcroot0"))
   stage("connected")
   val until=SystemClock.elapsedRealtime()+90000
   while(!release.exists()&&SystemClock.elapsedRealtime()<until)SystemClock.sleep(250)
   check(release.exists()){"External traffic check not released"}
   val uid=context.applicationInfo.uid
   val helper=root("cat /data/local/tmp/svc-root-$uid.lock/helper").toInt()
   val command=root("cat /proc/$helper/cmdline")
   check(command.contains("libsvc-hev.so")&&command.contains("root-session/tunnel.yml"))
   root("kill $helper")
   check(awaitState("error",timeout=15000)=="error")
   check(root("ip rule show").lines().none{it.contains("lookup 51888")})
   check(root("iptables -t mangle -S OUTPUT").lines().none{it.contains("SVC_ROOT_$uid")})
   check(root("ip6tables -t mangle -S OUTPUT").lines().none{it.contains("SVC_ROOT_$uid")})
   stage("root-cleanup-passed")
   if(normalAllowed){
   store.text("backend","Обычный");VpnControl.start(context);awaitState("connecting",timeout=10000)
   check(awaitState("connected","error")=="connected"){"Normal regression: "+VpnStatus.error.value}
   check(cm.allNetworks.any{cm.getNetworkCapabilities(it)?.hasTransport(NetworkCapabilities.TRANSPORT_VPN)==true})
   VpnControl.stop(context);awaitState("disconnected","error",timeout=15000)
   }
   out.putString("stream","PASS root: connected with no Android VPN; IPv4+IPv6 policy routes; external traffic gate; helper death cleanup; normal regression="+normalAllowed)
  }catch(e:Throwable){out.putString("stream","FAIL root: ${e.javaClass.simpleName}: ${e.message?.take(180)}")}
  finally{VpnControl.stop(context);SystemClock.sleep(1500);store.text("backend",original);release.delete();stage(out.getString("stream")?:"ended")}
  diagnostics.edit().putString("root-audit-result",out.getString("stream")).commit()
  finish(-1,out)
 }
}
