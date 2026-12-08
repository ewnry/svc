package dev.mobilevpn.preview

import android.content.Context
import android.net.*
import kotlinx.coroutines.flow.MutableStateFlow

object NetworkAccess{
 val blocked=MutableStateFlow(false)
 val available=MutableStateFlow(true)
 private var callback:ConnectivityManager.NetworkCallback?=null
 fun observe(context:Context){
  if(callback!=null)return
  val manager=context.getSystemService(ConnectivityManager::class.java)
  available.value=manager.activeNetwork!=null
  val observer=object:ConnectivityManager.NetworkCallback(){
   override fun onAvailable(network:Network){available.value=true}
   override fun onLost(network:Network){available.value=manager.activeNetwork!=null}
   override fun onBlockedStatusChanged(network:Network,isBlocked:Boolean){blocked.value=isBlocked}
  }
  callback=observer
  manager.registerDefaultNetworkCallback(observer)
 }
 fun requireAccess(){
  check(!blocked.value){"Android запретил SVC доступ к сети. Разрешите Wi-Fi и мобильный интернет в настройках приложения."}
  check(available.value){"Нет подключения к интернету. Проверьте Wi-Fi или мобильную сеть."}
 }
}
