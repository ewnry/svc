package dev.mobilevpn.preview

import android.app.Instrumentation
import android.os.*
import android.content.*
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Modifier
import java.io.File

class VisualAuditRunner:Instrumentation(){
 override fun onCreate(arguments:Bundle?){super.onCreate(arguments);start()}
 override fun onStart(){
  val report=mutableListOf<String>();val result=Bundle();var activity:MainActivity?=null
  try{
   val context=targetContext
   val isolated=object:ContextWrapper(context){override fun getApplicationContext():Context=this;override fun getSharedPreferences(name:String,mode:Int)=super.getSharedPreferences("visual-audit-$name",mode)}
   val prefs=isolated.getSharedPreferences("ui-preview",0)
   prefs.edit().clear().putString("theme","dark").putBoolean("expert",true).commit()
   val store=UiStore(isolated,restoreProfiles=false)
   val screen=mutableIntStateOf(0)
   val a=startActivitySync(Intent(context,MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as MainActivity;activity=a
   val frames=java.util.concurrent.CopyOnWriteArrayList<Long>()
   runOnMainSync{
    a.window.addOnFrameMetricsAvailableListener({_,metrics,_->frames.add(metrics.getMetric(android.view.FrameMetrics.TOTAL_DURATION))},Handler(Looper.getMainLooper()))
    a.setContent{AppDesign(store){val scope=rememberCoroutineScope();val runtime=remember{VpnRuntime(scope,context,store)};CompositionLocalProvider(LocalVpnRuntime provides runtime){Column(Modifier.fillMaxSize().statusBarsPadding()){
     Box(Modifier.weight(1f)){AnimatedContent(screen.intValue,transitionSpec={(fadeIn(tween(180))+slideInHorizontally(tween(300)){it/12}) togetherWith fadeOut(tween(120))},label="audit"){page->when(page){0->ConnectionScreen(store,{},{ });1->ServerHub(store,{});2->RpcSettings(store,{});3->VpnDetails("probe",store,{screen.intValue=2},{});else->Column{PageHeader("Проверка серверов");androidx.compose.foundation.layout.Box{SettingRow("Способ",value="Интернет",onClick={});RpcGlassMenu(true,{}){listOf("Интернет","Прокси · GET","Прокси · HEAD","TCP","ICMP").forEach{GMenuItem(it,selected=it=="Интернет",onClick={})}}}}}}}
     if(screen.intValue<3)LiquidNavigation(screen.intValue){screen.intValue=it}
    }}}}
   }
   for(design in listOf("material","glassy")){
    runOnMainSync{store.text("design",design)};Thread.sleep(1200)
    for(page in 0..4){
     runOnMainSync{screen.intValue=page};Thread.sleep(800)
     uiAutomation.takeScreenshot()?.let{bitmap->File(context.cacheDir,"audit-$design-$page.png").outputStream().use{bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};bitmap.recycle()}
    }
    frames.clear()
    repeat(12){i->runOnMainSync{screen.intValue=i%3};Thread.sleep(400)}
    val times=frames.sorted();if(times.isNotEmpty())report.add("$design frames=${times.size} p50=${times[times.size/2]/1_000_000}ms p95=${times[(times.size*.95).toInt().coerceAtMost(times.lastIndex)]/1_000_000}ms")
   }
  }catch(e:Throwable){report.add("FAIL "+e.javaClass.simpleName+": "+e.message?.take(160))}
  finally{activity?.let{a->runOnMainSync{a.recreate()}}}
  result.putString("stream",report.joinToString("\n"));finish(-1,result)
 }
}
