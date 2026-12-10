package dev.mobilevpn.preview

import android.app.Instrumentation
import android.content.*
import android.os.*
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Modifier
import java.io.File

class NetworkFeaturesRunner:Instrumentation(){
 override fun onCreate(args:Bundle?){super.onCreate(args);start()}
 override fun onStart(){
  val c=targetContext;val out=Bundle();val prefs=c.getSharedPreferences("ui-preview",0)
  val keys=listOf("product","backend","killSwitch","splitApps","splitPackages","server")
  val original=prefs.all.filterKeys{it in keys};var activity:MainActivity?=null
  fun waitUntil(test:()->Boolean){val until=SystemClock.elapsedRealtime()+15000;while(!test()){check(SystemClock.elapsedRealtime()<until){"State timeout: ${VpnStatus.state.value}"};SystemClock.sleep(100)}}
  try{
   check(android.net.VpnService.prepare(c)==null){"VPN permission required"}
   VpnControl.stop(c);waitUntil{!VpnControl.active()};SystemClock.sleep(400)
   val settings=UiStore(c,false)
   settings.text("product","SVC");settings.text("backend","Обычный");settings.toggle("killSwitch",true)
   settings.text("splitApps","include");prefs.edit().putStringSet("splitPackages",setOf("com.vivaldi.browser")).commit()
   val uid=c.packageManager.getApplicationInfo("com.vivaldi.browser",0).uid
   var tcpDetail=""
   fun externalTcp():Boolean{val p=ProcessBuilder("/system/bin/su","-c","su -g 3003 $uid -c 'nc -4 -w 2 -z 1.1.1.1 443'").redirectErrorStream(true).start();return try{val done=p.waitFor(6,java.util.concurrent.TimeUnit.SECONDS);tcpDetail=if(done)p.inputStream.bufferedReader().readText().take(180)+" exit="+p.exitValue()else"timeout";done&&p.exitValue()==0}finally{p.destroy()}}
   val externalAvailable=externalTcp()
   // A nonexistent profile must fail closed before any core starts.
   VpnControl.start(c,"svc-no-such-profile-test");waitUntil{VpnStatus.state.value=="error"}
   check(VpnStatus.blocking.value){"Failed connection did not retain a blocking TUN"}
   val cm=c.getSystemService(android.net.ConnectivityManager::class.java)
   check(cm.allNetworks.any{cm.getNetworkCapabilities(it)?.hasTransport(android.net.NetworkCapabilities.TRANSPORT_VPN)==true})
   if(externalAvailable)check(!externalTcp()){"Selected app escaped the blocking TUN"}
   java.net.Socket().use{it.connect(java.net.InetSocketAddress("1.1.1.1",443),3000)}
   VpnControl.stop(c);waitUntil{VpnStatus.state.value=="disconnected"};check(!VpnStatus.blocking.value)
   if(externalAvailable)check(externalTcp()){"TCP did not recover after explicit stop"}
   kotlinx.coroutines.runBlocking{
    val root=RootTunnel(c,9191,"testonly",1500)
    try{root.open();root.activate();if(externalAvailable)check(!externalTcp()){"Root per-app include escaped"};java.net.Socket().use{it.connect(java.net.InetSocketAddress("1.1.1.1",443),3000)}}finally{root.close()}
   }
   if(externalAvailable)check(externalTcp()){"Root cleanup did not restore selected app"}
   val isolated=object:ContextWrapper(c){override fun getApplicationContext():Context=this;override fun getSharedPreferences(n:String,m:Int)=super.getSharedPreferences("network-ui-$n",m)}
   isolated.getSharedPreferences("ui-preview",0).edit().clear().commit()
   val s=UiStore(isolated,false);s.text("splitApps","include");s.setSplitPackage("com.vivaldi.browser",true);s.toggle("killSwitch",true);s.text("dns","quad9")
   val page=mutableStateOf("tunnel");val language=mutableStateOf("ru")
   activity=startActivitySync(Intent().setClassName(c.packageName,"dev.mobilevpn.preview.MainActivity").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as MainActivity
   runOnMainSync{activity!!.setContent{val scope=rememberCoroutineScope();val runtime=remember{VpnRuntime(scope,c,s)};key(language.value){AppDesign(s){CompositionLocalProvider(LocalVpnRuntime provides runtime){Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()){VpnDetails(page.value,s,{},{})}}}}}}
   for(lang in listOf("ru","en"))for(design in listOf("material","glassy"))for(p in listOf("tunnel","split","apps","dns","kill")){
    runOnMainSync{L10n::class.java.getDeclaredField("language").apply{isAccessible=true}.set(null,lang);language.value=lang;s.text("design",design);s.text("theme","dark");page.value=p};waitForIdleSync();SystemClock.sleep(if(p=="apps")4000 else 850)
    uiAutomation.takeScreenshot()?.let{b->File(c.cacheDir,"network-$lang-$design-$p.png").outputStream().use{b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};b.recycle()}
   }
   out.putString("stream","PASS failed profile holds blocking VPN; excluded UID online; explicit stop releases protection; root per-app session starts and cleans up; external UID baseline=$externalAvailable; 20 RU/EN Material/Glassy screenshots")
  }catch(e:Throwable){out.putString("stream","FAIL ${e.javaClass.simpleName}: ${e.message?.take(250)}")}
  finally{
   VpnControl.stop(c);SystemClock.sleep(700)
   val edit=prefs.edit();keys.forEach{edit.remove(it)}
   original.forEach{(k,v)->when(v){is String->edit.putString(k,v);is Boolean->edit.putBoolean(k,v);is Set<*>->edit.putStringSet(k,v.filterIsInstance<String>().toSet())}};edit.commit()
   L10n.refresh(c)
   activity?.let{a->runOnMainSync{a.recreate()}}
  }
  finish(0,out)
 }
}
