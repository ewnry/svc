package dev.mobilevpn.preview
import android.app.Instrumentation
import android.os.*
import android.content.*
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*
import java.io.File
class DpiIntegrationRunner:Instrumentation(){
 override fun onCreate(args:Bundle?){super.onCreate(args);start()}
 override fun onStart(){
  val c=targetContext;val store=UiStore(c,false);val prefs=c.getSharedPreferences("ui-preview",0)
  val keys=listOf("product","dpiStrategy","dpiBackend");val original=keys.associateWith{prefs.getString(it,null)}
  val log=mutableListOf<String>();val out=Bundle();val gate=File(c.cacheDir,"dpi-integration-release");var activity:MainActivity?=null
  fun stage(s:String){c.getSharedPreferences("vpn-diagnostics",0).edit().putString("dpi-integration-stage",s).commit()}
  fun waitConnected(after:Long=-1):Long{val end=SystemClock.elapsedRealtime()+45000;while(SystemClock.elapsedRealtime()<end){if(VpnStatus.state.value=="error")error(VpnStatus.error.value);if(VpnStatus.state.value=="connected"&&VpnStatus.started.value>after)return VpnStatus.started.value;SystemClock.sleep(150)};error("Tunnel timeout")}
  fun release(){gate.delete();val end=SystemClock.elapsedRealtime()+65000;while(!gate.exists()&&SystemClock.elapsedRealtime()<end)SystemClock.sleep(150);check(gate.exists());gate.delete()}
  stage("initializing")
  try{
   val isolated=object:ContextWrapper(c){override fun getApplicationContext():Context=this;override fun getSharedPreferences(name:String,mode:Int)=super.getSharedPreferences("dpi-visual-$name",mode)}
   val visual=UiStore(isolated,false);visual.text("product","SDP");val page=mutableStateOf("home")
   val a=startActivitySync(Intent().setClassName(c.packageName,"dev.mobilevpn.preview.MainActivity").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as MainActivity;activity=a
   SystemClock.sleep(1300)
   val window=uiAutomation.rootInActiveWindow
   if(window?.packageName?.toString()=="android"&&window.findAccessibilityNodeInfosByText("Совместимость приложений Android").isNotEmpty())window.findAccessibilityNodeInfosByViewId("android:id/button1").firstOrNull()?.performAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_CLICK)

   runOnMainSync{a.setContent{val scope=rememberCoroutineScope();val runtime=remember{VpnRuntime(scope,c,visual)};AppDesign(visual){CompositionLocalProvider(LocalVpnRuntime provides runtime){Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()){
    if(visual.design=="glassy"&&page.value!="home")RpcTopBar(visual,if(page.value=="strategies")1 else 2,{}, {})
    when(page.value){"home"->DpiHome(visual,{}, {}, {});"strategies"->DpiStrategies(visual);else->DpiSettings(visual,{})}
   }}}}}
   for(design in listOf("material","glassy"))for(theme in listOf("dark","light"))for(p in listOf("home","strategies","settings")){
    runOnMainSync{visual.text("design",design);visual.text("theme",theme);page.value=p};waitForIdleSync();SystemClock.sleep(650)
    uiAutomation.takeScreenshot()?.let{b->File(c.cacheDir,"dpi-$design-$theme-$p.png").outputStream().use{b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};b.recycle()}
   }
   log.add("12 Material/Glassy light/dark screenshots")
   VpnControl.stop(c);SystemClock.sleep(2000)
   runBlocking{
    val all=DpiCatalog.all(c);log.add("catalog ${all.count{it.engine=="byedpi"}} ByeDPI + ${all.count{it.engine=="zapret2"}} root")
    val q=QuicProbe.check(c);log.add("HTTP/3 baseline ${q.passed}/${q.total}")
    val z=all.first{it.engine=="zapret2"&&it.traffic=="tcp"&&it.name.contains("FakeMultiSplit Simple",true)}
    val root=RootDpiSession(c,z,probeOnly=true)
    try{root.open();log.add("NFQUEUE started");val r=RootDpiSession.measure(c,"tcp");log.add("NFQUEUE HTTPS ${r.passed}/${r.total}")}finally{root.close()}
    val process=ProcessBuilder("/system/bin/su","-c","iptables -t mangle -S SVC_SDP_${c.applicationInfo.uid}").redirectErrorStream(true).start();process.inputStream.close();check(process.waitFor()!=0);log.add("NFQUEUE chains removed")
   }
   check(android.net.VpnService.prepare(c)==null){"Android VPN permission needed"}
   store.text("product","SDP");store.text("dpiStrategy",DpiCatalog.all(c).first{it.name=="ByeByeDPI 002"}.id);store.text("dpiBackend","Обычный");VpnControl.start(c);var started=waitConnected();stage("ordinary");release();log.add("ordinary TUN connected")
   store.text("dpiBackend","Root");started=waitConnected(started);stage("root-byedpi");release();log.add("root ByeDPI connected")
   store.text("dpiStrategy",DpiCatalog.all(c).first{it.engine=="zapret2"&&it.name.contains("FakeMultiSplit Simple",true)&&it.traffic=="tcp"}.id);waitConnected(started);stage("root-zapret2");release();log.add("root NFQUEUE connected")
   VpnControl.stop(c);SystemClock.sleep(2500)
   out.putString("stream","PASS "+log.joinToString("; "))
  }catch(e:Throwable){out.putString("stream","FAIL ${e.javaClass.simpleName}: ${e.message?.take(220)}; "+log.joinToString("; "))}
  finally{VpnControl.stop(c);SystemClock.sleep(2000);val edit=prefs.edit();for((k,v)in original){if(v==null)edit.remove(k)else edit.putString(k,v)};edit.commit();gate.delete();stage("done");activity?.let{a->runOnMainSync{a.recreate()}}}
  c.getSharedPreferences("vpn-diagnostics",0).edit().putString("dpi-integration-result",out.getString("stream")).commit();finish(-1,out)
 }
}
