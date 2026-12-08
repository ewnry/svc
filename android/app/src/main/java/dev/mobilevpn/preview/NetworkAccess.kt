package dev.mobilevpn.preview

import android.content.Context
import android.net.*
import kotlinx.coroutines.flow.MutableStateFlow

object NetworkAccess{
 val blocked=MutableStateFlow(false)
 val available=MutableStateFlow(true)
 val changes=MutableStateFlow(0L)
 private var callback:ConnectivityManager.NetworkCallback?=null
 fun observe(context:Context){
  if(callback!=null)return
  val manager=context.getSystemService(ConnectivityManager::class.java)
  available.value=manager.activeNetwork!=null
  var current=manager.activeNetwork
  val observer=object:ConnectivityManager.NetworkCallback(){
   override fun onAvailable(network:Network){if(current!=network)changes.value++;current=network;blocked.value=false;available.value=true}
   override fun onLost(network:Network){if(current==network){current=null;available.value=false;blocked.value=false}}
   override fun onBlockedStatusChanged(network:Network,isBlocked:Boolean){if(current==network)blocked.value=isBlocked}
  }
  callback=observer
  manager.registerDefaultNetworkCallback(observer)
 }
 fun requireAccess(){
  check(!blocked.value){"Android запретил SVC доступ к сети. Разрешите Wi-Fi и мобильный интернет в настройках приложения."}
  check(available.value){"Нет подключения к интернету. Проверьте Wi-Fi или мобильную сеть."}
 }
}
