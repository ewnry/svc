package dev.ewnry.svc

import android.app.Instrumentation
import android.content.*
import android.os.*
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import java.io.File

class NothingAuditRunner : Instrumentation() {
 override fun onCreate(arguments:Bundle?){super.onCreate(arguments);start()}
 override fun onStart(){
  val result=Bundle();val context=targetContext
  try{
   check(context.packageName=="dev.ewnry.svc.nothingaudit")
   val a=startActivitySync(Intent(context,MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as MainActivity
   val tab=mutableIntStateOf(0);val appearance=mutableStateOf(false);val gallery=mutableStateOf(false)
   val isolated=object:ContextWrapper(context){override fun getApplicationContext():Context=this;override fun getSharedPreferences(name:String,mode:Int)=super.getSharedPreferences("nothing-audit-$name",mode)}
   lateinit var runtimeForTest:VpnRuntime
   lateinit var store:UiStore
   runOnMainSync{
    store=UiStore(isolated,restoreProfiles=false)
    store.text("design","nothing");store.text("theme","light");store.text("source","Демо-подписка")
    store.replaceServers("Демо-подписка",listOf("Нидерланды · Амстердам" to "NL","Германия · Франкфурт" to "DE","Финляндия · Хельсинки" to "FI","Швеция · Стокгольм" to "SE","Франция · Париж" to "FR").mapIndexed{i,(name,code)->Server("audit-$i",name,code,"Демо-подписка","VLESS · REALITY",null)})
    store.text("server","audit-0")
    a.setContent{AppDesign(store){
     val dark=LocalLook.current.dark
     SideEffect{WindowCompat.getInsetsController(a.window,a.window.decorView).apply{isAppearanceLightStatusBars=!dark;isAppearanceLightNavigationBars=!dark}}
     val scope=rememberCoroutineScope();val runtime=remember{VpnRuntime(scope,context,store)};SideEffect{runtimeForTest=runtime}
     CompositionLocalProvider(LocalVpnRuntime provides runtime){Column(Modifier.fillMaxSize().statusBarsPadding()){
      Box(Modifier.weight(1f)){
       if(gallery.value)GlassAppearance(LocalVpnRemote.current!!,"Дизайн",{})
       else if(appearance.value)VpnDetails("appearance",store,{appearance.value=false},{})
       else when(tab.intValue){0->ConnectionScreen(store,{},{},{tab.intValue=1});1->if(store.product=="SDP")DpiStrategies(store)else ServerHub(store,{});else->if(store.product=="SDP")DpiSettings(store){appearance.value=it=="appearance"}else RpcSettings(store){appearance.value=it=="appearance"}}
      }
      if(!appearance.value&&!gallery.value)LiquidNavigation(tab.intValue){tab.intValue=it}else Spacer(Modifier.navigationBarsPadding())
     }}
    }}
   }
   waitForIdleSync()
   java.net.ServerSocket(0,4,java.net.InetAddress.getByName("127.0.0.1")).use{listener->
    val closed=java.net.ServerSocket(0).use{it.localPort}
    fun profile(name:String,port:Int)="""{"remarks":"$name","outbounds":[{"protocol":"socks","settings":{"servers":[{"address":"127.0.0.1","port":$port}]}}]}"""
    val good=ProfileRepository.parse("TCP dev",profile("🇳🇱 TCP доступен",listener.localPort)).single()
    val bad=ProfileRepository.parse("TCP dev",profile("🇩🇪 TCP закрыт",closed)).single()
    fun waitUntil(done:()->Boolean){val deadline=SystemClock.elapsedRealtime()+12000;while(!done()&&SystemClock.elapsedRealtime()<deadline)SystemClock.sleep(60);check(done())}
    runOnMainSync{store.text("probeMethod","TCP");runtimeForTest.ping(good.id)}
    waitUntil{runtimeForTest.pings[good.id]!=null}
    runOnMainSync{store.text("server",bad.id);runtimeForTest.pingAll(listOf(bad,good),autoChoose=true)}
    waitUntil{!runtimeForTest.batchRunning}
    check(store.selected==good.id&&store.sort=="По пингу"&&runtimeForTest.failures[bad.id]!=null)
    runOnMainSync{runtimeForTest.pingAll(listOf(bad,good),autoChoose=true)}
    waitUntil{!runtimeForTest.batchRunning}
    check(runtimeForTest.batchTotal==1&&runtimeForTest.batchDone==1&&store.selected==good.id)
    runOnMainSync{store.text("server","audit-0");store.text("sort","Мой порядок")}
   }
   for(theme in listOf("light","dark"))for((i,name) in listOf("home","servers","settings","appearance").withIndex()){
    runOnMainSync{store.text("theme",theme);tab.intValue=i.coerceAtMost(2);appearance.value=i==3}
    waitForIdleSync();SystemClock.sleep(1000)
    val bitmap=uiAutomation.takeScreenshot()?:error("Screenshot unavailable")
    try{File(context.cacheDir,"nothing-$theme-$name.png").outputStream().use{check(bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it))}}finally{bitmap.recycle()}
   }
   check(nothingDisplayName("🇩🇪 Берлин 🚀 #2 1️⃣")=="Берлин #2")
   for(theme in listOf("light","dark"))for((i,name) in listOf("home","strategies","settings").withIndex()){
    runOnMainSync{store.text("product","SDP");store.text("theme",theme);tab.intValue=i;appearance.value=false}
    waitForIdleSync();SystemClock.sleep(850)
    val bitmap=uiAutomation.takeScreenshot()?:error("Screenshot unavailable")
    try{File(context.cacheDir,"nothing-$theme-sdp-$name.png").outputStream().use{check(bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it))}}finally{bitmap.recycle()}
   }
   runOnMainSync{store.text("product","SVC");store.text("design","glassy");gallery.value=true}
   waitForIdleSync();SystemClock.sleep(1000)
   val bitmap=uiAutomation.takeScreenshot()?:error("Screenshot unavailable")
   try{File(context.cacheDir,"glassy-live-gallery.png").outputStream().use{check(bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it))}}finally{bitmap.recycle()}
   result.putString("stream","PASS: 8 Nothing device screenshots; TCP ping, auto-choice and cached shortlist")
   finish(0,result)
  }catch(t:Throwable){result.putString("stream",android.util.Log.getStackTraceString(t));finish(1,result)}
 }
}
