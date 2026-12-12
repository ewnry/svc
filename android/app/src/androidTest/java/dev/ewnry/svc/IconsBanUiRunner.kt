package dev.ewnry.svc

import android.app.Instrumentation
import android.os.Bundle
import android.view.accessibility.AccessibilityNodeInfo
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import java.io.File

class IconsBanUiRunner:Instrumentation(){
 override fun onCreate(arguments:Bundle?){super.onCreate(arguments);start()}
 override fun onStart(){val result=Bundle();try{
  check(targetContext.packageName=="dev.ewnry.svc.materialaudit")
  uiAutomation.serviceInfo=uiAutomation.serviceInfo.apply{flags=flags or android.accessibilityservice.AccessibilityServiceInfo.FLAG_INCLUDE_NOT_IMPORTANT_VIEWS or android.accessibilityservice.AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS}
  val store=UiStore(targetContext,false);store.text("design","glassy");store.text("theme","dark");store.text("lanShare","true");LanPeerAccess.set(store,"127.0.0.1",false)
  ProxyConnections.record("from 127.0.0.1:1234 accepted tcp:localhost:80 [svc-lan-http -> direct]")
  val activity=startActivitySync(android.content.Intent(targetContext,MainActivity::class.java).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) as MainActivity
  val mode=mutableIntStateOf(0)
  runOnMainSync{activity.setShowWhenLocked(true);activity.setTurnScreenOn(true);activity.window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);activity.setContent{key(mode.intValue){AppDesign(store){Column(Modifier.fillMaxSize().statusBarsPadding().padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
   PageHeader("Тест интерфейса")
   when(mode.intValue){
    0->Panel{LanguageChoiceRow()}
    1->HomeProxyConnections(store)
    else->cupertinoSymbols.keys.sorted().chunked(6).forEach{row->Row(Modifier.fillMaxWidth()){row.forEach{name->Column(Modifier.weight(1f).height(62.dp),horizontalAlignment=androidx.compose.ui.Alignment.CenterHorizontally){GSymbol(ImageVector.Builder(name="Outlined.$name",defaultWidth=24.dp,defaultHeight=24.dp,viewportWidth=24f,viewportHeight=24f).build(),name);GText(name,size=9,maxLines=2)}}}}
   }
  }}}}}
  fun settle(){waitForIdleSync();Thread.sleep(1100);uiAutomation.clearCache()}
  fun find(node:AccessibilityNodeInfo?,text:String):AccessibilityNodeInfo?{if(node==null)return null;if(node.text?.toString()==text||node.contentDescription?.toString()==text)return node;for(i in 0 until node.childCount)find(node.getChild(i),text)?.let{return it};return null}
  fun tap(text:String){uiAutomation.clearCache();var node=find(uiAutomation.rootInActiveWindow,text)?:error("Missing $text");while(!node.isClickable&&node.parent!=null)node=node.parent;val r=android.graphics.Rect();node.getBoundsInScreen(r);val now=android.os.SystemClock.uptimeMillis();for(action in listOf(0,1)){val e=android.view.MotionEvent.obtain(now,android.os.SystemClock.uptimeMillis(),action,r.exactCenterX(),r.exactCenterY(),0);e.source=android.view.InputDevice.SOURCE_TOUCHSCREEN;check(uiAutomation.injectInputEvent(e,true));e.recycle()};settle()}
  fun capture(name:String){uiAutomation.takeScreenshot()?.let{b->File(targetContext.filesDir,name).outputStream().use{b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};b.recycle()}}
  settle();tap("Язык");check(find(uiAutomation.rootInActiveWindow,"English")!=null);capture("language-inline.png");tap("Как в системе")
  runOnMainSync{mode.intValue=1};settle();tap("Прокси");tap("Заблокировать IP");capture("proxy-ban-confirm.png");tap("Заблокировать")
  check("127.0.0.1" in LanPeerAccess.blocked(store));check(find(uiAutomation.rootInActiveWindow,"Заблокированные IP")!=null);capture("proxy-banned.png")
  tap("Разблокировать");check(LanPeerAccess.blocked(store).isEmpty())
  runOnMainSync{mode.intValue=2};settle();capture("cupertino-icon-audit.png")
  runOnMainSync{activity.finish()};result.putString("result","PASS: inline language menu, physical IP block/confirm/unblock, all named Cupertino icons gallery; no VPN/root changes");finish(-1,result)
 }catch(t:Throwable){result.putString("error",t.stackTraceToString());finish(0,result)}finally{ProxyConnections.close()}}
}
