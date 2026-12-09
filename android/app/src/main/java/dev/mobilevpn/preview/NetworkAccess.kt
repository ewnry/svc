package dev.mobilevpn.preview

import android.content.Context
import android.net.*
import kotlinx.coroutines.flow.MutableStateFlow

object NetworkAccess{
 val blocked=MutableStateFlow(false)
 val available=MutableStateFlow(true)
 val changes=MutableStateFlow(0L)
 private var callback:ConnectivityManager.NetworkCallback?=null
 private var physicalNetwork:Network?=null
 private var physicalIpv6:Boolean?=null
 private fun ipv6(properties:LinkProperties?)=properties!=null&&properties.routes.any{it.isDefaultRoute&&it.destination.address is java.net.Inet6Address}&&properties.linkAddresses.any{it.address is java.net.Inet6Address&&!it.address.isLinkLocalAddress&&!it.address.isLoopbackAddress&&!it.address.isAnyLocalAddress}
 fun directIpv6Available(context:Context):Boolean{
  val manager=context.getSystemService(ConnectivityManager::class.java)
  val network=manager.activeNetwork?.takeIf{manager.getNetworkCapabilities(it)?.hasTransport(NetworkCapabilities.TRANSPORT_VPN)==false}?:physicalNetwork?.takeIf{manager.getNetworkCapabilities(it)!=null}?:manager.allNetworks.filter{manager.getNetworkCapabilities(it)?.let{c->!c.hasTransport(NetworkCapabilities.TRANSPORT_VPN)&&c.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)}==true}.sortedByDescending{manager.getNetworkCapabilities(it)?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)==true}.firstOrNull()?:return false
  return ipv6(manager.getLinkProperties(network))
 }
 fun observe(context:Context){
  if(callback!=null)return
  val manager=context.getSystemService(ConnectivityManager::class.java)
  available.value=manager.activeNetwork!=null
  var current=manager.activeNetwork
  physicalNetwork=current?.takeIf{manager.getNetworkCapabilities(it)?.hasTransport(NetworkCapabilities.TRANSPORT_VPN)==false}
  physicalIpv6=physicalNetwork?.let{ipv6(manager.getLinkProperties(it))}
  val observer=object:ConnectivityManager.NetworkCallback(){
   override fun onAvailable(network:Network){if(current!=network)changes.value++;current=network;blocked.value=false;available.value=true;if(manager.getNetworkCapabilities(network)?.hasTransport(NetworkCapabilities.TRANSPORT_VPN)==false){physicalNetwork=network;physicalIpv6=ipv6(manager.getLinkProperties(network))}}
   override fun onLinkPropertiesChanged(network:Network,properties:LinkProperties){if(network==physicalNetwork){val value=ipv6(properties);if(physicalIpv6!=null&&physicalIpv6!=value)changes.value++;physicalIpv6=value}}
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
