package dev.mobilevpn.preview

import android.app.Instrumentation
import android.app.LocaleManager
import android.os.*
import android.content.*
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Modifier
import java.io.File

class LanguageVisualRunner:Instrumentation(){
 override fun onCreate(arguments:Bundle?){super.onCreate(arguments);start()}
 override fun onStart(){
  val result=Bundle();val context=targetContext
  val locales=context.getSystemService(LocaleManager::class.java);val original=locales.applicationLocales
  var activity:MainActivity?=null
  try{
   locales.applicationLocales=LocaleList.forLanguageTags("en");SystemClock.sleep(500);L10n.refresh(context)
   check(L10n.text("Настройки")=="Settings")
   check(L10n.text("Проверено 12 из 40")=="Checked 12 of 40")
   val isolated=object:ContextWrapper(context){override fun getApplicationContext():Context=this;override fun getSharedPreferences(name:String,mode:Int)=super.getSharedPreferences("language-audit-$name",mode)}
   isolated.getSharedPreferences("ui-preview",0).edit().clear().putString("theme","dark").commit()
   val store=UiStore(isolated,restoreProfiles=false)
   val screen=mutableIntStateOf(0)
   val a=startActivitySync(Intent(context,MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as MainActivity;activity=a
   runOnMainSync{a.setContent{AppDesign(store){val scope=rememberCoroutineScope();val runtime=remember{VpnRuntime(scope,context,store)};CompositionLocalProvider(LocalVpnRuntime provides runtime){Column(Modifier.fillMaxSize().statusBarsPadding()){
    Box(Modifier.weight(1f)){when(screen.intValue){0->RpcSettings(store,{});1->VpnDetails("spoofer",store,{},{});2->VpnDetails("updates",store,{},{});3->VpnDetails("language",store,{},{});else->ConnectionScreen(store,{},{})}}
    if(screen.intValue==0)LiquidNavigation(2){}
   }}}}}
   for(design in listOf("material","glassy")){
    runOnMainSync{store.text("design",design)};SystemClock.sleep(700)
    for(page in 0..4){runOnMainSync{screen.intValue=page};SystemClock.sleep(650)
     uiAutomation.takeScreenshot()?.let{bitmap->File(context.cacheDir,"english-$design-$page.png").outputStream().use{bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};bitmap.recycle()}
    }
   }
   locales.applicationLocales=LocaleList.forLanguageTags("ru");SystemClock.sleep(300);L10n.refresh(context)
   check(L10n.text("Настройки")=="Настройки")
   result.putString("stream","PASS English/Russian switching, dynamic labels; 10 screens captured across Material and Glassy")
  }catch(e:Throwable){result.putString("stream","FAIL language: "+e.javaClass.simpleName+": "+e.message?.take(100))}
  finally{locales.applicationLocales=original;L10n.refresh(context);activity?.let{a->runOnMainSync{a.recreate()}}}
  context.getSharedPreferences("vpn-diagnostics",0).edit().putString("language-test",result.getString("stream")).commit()
  finish(-1,result)
 }
}
