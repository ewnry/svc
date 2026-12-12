package dev.ewnry.svc

import android.app.Instrumentation
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.*

class HeaderFlingRunner:Instrumentation(){
 override fun onCreate(arguments:Bundle?){super.onCreate(arguments);start()}
 override fun onStart(){val result=Bundle();try{
  check(targetContext.packageName=="dev.ewnry.svc.materialaudit")
  val compact=ServerHeaderMotion();check(compact.compact);compact.expand();compact.scroll(-5f);compact.fling(-1200f);check(compact.compact);compact.fling(1200f);check(compact.compact)
  val auto=ServerHeaderMotion("auto");check(!auto.compact);auto.scroll(-2f);auto.fling(-1200f);check(auto.compact);auto.scroll(3f);auto.fling(1200f);check(!auto.compact)
  auto.scroll(-40f);check(auto.compact);auto.scroll(5f);check(auto.compact);auto.scroll(16f);check(!auto.compact)
  val fixed=ServerHeaderMotion("expanded");fixed.scroll(-1000f);fixed.fling(-8000f);check(!fixed.compact)
  val inertial=ServerHeaderMotion("auto");val adapter=ServerHeaderScrollConnection(inertial,1f){true}
  adapter.onPostScroll(androidx.compose.ui.geometry.Offset(0f,-40f),androidx.compose.ui.geometry.Offset.Zero,NestedScrollSource.SideEffect);check(inertial.compact)
  val store=UiStore(targetContext,false);store.text("design","glassy");store.text("theme","dark");store.text("glassServerHeader","compact");check(serverHeaderMode(UiStore(targetContext,false))=="compact")
  val activity=startActivitySync(android.content.Intent(targetContext,MainActivity::class.java).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) as MainActivity
  val mode=mutableStateOf("auto");val current=java.util.concurrent.atomic.AtomicReference<ServerHeaderMotion>()
  runOnMainSync{activity.setShowWhenLocked(true);activity.setTurnScreenOn(true);activity.window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);activity.setContent{key(mode.value){AppDesign(store){
   val scope=rememberCoroutineScope();val runtime=remember{VpnRuntime(scope,targetContext,store)};val header=remember{ServerHeaderMotion(mode.value)};val density=LocalDensity.current.density
   val connection=remember{ServerHeaderScrollConnection(header,density){true}};SideEffect{current.set(header)}
   CompositionLocalProvider(LocalVpnRuntime provides runtime){Column(Modifier.fillMaxSize().statusBarsPadding()){
    GlassServerHeader("Тест быстрого свайпа",store,null,"",{},header.compact,{header.expand()},false,{},{},{},false,{},{},{},{},{},{},{},100)
    LazyColumn(Modifier.weight(1f).nestedScroll(connection)){items(100){GText("Тестовая строка $it",Modifier.fillMaxWidth().height(48.dp).padding(12.dp))}}
   }}
  }}}}
  fun settle(){waitForIdleSync();Thread.sleep(1000)}
  fun flick(up:Boolean){
   val metrics=targetContext.resources.displayMetrics;val x=metrics.widthPixels*.5f;val y1=metrics.heightPixels*(if(up).82f else .48f);val y2=metrics.heightPixels*(if(up).48f else .82f);val start=android.os.SystemClock.uptimeMillis()
   for(i in 0..6){val action=when(i){0->0;6->1;else->2};val e=android.view.MotionEvent.obtain(start,android.os.SystemClock.uptimeMillis(),action,x,y1+(y2-y1)*i/6f,0);e.source=android.view.InputDevice.SOURCE_TOUCHSCREEN;check(uiAutomation.injectInputEvent(e,true));e.recycle();Thread.sleep(6)}
   settle()
  }
  settle();check(!current.get().compact);flick(true);check(current.get().compact){"Fast forward flick did not compact toolbar"};flick(false);check(!current.get().compact){"Fast reverse flick did not expand toolbar"}
  runOnMainSync{mode.value="compact"};settle();check(current.get().compact);flick(false);check(current.get().compact)
  runOnMainSync{mode.value="expanded"};settle();flick(true);check(!current.get().compact)
  uiAutomation.serviceInfo=uiAutomation.serviceInfo.apply{flags=flags or android.accessibilityservice.AccessibilityServiceInfo.FLAG_INCLUDE_NOT_IMPORTANT_VIEWS or android.accessibilityservice.AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS}
  fun capture(name:String){uiAutomation.takeScreenshot()?.let{image->java.io.File(targetContext.filesDir,name).outputStream().use{image.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};image.recycle()}}
  val clean=targetContext.getSharedPreferences("ui-preview",0);clean.edit().remove("glassOptimization").commit()
  check(Remote(store).optimization.value==2);store.text("glassOptimization","0");check(Remote(store).optimization.value==0)
  store.text("product","SDP");store.text("dpiBackend","Обычный")
  for(design in listOf("glassy","material")){
   store.text("design",design)
   runOnMainSync{activity.setContent{AppDesign(store){val scope=rememberCoroutineScope();val runtime=remember{VpnRuntime(scope,targetContext,store)};CompositionLocalProvider(LocalVpnRuntime provides runtime){DpiStrategies(store)}}}};settle();capture("sdp-shared-$design.png")
  }
  store.text("design","glassy");store.text("product","SVC")
  runOnMainSync{activity.setContent{AppDesign(store){RpcSettings(store,{})}}};settle();capture("settings-grouped.png")
  runOnMainSync{activity.setContent{AppDesign(store){VpnDetails("tunnel",store,{},{})}}};settle();capture("settings-routing.png")
  runOnMainSync{activity.finish()};result.putString("result","PASS: shared SDP header renders in both designs, grouped settings/routing, optimization default and saved override, compact default/persistence, auto direction and hysteresis, consumed inertia, physical fast forward/reverse flicks, pinned compact/expanded modes; no VPN/root changes");finish(-1,result)
 }catch(t:Throwable){result.putString("error",t.stackTraceToString());finish(0,result)}}
}
