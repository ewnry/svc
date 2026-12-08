package dev.mobilevpn.preview

import android.app.Instrumentation
import android.content.*
import android.os.*
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.io.File

class RoutingIpVisualRunner:Instrumentation(){
 override fun onCreate(arguments:Bundle?){super.onCreate(arguments);start()}
 override fun onStart(){
  val out=Bundle();var activity:MainActivity?=null
  try{
   val c=targetContext
   val isolated=object:ContextWrapper(c){override fun getApplicationContext():Context=this;override fun getSharedPreferences(name:String,mode:Int)=super.getSharedPreferences("routing-visual-$name",mode)}
   isolated.getSharedPreferences("ui-preview",0).edit().clear().commit()
   val store=UiStore(isolated,false)
   val a=startActivitySync(Intent().setClassName(c.packageName,"dev.mobilevpn.preview.MainActivity").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as MainActivity;activity=a
   runOnMainSync{a.setContent{AppDesign(store){VpnDetails("tunnel",store,{}, {})}}}
   for(design in listOf("material","glassy"))for(theme in listOf("dark","light")){
    runOnMainSync{store.text("design",design);store.text("theme",theme)};waitForIdleSync();SystemClock.sleep(800)
    uiAutomation.takeScreenshot()?.let{b->File(c.cacheDir,"routing-ip-$design-$theme.png").outputStream().use{b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};b.recycle()}
   }
   out.putString("stream","PASS four routing screens: Material/Glassy light/dark")
  }catch(e:Throwable){out.putString("stream","FAIL ${e.javaClass.simpleName}: ${e.message?.take(100)}")}
  finally{activity?.let{a->runOnMainSync{a.recreate()}}}
  finish(-1,out)
 }
}
