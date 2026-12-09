package dev.mobilevpn.preview

import android.app.Instrumentation
import android.content.*
import android.os.*
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Modifier
import kotlinx.coroutines.runBlocking
import java.io.File

class DpiUiRunner:Instrumentation(){
 override fun onCreate(args:Bundle?){super.onCreate(args);start()}
 override fun onStart(){
  val c=targetContext;val out=Bundle()
  try{
   val isolated=object:ContextWrapper(c){override fun getApplicationContext():Context=this;override fun getSharedPreferences(name:String,mode:Int)=super.getSharedPreferences("dpi-ui-check-$name",mode)}
   isolated.getSharedPreferences("ui-preview",0).edit().clear().commit()
   val store=UiStore(isolated,false)
   store.text("product","SDP")
   val z=DpiCatalog.all(c).first{it.engine=="zapret2"}
   store.text("dpiStrategy",z.id)
   check(DpiCatalog.available(store).none{it.engine=="zapret2"})
   check(DpiCatalog.selected(store).engine!="zapret2")
   store.text("dpiBackend","Root")
   check(DpiCatalog.available(store).none{it.engine=="zapret2"})
   check(runBlocking{DpiRootAccess.verify()}){"Root grant not confirmed"}
   check(DpiCatalog.available(store).any{it.engine=="zapret2"})
   store.text("dpiBackend","Обычный")
   val collections=DpiCollections(store)
   collections.save(null,"Проверка",listOf(z.id,DpiCatalog.selected(store).id))
   collections.choose(collections.folders.last().id)
   check(collections.visible("",emptyMap()).none{it.engine=="zapret2"})
   collections.choose("all")
   check(optionQualifier("SVC · VPN")==("SVC" to "VPN"))
   check(optionQualifier("SDP · DPI")==("SDP" to "DPI"))
   val page=mutableStateOf("strategies")
   val activity=startActivitySync(Intent().setClassName(c.packageName,"dev.mobilevpn.preview.MainActivity").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as MainActivity
   SystemClock.sleep(1200)
   val window=uiAutomation.rootInActiveWindow
   if(window?.packageName?.toString()=="android")window.findAccessibilityNodeInfosByText("OK").firstOrNull()?.performAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_CLICK)
   runOnMainSync{activity.setContent{val scope=rememberCoroutineScope();val runtime=remember{VpnRuntime(scope,c,store)};AppDesign(store){CompositionLocalProvider(LocalVpnRuntime provides runtime){Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()){when(page.value){"strategies"->DpiStrategies(store);"tgws"->Column(Modifier.fillMaxSize()){Box(Modifier.weight(1f)){DpiHome(store,{},{},{})};LiquidNavigation(0){}};"guide"->AppDialog("TG WS",{}){TgWsGuide()};"checks"->DpiCheckSettings(store){};"report"->AppDialog("ByeByeDPI 002",{}){DpiCheckReport(DpiResult(6,8,35,sites=DpiSites.all.filter{it.default}.map{DpiSiteResult(it.id,it.name,it.control,if(it.id in listOf("telegram","wikipedia"))null else 35,if(it.id=="telegram")"Таймаут"else if(it.id=="wikipedia")"HTTP 403"else null)}))};else->DpiSettings(store){}}}}}}}
   for(design in listOf("material","glassy"))for(p in listOf("strategies","settings","checks","report","tgws","guide")){
    runOnMainSync{store.text("design",design);store.text("theme","dark");store.text("dpiStrategy",if(p in listOf("tgws","guide"))"tgws"else DpiCatalog.all(c).first{it.engine=="byedpi"}.id);page.value=p}
    waitForIdleSync();SystemClock.sleep(900)
    uiAutomation.takeScreenshot()?.let{b->File(c.cacheDir,"sdp-ui-$design-$p.png").outputStream().use{b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};b.recycle()}
   }
   runOnMainSync{activity.recreate()}
   out.putString("stream","PASS root-only catalog, selected fallback, group filter, mode badges; 12 UI screenshots")
  }catch(e:Throwable){out.putString("stream","FAIL ${e.javaClass.simpleName}: ${e.message?.take(180)}")}
  finish(0,out)
 }
}
