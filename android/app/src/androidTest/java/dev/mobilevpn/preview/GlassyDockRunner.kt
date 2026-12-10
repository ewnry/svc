package dev.mobilevpn.preview

import android.app.Instrumentation
import android.content.*
import android.os.*
import android.view.MotionEvent
import android.view.accessibility.AccessibilityNodeInfo
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.backdrops.*
import java.io.File

class GlassyDockRunner:Instrumentation(){
 override fun onCreate(args:Bundle?){super.onCreate(args);start()}
 override fun onStart(){
  val c=targetContext;val out=Bundle();var activity:MainActivity?=null;val originalServers=demoServers.toList()
  fun snapshot(name:String){uiAutomation.takeScreenshot()?.let{b->File(c.cacheDir,"dock-$name.png").outputStream().use{b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};b.recycle()}}
  fun rect(label:String,text:Boolean=false):android.graphics.Rect{
   fun find(node:AccessibilityNodeInfo?):AccessibilityNodeInfo?{if(node==null)return null;if((if(text)node.text else node.contentDescription)?.toString()==L10n.text(label))return node;for(i in 0 until node.childCount)find(node.getChild(i))?.let{return it};return null}
   val node=uiAutomation.windows.firstNotNullOfOrNull{find(it.root)}?:find(uiAutomation.rootInActiveWindow)?:error("Missing dock tab $label")
   return android.graphics.Rect().also{node.getBoundsInScreen(it)}
  }
  fun scrollToEnd(){
   fun find(n:AccessibilityNodeInfo?):AccessibilityNodeInfo?{if(n==null)return null;if(n.isScrollable)return n;for(i in 0 until n.childCount)find(n.getChild(i))?.let{return it};return null}
   repeat(10){val n=uiAutomation.windows.firstNotNullOfOrNull{find(it.root)}?:find(uiAutomation.rootInActiveWindow);if(n?.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD)!=true)return;SystemClock.sleep(180)}
  }
  fun touch(action:Int,x:Float,y:Float,down:Long){uiAutomation.injectInputEvent(MotionEvent.obtain(down,SystemClock.uptimeMillis(),action,x,y,0).apply{source=android.view.InputDevice.SOURCE_TOUCHSCREEN},true)}
  try{
   val isolated=object:ContextWrapper(c){override fun getApplicationContext():Context=this;override fun getSharedPreferences(n:String,m:Int)=super.getSharedPreferences("dock-ui-$n",m)}
   isolated.getSharedPreferences("ui-preview",0).edit().clear().commit()
   val s=UiStore(isolated,false);s.text("design","glassy");s.text("theme","dark")
   val selected=mutableIntStateOf(0)
   activity=startActivitySync(Intent().setClassName(c.packageName,"dev.mobilevpn.preview.MainActivity").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)) as MainActivity
   SystemClock.sleep(1200)
   runOnMainSync{
    demoServers.clear();s.replaceServers("Личная подписка",List(40){Server("fixture$it","Сервер ${it+1}","nl","Личная подписка","VLESS",null)});s.text("server","fixture0")
    activity!!.setContent{val scope=rememberCoroutineScope();val runtime=remember{VpnRuntime(scope,c,s)};AppDesign(s){CompositionLocalProvider(LocalVpnRuntime provides runtime,LocalHomePreview provides true,LocalHomePreviewState provides "disconnected"){
     val scroll=rememberLayerBackdrop();val floating=selected.intValue>0
     Box(Modifier.fillMaxSize().statusBarsPadding()){
      Box(Modifier.fillMaxSize().padding(bottom=if(floating)0.dp else 94.dp+WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()).layerBackdrop(scroll)){
       CompositionLocalProvider(LocalFloatingDockInset provides if(floating)110.dp+WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()else 0.dp){
        Column(Modifier.fillMaxSize()){
         if(floating)RpcTopBar(s,selected.intValue,{},{})
         when(selected.intValue){0->ConnectionScreen(s,{},{},{});1->ServerHub(s,{});else->RpcSettings(s,{})}
        }
       }
      }
      Box(Modifier.align(Alignment.BottomCenter)){CompositionLocalProvider(LocalDockContent provides if(floating)scroll else null){LiquidNavigation(selected.intValue){selected.intValue=it}}}
     }
    }}}
   }
   waitForIdleSync();SystemClock.sleep(1200);snapshot("home")
   val servers=rect("Серверы");val settings=rect("Настройки");check(settings.width() in settings.height()-3..settings.height()+3);check(servers.right<settings.left)
   var down=SystemClock.uptimeMillis();touch(MotionEvent.ACTION_DOWN,servers.exactCenterX(),servers.exactCenterY(),down);touch(MotionEvent.ACTION_UP,servers.exactCenterX(),servers.exactCenterY(),down)
   SystemClock.sleep(110);snapshot("tap-liquid");SystemClock.sleep(800);check(selected.intValue==1)
   scrollToEnd();SystemClock.sleep(300);val last=rect("Сервер 40",true);check(last.bottom<rect("Серверы").top){"Final server is covered by the dock"};snapshot("last-server")
   var selectDown=SystemClock.uptimeMillis();touch(MotionEvent.ACTION_DOWN,last.exactCenterX(),last.exactCenterY(),selectDown);touch(MotionEvent.ACTION_UP,last.exactCenterX(),last.exactCenterY(),selectDown);SystemClock.sleep(250);check(s.selected=="fixture39")
   down=SystemClock.uptimeMillis();touch(MotionEvent.ACTION_DOWN,settings.exactCenterX(),settings.exactCenterY(),down);touch(MotionEvent.ACTION_UP,settings.exactCenterX(),settings.exactCenterY(),down)
   SystemClock.sleep(650);check(selected.intValue==2);snapshot("settings");scrollToEnd();SystemClock.sleep(200);check(rect("О приложении",true).bottom<rect("Настройки").top);snapshot("last-setting")
   runOnMainSync{selected.intValue=0};waitForIdleSync();SystemClock.sleep(650)
   val home=rect("Подключение");down=SystemClock.uptimeMillis();touch(MotionEvent.ACTION_DOWN,home.exactCenterX(),home.exactCenterY(),down)
   for(i in 1..8){SystemClock.sleep(20);touch(MotionEvent.ACTION_MOVE,home.exactCenterX()+(servers.exactCenterX()-home.exactCenterX())*i/8,home.exactCenterY(),down);if(i==5)snapshot("drag-liquid")}
   touch(MotionEvent.ACTION_UP,servers.exactCenterX(),servers.exactCenterY(),down);SystemClock.sleep(800);check(selected.intValue==1);snapshot("settled")
   out.putString("stream","PASS two-tab pill; separate square-bounds settings button; physical tap/drag select tabs; last server selectable above overlay; last setting reachable; 7 screenshots")
  }catch(e:Throwable){out.putString("stream","FAIL ${e.javaClass.simpleName}: ${e.message?.take(220)}")}
  finally{runOnMainSync{demoServers.clear();demoServers.addAll(originalServers)};activity?.let{a->runOnMainSync{a.recreate()}}}
  finish(0,out)
 }
}
