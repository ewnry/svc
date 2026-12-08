package dev.mobilevpn.preview

import android.app.Instrumentation
import android.content.*
import android.os.*
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.io.File

class GlassEdgesRunner:Instrumentation(){
 override fun onCreate(arguments:Bundle?){super.onCreate(arguments);start()}
 override fun onStart(){
  val out=Bundle();var activity:MainActivity?=null
  try{
   val c=targetContext
   val isolated=object:ContextWrapper(c){override fun getApplicationContext():Context=this;override fun getSharedPreferences(name:String,mode:Int)=super.getSharedPreferences("edge-audit-$name",mode)}
   isolated.getSharedPreferences("ui-preview",0).edit().clear().putString("design","glassy").putString("theme","dark").commit()
   val store=UiStore(isolated,false);var remote:Remote?=null;val settings=mutableStateOf(false);var effective=true
   val a=startActivitySync(Intent().setClassName(c.packageName,"dev.mobilevpn.preview.MainActivity").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as MainActivity;activity=a
   runOnMainSync{a.setContent{AppDesign(store){
    remote=LocalVpnRemote.current;effective=LocalRpcLook.current.edgeRefraction
    val scope=rememberCoroutineScope();val runtime=remember{VpnRuntime(scope,c,store)}
    CompositionLocalProvider(LocalVpnRuntime provides runtime,LocalHomePreview provides true){
     Column(Modifier.fillMaxSize().statusBarsPadding()){
      Box(Modifier.weight(1f)){if(settings.value)GlassAppearance(remote!!,"Преломление"){}else ConnectionScreen(store,{},{},{})}
      if(!settings.value)LiquidNavigation(0){}
     }
    }
   }}}
   waitForIdleSync();SystemClock.sleep(700);checkNotNull(remote)
   fun shot(name:String){waitForIdleSync();SystemClock.sleep(700);uiAutomation.takeScreenshot()?.let{b->File(c.cacheDir,"edges-$name.png").outputStream().use{b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};b.recycle()}}
   for(theme in listOf("dark","light"))for(enabled in listOf(true,false)){
    runOnMainSync{remote!!.setTheme(theme);remote!!.setEdgeRefraction(enabled);settings.value=false};shot("$theme-$enabled-home");check(effective==enabled)
    check(remote!!.liquidBlur.value==20f)
    runOnMainSync{settings.value=true};shot("$theme-$enabled-settings")
   }
   check(!Remote(UiStore(isolated,false)).edgeRefraction.value)
   out.putString("stream","PASS edge refraction: independent switch persisted, blur retained, 8 light/dark screenshots")
  }catch(e:Throwable){out.putString("stream","FAIL edge: ${e.javaClass.simpleName}: ${e.message?.take(100)}")}
  finally{activity?.let{a->runOnMainSync{a.recreate()}}}
  targetContext.getSharedPreferences("vpn-diagnostics",0).edit().putString("edge-test",out.getString("stream")).commit()
  finish(-1,out)
 }
}
