package dev.mobilevpn.preview

import android.app.Instrumentation
import android.content.*
import android.os.*
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Modifier
import java.io.File
import java.security.MessageDigest

class GlassyMaterialsRunner:Instrumentation(){
 override fun onCreate(args:Bundle?){super.onCreate(args);start()}
 override fun onStart(){
  val c=targetContext;val out=Bundle();var activity:MainActivity?=null
  fun snapshot(name:String):String{
   val file=File(c.cacheDir,"material-$name.png")
   val bitmap=uiAutomation.takeScreenshot()?:error("No screenshot")
   file.outputStream().use{bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};bitmap.recycle()
   return MessageDigest.getInstance("SHA-256").digest(file.readBytes()).joinToString(""){"%02x".format(it)}
  }
  try{
   check(GlassMaterials.blurFromProgress(.07f)<.25f)
   for(i in 0..100)check(kotlin.math.abs(GlassMaterials.blurProgress(GlassMaterials.blurFromProgress(i/100f))-i/100f)<.0001f)
   val isolated=object:ContextWrapper(c){override fun getApplicationContext():Context=this;override fun getSharedPreferences(n:String,m:Int)=super.getSharedPreferences("materials-test-$n",m)}
   isolated.getSharedPreferences("ui-preview",0).edit().clear().commit()
   val s=UiStore(isolated,false);s.text("design","glassy");s.text("theme","dark")
   val holder=java.util.concurrent.atomic.AtomicReference<Remote>()
   val page=mutableStateOf("sample")
   activity=startActivitySync(Intent().setClassName(c.packageName,"dev.mobilevpn.preview.MainActivity").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)) as MainActivity
   runOnMainSync{activity!!.setContent{val scope=rememberCoroutineScope();val runtime=remember{VpnRuntime(scope,c,s)};AppDesign(s){
    val remote=LocalVpnRemote.current!!;SideEffect{holder.set(remote)}
    CompositionLocalProvider(LocalVpnRuntime provides runtime,LocalHomePreview provides true,LocalHomePreviewState provides "disconnected"){
     Column(Modifier.fillMaxSize().statusBarsPadding()){
      if(page.value=="materials")GlassAppearance(remote,"Материал",{})else{
       Box(Modifier.weight(1f)){ConnectionScreen(s,{},{},{})};LiquidNavigation(0){}
      }
     }
    }
   }}}
   waitForIdleSync();SystemClock.sleep(1200)
   val hashes=mutableSetOf<String>()
   for(m in GlassMaterials.all){runOnMainSync{holder.get().setOptimization(0);holder.get().setLiquidPreset(m.id)};waitForIdleSync();SystemClock.sleep(900);hashes.add(snapshot(m.id))}
   check(hashes.size==6){"Material previews are identical"}
   for(level in 0..3){runOnMainSync{holder.get().setLiquidPreset("blur");holder.get().setOptimization(level)};waitForIdleSync();SystemClock.sleep(600);snapshot("quality-$level");check(Remote(UiStore(isolated,false)).optimization.value==level)}
   runOnMainSync{holder.get().setBevelWidth(36f)};check(Remote(UiStore(isolated,false)).bevelWidth.value==36f)
   runOnMainSync{page.value="materials"};waitForIdleSync();SystemClock.sleep(1000);snapshot("picker")
   out.putString("stream","PASS nonlinear blur roundtrip; 7 percent below 0.25dp; 6 distinct rendered materials; 4 persisted quality levels; 11 screenshots")
  }catch(e:Throwable){out.putString("stream","FAIL ${e.javaClass.simpleName}: ${e.message?.take(250)}")}
  finally{activity?.let{a->runOnMainSync{a.recreate()}}}
  finish(0,out)
 }
}
