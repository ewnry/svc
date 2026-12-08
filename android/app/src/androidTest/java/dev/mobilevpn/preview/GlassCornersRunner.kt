package dev.mobilevpn.preview

import android.app.Instrumentation
import android.content.*
import android.os.*
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.*
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import java.io.File

class GlassCornersRunner:Instrumentation(){
 override fun onCreate(arguments:Bundle?){super.onCreate(arguments);start()}
 override fun onStart(){
  val out=Bundle();var activity:MainActivity?=null
  try{
   val context=targetContext
   val isolated=object:ContextWrapper(context){override fun getApplicationContext():Context=this;override fun getSharedPreferences(name:String,mode:Int)=super.getSharedPreferences("corner-audit-$name",mode)}
   isolated.getSharedPreferences("ui-preview",0).edit().clear().putString("theme","dark").putString("design","glassy").commit()
   val store=UiStore(isolated,false);val page=mutableStateOf("home");var remote:Remote?=null;var materialUnchanged=false
   val scaled=roundedGlassShape(CircleShape,.28f)
   check(scaled is CornerBasedShape)
   check(((scaled.createOutline(Size(100f,100f),LayoutDirection.Ltr,Density(1f)) as Outline.Rounded).roundRect.topLeftCornerRadius.x-14f).let{kotlin.math.abs(it)<.01f})
   check(roundedGlassShape(scaled,.28f)===scaled)
   val a=startActivitySync(Intent(context,MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as MainActivity;activity=a
   runOnMainSync{a.setContent{AppDesign(store){
    remote=LocalVpnRemote.current
    val scope=rememberCoroutineScope();val runtime=remember{VpnRuntime(scope,context,store)}
    CompositionLocalProvider(LocalVpnRuntime provides runtime,LocalHomePreview provides true){
     materialUnchanged=store.design!="material"||glassShape(CircleShape)===CircleShape
     Column(Modifier.fillMaxSize().statusBarsPadding()){
      Box(Modifier.weight(1f)){
       when(page.value){
        "corners"->GlassCornerSettings(remote!!)
        "settings"->GlassSettings(remote!!,""){}
        "dialog"->{ConnectionScreen(store,{},{},{});RpcAlert("Добавить подписку",message="Вставьте ссылку на подписку",confirmLabel="Добавить",onDismiss={},onConfirm={})}
        "forms"->Column(Modifier.padding(24.dp),verticalArrangement=Arrangement.spacedBy(16.dp)){GGroup{Column(Modifier.padding(16.dp)){AppField("",{},"Ссылка на подписку","https://…");GSearch("",{},"Поиск")}};GButton("Добавить",{})}
        "menu"->Column(Modifier.padding(24.dp)){GButton("Выбрать",{});RpcGlassMenu(true,{}){GMenuItem("Классический",selected=true){};GMenuItem("Плавающий"){};GMenuItem("Настройки"){} }}
        else->ConnectionScreen(store,{},{},{})
       }
      }
      if(page.value=="home")LiquidNavigation(0){}
     }
    }
   }}}
   fun capture(name:String){waitForIdleSync();SystemClock.sleep(750);uiAutomation.takeScreenshot()?.let{b->File(context.cacheDir,"corners-$name.png").outputStream().use{b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};b.recycle()}?:error("No screenshot")}
   waitForIdleSync();SystemClock.sleep(650);checkNotNull(remote){"UI did not compose"}
   var count=0
   for(theme in listOf("dark","light")){
    runOnMainSync{store.text("theme",theme)}
    for(amount in listOf(.28f,.65f,1f)){
     runOnMainSync{remote!!.setRoundness(amount)}
     for(style in listOf("classic","compact")){
      runOnMainSync{page.value="home";store.text(homeKey(store,"style"),style)};capture("$theme-$amount-$style");count++
     }
     for(p in listOf("corners","settings","dialog","menu","forms")){
      runOnMainSync{page.value=p};capture("$theme-$amount-$p");count++
     }
    }
   }
   check(Remote(UiStore(isolated,false)).roundness.value==1f)
   runOnMainSync{remote!!.setRoundness(.28f);remote!!.setDesign("material");page.value="home";store.text(homeKey(store,"style"),"compact")};capture("material-unaffected");check(materialUnchanged)
   out.putString("stream","PASS $count Glassy visual cases; Material shapes unchanged; persisted roundness; lens-compatible corners and no double scaling")
  }catch(e:Throwable){out.putString("stream","FAIL corners: ${e.javaClass.simpleName}: ${e.message?.take(160)}")}
  finally{activity?.let{a->runOnMainSync{a.recreate()}}}
  finish(-1,out)
 }
}
