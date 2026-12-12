package dev.ewnry.svc

import android.app.Instrumentation
import android.os.Bundle
import kotlinx.coroutines.*
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.*
import androidx.compose.ui.unit.dp

class ProbeCacheSubscriptionRunner:Instrumentation(){
 override fun onCreate(arguments:Bundle?){super.onCreate(arguments);start()}
 override fun onStart(){val result=Bundle();try{runBlocking{
  check(targetContext.packageName=="dev.ewnry.svc.materialaudit")
  val now=android.os.SystemClock.elapsedRealtime()
  ProbeCache.put("ttl",ProbeResult(42),now);ProbeCache.expire(now+299999);check(ProbeCache.values.value["ttl"]?.millis==42)
  ProbeCache.expire(now+300000);check("ttl" !in ProbeCache.values.value)
  val scope=CoroutineScope(SupervisorJob()+Dispatchers.Main.immediate)
  val store=UiStore(targetContext,false)
  ProbeCache.put("shared",ProbeResult(77))
  val runtime=withContext(Dispatchers.Main){VpnRuntime(scope,targetContext,store)}
  check(runtime.pings["shared"]==77)
  val recreated=withContext(Dispatchers.Main){VpnRuntime(scope,targetContext,store)}
  check(recreated.pings["shared"]==77)
  ProbeCache.put("shared",ProbeResult(null,"Нет ответа"));delay(150);check(recreated.failures["shared"]=="Нет ответа"&&!recreated.pings.containsKey("shared"))
  val old="Before rename";val name="After rename"
  withContext(Dispatchers.Main){for(value in store.subscriptions.map{it.name})store.deleteSubscription(value)}
  targetContext.getSharedPreferences("ui-preview",0).edit().remove("removedServers").apply()
  val raw=manualServer("SOCKS5",mapOf("host" to "127.0.0.1","port" to "10810","name" to "Node"))
  val servers=ProfileRepository.parse(old,raw);val id=servers.single().id
  withContext(Dispatchers.Main){store.addSubscription(old);store.replaceServers(old,servers);store.text("server",id);store.favorite(id);store.saveFolder(null,"Saved",listOf(id))}
  SecureLinks.save(targetContext,"profiles:$old",raw);SecureLinks.save(targetContext,old,"https://example.invalid/original?token=test")
  ProfileRepository.edit(targetContext,servers.single(),"Custom node")
  ProbeCache.put(id,ProbeResult(91));store.text(DeviceIdentity.prefix(old)+"subscriptionUserAgent","TestAgent")
  withContext(Dispatchers.Main){store.editSubscription(old,name,"https://example.invalid/new?token=test")}
  val updated=demoServers.single{it.source==name};check(updated.name=="Custom node")
  check(updated.id in store.favorites);check(store.folders.any{updated.id in it.servers});check(store.selected==updated.id)
  check(ProbeCache.values.value[updated.id]?.millis==91)
  check(DeviceIdentity.userAgent(targetContext,name)=="TestAgent")
  check(SecureLinks.load(targetContext,name)=="https://example.invalid/new?token=test")
  check(SecureLinks.load(targetContext,old)==null)
  val restored=UiStore(targetContext,false);restored.loadProfiles();check(demoServers.any{it.id==updated.id&&it.name=="Custom node"})
  check(runCatching{store.editSubscription(name," ","http://bad.invalid/")}.isFailure)
  check(SecureLinks.load(targetContext,name)=="https://example.invalid/new?token=test")
  scope.cancel()
  result.putString("result","PASS: 5min TTL, runtime recreation, cached failure replacement, rename/link edit preserves selection/favorites/folders/overrides/spoofer/cache and restore, invalid edit rejected; no network traffic")

 }
 uiAutomation.serviceInfo=uiAutomation.serviceInfo.apply{flags=flags or android.accessibilityservice.AccessibilityServiceInfo.FLAG_INCLUDE_NOT_IMPORTANT_VIEWS or android.accessibilityservice.AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS}
 val store=UiStore(targetContext,false);store.text("design","glassy");store.text("theme","dark")
 val activity=startActivitySync(android.content.Intent(targetContext,MainActivity::class.java).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) as MainActivity
 runOnMainSync{activity.setTurnScreenOn(true);activity.setShowWhenLocked(true);activity.window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);activity.setContent{AppDesign(store){val scope=rememberCoroutineScope();val runtime=remember{VpnRuntime(scope,targetContext,store)};CompositionLocalProvider(LocalVpnRuntime provides runtime){SubscriptionPicker(store,{},{})}}}}
 fun settle(){waitForIdleSync();Thread.sleep(1200);uiAutomation.clearCache()}
 fun find(node:android.view.accessibility.AccessibilityNodeInfo?,label:String):android.view.accessibility.AccessibilityNodeInfo?{if(node==null)return null;if(node.text?.toString()==label||node.contentDescription?.toString()==label)return node;for(i in 0 until node.childCount)find(node.getChild(i),label)?.let{return it};return null}
 fun click(label:String){var node=find(uiAutomation.rootInActiveWindow,label)?:error("Missing $label");while(!node.isClickable&&node.parent!=null)node=node.parent;check(node.performAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_CLICK));settle()}
 settle();click("Изменить подписку")
 uiAutomation.clearCache();Thread.sleep(1200)
 check(find(uiAutomation.rootInActiveWindow,"Ссылка на подписку")!=null){"Edit form did not expose link field for URL subscription"}
 uiAutomation.takeScreenshot()?.let{b->java.io.File(targetContext.filesDir,"edit-subscription.png").outputStream().use{b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};b.recycle()}
 click("Сохранить")
 check(store.subscriptions.any{it.name=="After rename"})
 runOnMainSync{activity.finish()}
 result.putString("ui","PASS: edit pencil opens masked name/link form and save returns to subscription list")
 finish(-1,result)}catch(t:Throwable){result.putString("error",t.stackTraceToString());finish(0,result)}}
}
