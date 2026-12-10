package dev.mobilevpn.preview

import android.net.VpnService
import android.content.pm.PackageManager

object SplitTunnel{
 fun packages(store:UiStore):Set<String>{
  val pm=store.appContext.packageManager
  val own=store.appContext.applicationInfo.uid
  val selected=store.splitPackages.mapNotNull{runCatching{pm.getApplicationInfo(it,0)}.getOrNull()}.filter{it.uid!=own}.map{it.uid}.toSet()
  // Android applies VPN policy by UID: include siblings sharing an application's UID.
  return pm.getInstalledApplications(0).filter{it.uid in selected}.map{it.packageName}.toSet()
 }
 fun apply(builder:VpnService.Builder,store:UiStore){
  if(store.product!="SVC"){builder.addDisallowedApplication(store.appContext.packageName);return}
  val packages=packages(store)
  if(store.splitApps=="include"){
   require(packages.isNotEmpty()){"Выберите хотя бы одно приложение для VPN"}
   packages.forEach{builder.addAllowedApplication(it)}
  }else{
   builder.addDisallowedApplication(store.appContext.packageName)
   if(store.splitApps=="exclude")packages.forEach{builder.addDisallowedApplication(it)}
  }
 }
 fun rootUids(store:UiStore)=packages(store).map{store.appContext.packageManager.getApplicationInfo(it,0).uid}.distinct().sorted()
}
