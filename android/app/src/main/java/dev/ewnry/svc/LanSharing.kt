package dev.ewnry.svc

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import kotlinx.coroutines.launch
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject
import java.net.Inet4Address
import java.net.NetworkInterface
import java.util.UUID

internal data class LanAddress(val device:String,val address:String,val prefix:Int)
internal object LanSharing{
 fun addresses():List<LanAddress> =runCatching{NetworkInterface.getNetworkInterfaces().toList().filter{it.isUp&&!it.isLoopback&&!it.name.startsWith("tun")&&!it.name.startsWith("svc")&&!it.name.startsWith("rmnet")&&!it.name.startsWith("ccmni")}.flatMap{n->n.interfaceAddresses.mapNotNull{a->val ip=a.address;if(ip is Inet4Address&&ip.isSiteLocalAddress)LanAddress(n.name,ip.hostAddress!!,a.networkPrefixLength.toInt())else null}}}.getOrDefault(emptyList())
 fun enabled(store:UiStore)=store.preference("lanShare","false")=="true"
 fun password(context:Context):String=SecureLinks.load(context,"svc-lan-password")?:UUID.randomUUID().toString().replace("-","").take(20).also{SecureLinks.save(context,"svc-lan-password",it)}
 fun selected(store:UiStore):LanAddress?{
  val available=addresses()
  return available.firstOrNull{it.address==store.preference("lanShareAddress","")}?:available.firstOrNull{it.device.startsWith("wlan")||it.device.startsWith("ap")}?:available.firstOrNull()
 }
 fun downstream(store:UiStore):LanAddress?{
  val manager=store.appContext.getSystemService(android.net.ConnectivityManager::class.java)
  val upstream=manager.allNetworks.mapNotNull{manager.getLinkProperties(it)?.interfaceName}.toSet()
  return addresses().filter{it.device !in upstream&&it.prefix in 8..30}.sortedBy{if(it.device.startsWith("ap")||it.device.startsWith("swlan"))0 else 1}.firstOrNull{
   it.device.startsWith("ap")||it.device.startsWith("swlan")||it.device.startsWith("wlan")||it.device.startsWith("rndis")||it.device.startsWith("usb")||it.device.startsWith("ncm")||it.device=="bt-pan"
  }
 }
 suspend fun prepare(store:UiStore){
  val allowed=enabled(store)&&store.product=="SVC"&&!store.proxyOnly&&!store.killSwitch
  val root=allowed&&DpiRootAccess.verify()
  store.text("lanAutoRoot",root.toString())
 }
 fun autoRoot(store:UiStore)=enabled(store)&&store.preference("lanAutoRoot","false")=="true"&&!store.proxyOnly&&!store.killSwitch

 fun configure(source:String,store:UiStore):String{
  if(!enabled(store))return source
  val bind=selected(store)?:error("Выберите доступный адрес Wi-Fi или точки доступа для раздачи")
  val auth=store.preference("lanShareAuth","true")=="true"
  val password=if(auth)password(store.appContext)else""
  return ProxyConnections.open(LanPeerAccess.configure(addInbounds(source,bind.address,auth,password),LanPeerAccess.blocked(store)))
 }
 fun addInbounds(source:String,address:String,auth:Boolean,password:String):String{
  require(address.matches(Regex("[0-9.]+")));if(auth)require(password.length>=12)
  val c=JSONObject(source);val inbounds=c.optJSONArray("inbounds")?:JSONArray()
  for(protocol in listOf("http","socks")){
   val settings=JSONObject()
   if(auth)settings.put("accounts",JSONArray().put(JSONObject().put("user","svc").put("pass",password)))
   if(protocol=="socks")settings.put("auth",if(auth)"password"else"noauth").put("udp",true).put("ip",address)
   inbounds.put(JSONObject().put("tag","svc-lan-$protocol").put("listen",address).put("port",if(protocol=="http")10809 else 10810).put("protocol",protocol).put("settings",settings)
    .put("sniffing",JSONObject().put("enabled",true).put("routeOnly",true).put("destOverride",JSONArray(listOf("http","tls","quic")))))
  }
  return c.put("inbounds",inbounds).toString()
 }
}

