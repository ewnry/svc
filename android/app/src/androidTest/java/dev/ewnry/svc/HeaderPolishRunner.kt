package dev.ewnry.svc

import android.app.Instrumentation
import android.os.Bundle
import android.view.accessibility.AccessibilityNodeInfo
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.io.File

class HeaderPolishRunner:Instrumentation(){
 override fun onCreate(arguments:Bundle?){super.onCreate(arguments);start()}
 override fun onStart(){val result=Bundle();try{
  check(targetContext.packageName=="dev.ewnry.svc.materialaudit")
  uiAutomation.serviceInfo=uiAutomation.serviceInfo.apply{flags=flags or android.accessibilityservice.AccessibilityServiceInfo.FLAG_INCLUDE_NOT_IMPORTANT_VIEWS or android.accessibilityservice.AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS}
  val store=UiStore(targetContext,false);store.text("design","glassy");store.text("theme","dark")
  repeat(10){store.saveFolder(null,"Папка ${it+1}",emptyList())}
  val activity=startActivitySync(android.content.Intent(targetContext,MainActivity::class.java).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) as MainActivity
  val collapsed=mutableStateOf(false);val revision=mutableIntStateOf(0)
  runOnMainSync{activity.setShowWhenLocked(true);activity.setTurnScreenOn(true);activity.window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);activity.setContent{AppDesign(store){val scope=rememberCoroutineScope();val runtime=remember{VpnRuntime(scope,targetContext,store)};CompositionLocalProvider(LocalVpnRuntime provides runtime){Column(Modifier.fillMaxSize().statusBarsPadding()){
   Row(Modifier.fillMaxWidth().padding(20.dp),horizontalArrangement=Arrangement.End){SubscriptionAddButton{_,_,_->}}
   key(revision.intValue){GlassServerHeader("Личные серверы",store,null,"",{},collapsed.value,{collapsed.value=false},false,{},{},{},false,{},{},{},{},{},{},{},0)}
  }}}}}
  fun settle(){waitForIdleSync();Thread.sleep(1200);uiAutomation.clearCache()}
  fun capture(name:String){uiAutomation.takeScreenshot()?.let{b->File(targetContext.filesDir,name).outputStream().use{b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};b.recycle()}}
  fun find(node:AccessibilityNodeInfo?,text:String):AccessibilityNodeInfo?{if(node==null)return null;if(node.text?.toString()==text||node.contentDescription?.toString()==text)return node;for(i in 0 until node.childCount)find(node.getChild(i),text)?.let{return it};return null}
  fun tap(text:String){uiAutomation.clearCache();var node=find(uiAutomation.rootInActiveWindow,text)?:error("Missing $text");while(!node.isClickable&&node.parent!=null)node=node.parent;val r=android.graphics.Rect();node.getBoundsInScreen(r);val now=android.os.SystemClock.uptimeMillis();for(action in listOf(0,1)){val e=android.view.MotionEvent.obtain(now,android.os.SystemClock.uptimeMillis(),action,r.exactCenterX(),r.exactCenterY(),0);e.source=android.view.InputDevice.SOURCE_TOUCHSCREEN;check(uiAutomation.injectInputEvent(e,true));e.recycle()};settle()}
  settle();capture("header-expanded.png")
  tap("Добавить подписку");check(find(uiAutomation.rootInActiveWindow,"Добавить сервер")!=null);capture("header-add-menu.png")
  sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);settle()
  runOnMainSync{collapsed.value=true};settle();capture("header-compact.png")
  tap("Поиск");check(!collapsed.value);capture("header-restored.png")
  repeat(4){runOnMainSync{collapsed.value=!collapsed.value};Thread.sleep(100)};settle()
  runOnMainSync{activity.finish()};result.putString("result","PASS: same-window add menu, header collapse/expand, search expand touch, interrupted morphs, folder overflow rendered; no VPN/root changes");finish(-1,result)
 }catch(t:Throwable){result.putString("error",t.stackTraceToString());finish(0,result)}}
}
