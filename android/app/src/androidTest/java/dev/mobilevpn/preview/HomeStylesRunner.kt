package dev.mobilevpn.preview

import android.app.Instrumentation
import android.os.*
import android.content.*
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.unit.*
import androidx.compose.ui.platform.LocalDensity
import java.io.File

class HomeStylesRunner:Instrumentation(){
 override fun onCreate(arguments:Bundle?){super.onCreate(arguments);start()}
 override fun onStart(){
  val result=Bundle();val context=targetContext;var activity:MainActivity?=null
  try{
   val isolated=object:ContextWrapper(context){override fun getApplicationContext():Context=this;override fun getSharedPreferences(name:String,mode:Int)=super.getSharedPreferences("home-audit-$name",mode)}
   isolated.getSharedPreferences("ui-preview",0).edit().clear().putString("theme","dark").commit()
   val store=UiStore(isolated,restoreProfiles=false)
   val editor=mutableStateOf(false);val state=mutableStateOf("connected");val viewport=mutableStateOf("normal")
   var resolvedStyle="";var resolvedShape=""
   val a=startActivitySync(Intent(context,MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as MainActivity;activity=a
   runOnMainSync{a.setContent{AppDesign(store){
    val scope=rememberCoroutineScope();val runtime=remember{VpnRuntime(scope,context,store)}
    CompositionLocalProvider(LocalVpnRuntime provides runtime,LocalHomePreview provides true,LocalHomePreviewState provides state.value){
     resolvedStyle=homeStyle(store);resolvedShape=homeShape(store)
     val density=LocalDensity.current
     androidx.compose.ui.layout.Layout(content={
      CompositionLocalProvider(LocalDensity provides Density(density.density,if(viewport.value=="large-text")1.3f else 1f)){
       Column(Modifier.fillMaxSize()){
        Box(Modifier.weight(1f)){if(editor.value)VpnDetails("home-style",store,{},{})else ConnectionScreen(store,{},{},{})}
        if(!editor.value)LiquidNavigation(0){}
       }
      }
     },modifier=Modifier.fillMaxSize().statusBarsPadding()) {measurables,constraints->
      val width=when(viewport.value){"landscape"->720.dp.roundToPx();"large-text"->320.dp.roundToPx();else->constraints.maxWidth}
      val scale=constraints.maxWidth.toFloat()/width
      val height=if(viewport.value=="landscape")340.dp.roundToPx()else (constraints.maxHeight/scale).toInt()
      val child=measurables.single().measure(Constraints.fixed(width,height))
      layout(constraints.maxWidth,constraints.maxHeight){child.placeWithLayer(0,0){scaleX=scale;scaleY=scale;transformOrigin=TransformOrigin(0f,0f)}}
     }
    }
   }}}
   fun capture(name:String){
    waitForIdleSync();SystemClock.sleep(650)
    uiAutomation.takeScreenshot()?.let{bitmap->File(context.cacheDir,"static-home-$name.png").outputStream().use{bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};bitmap.recycle()}?:error("Screenshot unavailable")
   }
   var count=0
   for(theme in listOf("dark","light"))for(design in listOf("material","glassy")){
    runOnMainSync{store.text("design",design);store.text("theme",theme);viewport.value="normal"}
    for((style,_) in homeStyles(design=="glassy")){
     runOnMainSync{store.text(homeKey(store,"style"),style);store.text(homeKey(store,"shape"),"wide");store.text(homeKey(store,"position"),"top")}
     for(s in listOf("disconnected","connecting","connected","stopping")){
      runOnMainSync{state.value=s};capture("$design-$style-$theme-$s");count++
      check(resolvedShape==homeDefaults(style,design=="glassy").shape)
     }
     for(v in listOf("landscape","large-text")){
      runOnMainSync{state.value="connected";viewport.value=v};capture("$design-$style-$theme-$v");count++
     }
     runOnMainSync{viewport.value="normal"}
    }
    runOnMainSync{editor.value=true};capture("editor-$design-$theme")
    runOnMainSync{editor.value=false;store.text(homeKey(store,"style"),"panel")};waitForIdleSync();SystemClock.sleep(100)
    check(resolvedStyle=="classic"){"Removed style did not migrate"}
    runOnMainSync{store.text(homeKey(store,"style"),if(design=="glassy")"compact"else"orbit")}
   }
   val restored=UiStore(isolated,restoreProfiles=false)
   check(restored.preference("home:material:style","")=="orbit")
   check(restored.preference("home:glassy:style","")=="compact")
   result.putString("stream","PASS $count curated home screenshots; 4 editors; stale options ignored; removed style fallback; independent preferences")
  }catch(e:Throwable){result.putString("stream","FAIL home: "+e.javaClass.simpleName+": "+e.message?.take(160))}
  finally{activity?.let{a->runOnMainSync{a.recreate()}}}
  finish(-1,result)
 }
}