@Composable internal fun LanSharingSettings(store:UiStore){
 val clipboard=LocalClipboardManager.current;val scope=rememberCoroutineScope()
 var revision by remember{mutableIntStateOf(0)}
 val enabled=remember(revision){LanSharing.enabled(store)}
 val available=remember(revision){LanSharing.addresses()}
 val selected=remember(revision){LanSharing.selected(store)}
 val auth=remember(revision){store.preference("lanShareAuth","true")=="true"}
 var checking by remember{mutableStateOf(false)}
 var help by remember{mutableStateOf(false)};var details by remember{mutableStateOf(false)}
 var showPassword by remember{mutableStateOf(false)};var changed by remember{mutableStateOf(false)}
 fun set(key:String,value:String){store.text(key,value);revision++;changed=true}
 Panel{SettingRow("Раздача через прокси",trailing={AppSwitch(enabled,{value->
  set("lanShare",value.toString())
  if(value){checking=true;scope.launch{try{LanSharing.prepare(store)}finally{checking=false;revision++}}}else store.text("lanAutoRoot","false")
 },enabled=!checking)})}
 if(enabled){
  if(selected==null)SettingRow("Подключите Wi-Fi или включите точку доступа",onClick={revision++})
  else{
   Panel{
    SettingRow("Адрес",value=selected.address,onClick={clipboard.setText(AnnotatedString(selected.address))})
    Sep();SettingRow("HTTP",value="10809",onClick={clipboard.setText(AnnotatedString("${selected.address}:10809"))})
    Sep();SettingRow("SOCKS5",value="10810",onClick={clipboard.setText(AnnotatedString("${selected.address}:10810"))})
    if(auth){Sep();SettingRow("Логин",value="svc");Sep();SettingRow("Пароль",onClick={showPassword=true})}else{Sep();SettingRow("Защита",value="Без пароля",onClick={details=true})}
   }
  }
  SettingRow("Как подключить устройство",icon=Icons.Outlined.HelpOutline,onClick={help=true})
  SettingRow("Дополнительно",onClick={details=!details},trailing={VIcon(if(details)Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,null)})
  AnimatedVisibility(details,enter=fadeIn(tween(if(LocalLook.current.reduced)0 else 180))+expandVertically(tween(if(LocalLook.current.reduced)0 else 240)),exit=fadeOut(tween(if(LocalLook.current.reduced)0 else 120))+shrinkVertically(tween(if(LocalLook.current.reduced)0 else 200))){Column{Panel{
   SettingChoice("Сеть",available.map{it.address to "${it.address} · ${it.device}"},selected?.address.orEmpty()){set("lanShareAddress",it)}
   Sep();SettingRow("Защита паролем",trailing={AppSwitch(auth){set("lanShareAuth",it.toString())}})
   Sep();SettingRow("Обновить адреса",onClick={revision++})
  };if(!auth)Txt("Без пароля доступ открыт всем устройствам в этой сети",size=13,color=MaterialTheme.colorScheme.error,maxLines=3)}}
 }
 if(changed&&!checking&&VpnControl.active())Action("Применить",Modifier.fillMaxWidth()){VpnControl.switchServer(store.appContext,store.selected);changed=false}
 if(help)RpcSheet("Подключение устройства",{help=false}){
  Txt("Wi-Fi · Прокси · Вручную",size=15,secondary=true)
  Panel{
   SettingRow("Адрес",value=selected?.address?:"—",onClick={selected?.let{clipboard.setText(AnnotatedString(it.address))}})
   Sep();SettingRow("HTTP",value="10809",onClick={selected?.let{clipboard.setText(AnnotatedString("${it.address}:10809"))}})
   Sep();SettingRow("SOCKS5",value="10810",onClick={selected?.let{clipboard.setText(AnnotatedString("${it.address}:10810"))}})
   if(auth){Sep();SettingRow("Логин",value="svc");Sep();SettingRow("Пароль",onClick={showPassword=true})}
  }
  Txt("Введите адрес и порт в настройках прокси другого устройства.",size=14,secondary=true,maxLines=3)
  Txt("Прокси: HTTP и SOCKS5. Приложения, игнорирующие прокси, могут идти напрямую.",size=13,secondary=true,maxLines=4)
  Txt("Root: клиенты точки доступа используют телефон как шлюз. IPv4 проходит через VPN, IPv6 блокируется. В общей Wi-Fi-сети нужен прокси.",size=13,secondary=true,maxLines=5)
  if(!auth)Txt("Без пароля доступ открыт всем устройствам в этой сети",size=13,color=MaterialTheme.colorScheme.error,maxLines=3)
 }
 if(showPassword)RpcAlert("Пароль прокси",message=LanSharing.password(store.appContext),confirmLabel="Копировать",onDismiss={showPassword=false},onConfirm={clipboard.setText(AnnotatedString(LanSharing.password(store.appContext)));showPassword=false})
}
