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

class SubscriptionUiRunner:Instrumentation(){
 override fun onCreate(arguments:Bundle?){super.onCreate(arguments);start()}
 override fun onStart(){
  val out=Bundle();var activity:MainActivity?=null
  try{
   val c=targetContext
   check(formatTraffic(1_000_000_000_000).startsWith("1 "))
   check(formatTraffic(999_999_999_999).startsWith(if(L10n.english)"999.99 "else"999,99 "))
   check(formatTraffic(1_800_000_000_000).startsWith(if(L10n.english)"1.8 "else"1,8 "))
   check(formatTraffic(-1).startsWith("0 "))
   val now=System.currentTimeMillis();val day=86400000L
   val quota=Subscription("Личная подписка",now+20*day,250_000_000_000,1_800_000_000_000,trackedFrom=now-10*day)
   check(kotlin.math.abs(allowanceFraction(quota,now)!!-(1f-250f/1800f))<.0001f)
   check(allowanceFraction(quota.copy(usedBytes=2_000_000_000_000),now)==0f)
   check(allowanceFraction(quota.copy(usedBytes=null),now)==null)
   check(allowanceFraction(Subscription("Срок",now+5*day,trackedFrom=now-25*day),now)!!<.17f)
   check(allowanceFraction(Subscription("Нет данных"),now)==null)
   check(daysRemaining(now+day/2,now)==1L)
   val isolated=object:ContextWrapper(c){override fun getApplicationContext():Context=this;override fun getSharedPreferences(name:String,mode:Int)=super.getSharedPreferences("subscription-ui-$name",mode)}
   isolated.getSharedPreferences("ui-preview",0).edit().clear().commit()
   val store=UiStore(isolated,false);store.addSubscription("Срок")
   store.updateMetadata(Subscription("Срок",now+30*day))
   val start=store.subscriptions.first{it.name=="Срок"}.trackedFrom!!
   store.updateMetadata(Subscription("Срок",now+30*day));check(store.subscriptions.first{it.name=="Срок"}.trackedFrom==start)
   check(UiStore(isolated,false).subscriptions.first{it.name=="Срок"}.trackedFrom==start)
   val about=mutableStateOf(false)
   val a=startActivitySync(Intent().setClassName(c.packageName,"dev.mobilevpn.preview.MainActivity").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as MainActivity;activity=a
   runOnMainSync{a.setContent{AppDesign(store){Column(Modifier.fillMaxSize().statusBarsPadding().padding(20.dp),verticalArrangement=Arrangement.spacedBy(16.dp)){
    if(about.value)AboutSettings()else{
     Txt("Подписка",size=30,bold=true)
     for(sub in listOf(quota,Subscription("Срок",now+5*day,trackedFrom=now-25*day),Subscription("Нет данных"),quota.copy(usedBytes=990_000_000_000))){Panel{Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(7.dp)){SubscriptionAllowance(sub,600)}}}
    }
   }}}}
   for(design in listOf("material","glassy"))for(theme in listOf("dark","light"))for(page in listOf(false,true)){
    runOnMainSync{store.text("design",design);store.text("theme",theme);about.value=page};waitForIdleSync();SystemClock.sleep(650)
    uiAutomation.takeScreenshot()?.let{b->File(c.cacheDir,"subscription-ui-$design-$theme-${if(page)"about"else"allowance"}.png").outputStream().use{b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};b.recycle()}
   }
   out.putString("stream","PASS traffic units/rounding, quota/expiry/no-data fractions, deadline persistence; 8 Material/Glassy about/allowance screenshots")
  }catch(e:Throwable){out.putString("stream","FAIL subscription UI: ${e.javaClass.simpleName}: ${e.message?.take(100)}")}
  finally{activity?.let{a->runOnMainSync{a.recreate()}}}
  finish(-1,out)
 }
}
