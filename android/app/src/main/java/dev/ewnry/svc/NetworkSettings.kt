package dev.ewnry.svc

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

val LocalFloatingDockInset=staticCompositionLocalOf{0.dp}

@Composable fun SplitSettings(store:UiStore,open:(String)->Unit){
 Panel{SettingRow("Приложения",value=when(store.splitApps){"include"->"Только выбранные";"exclude"->"Кроме выбранных";else->"Все приложения"},onClick={open("apps")});Sep();SettingRow("Сайты",value=if(store.rules.isEmpty())"Нет правил"else "${store.rules.size}",onClick={open("rules")})}
 Txt("Правила сайтов действуют внутри выбранных приложений. Приложения вне VPN всегда подключаются напрямую.",size=13,secondary=true,maxLines=4)
}
private data class SplitApp(val id:String,val name:String,val uid:Int,val system:Boolean)
@Composable fun SplitAppSettings(store:UiStore){
 var system by remember{mutableStateOf(false)};var search by remember{mutableStateOf("")};var apps by remember{mutableStateOf<List<SplitApp>?>(null)}
 LaunchedEffect(Unit){apps=withContext(Dispatchers.IO){val pm=store.appContext.packageManager;pm.getInstalledPackages(android.content.pm.PackageManager.GET_PERMISSIONS).filter{it.requestedPermissions?.contains(android.Manifest.permission.INTERNET)==true}.mapNotNull{pkg->pkg.applicationInfo?.takeIf{it.uid!=store.appContext.applicationInfo.uid}?.let{SplitApp(pkg.packageName,pm.getApplicationLabel(it).toString(),it.uid,(it.flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM)!=0)}}.sortedBy{it.name.lowercase()}}}
 Panel{listOf("all" to "Все приложения","include" to "Только выбранные","exclude" to "Кроме выбранных").forEachIndexed{i,(key,label)->if(i>0)Sep();ChoiceRow(label,store.splitApps==key,{store.text("splitApps",key)})}}
 if(store.splitApps!="all"){
  AppField(search,{search=it},"Поиск приложений","")
  Panel{SettingRow("Системные приложения",trailing={RpcToggle(system){system=it}})}
  Txt("Выбрано: ${store.splitPackages.size}",size=13,secondary=true)
  if(apps==null)Txt("Загрузка…",size=14,secondary=true)else{
   val visible=apps!!.filter{(system||!it.system||it.id in store.splitPackages)&&(it.name.contains(search,true)||it.id.contains(search,true))}
   Panel{LazyColumn(Modifier.fillMaxWidth().heightIn(max=480.dp)){itemsIndexed(visible,key={_,app->app.id}){i,app->if(i>0)Sep();val selected=app.id in store.splitPackages;Row(verticalAlignment=Alignment.CenterVertically){
    val icon by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null,app.id){value=withContext(Dispatchers.IO){runCatching{store.appContext.packageManager.getApplicationIcon(app.id).toBitmap(72,72).asImageBitmap()}.getOrNull()}}
    icon?.let{Image(it,null,Modifier.padding(start=16.dp).size(32.dp))}
    Box(Modifier.weight(1f)){SettingRow(app.name,onClick={store.setSplitPackage(app.id,!selected)},trailing={RpcToggle(selected){store.setSplitPackage(app.id,it)}})}}}}}
   if(visible.isEmpty())Txt("Ничего не найдено",size=14,secondary=true)
  }
 }
}
@Composable fun KillSettings(store:UiStore){
 Panel{SettingRow("Kill switch",subtitle="Блокировать сеть при сбое VPN",trailing={RpcToggle(store.killSwitch){enabled->store.toggle("killSwitch",enabled);if(enabled){store.text("backend","Обычный");if(store.proxyOnly)store.text("connectionOutput","tun")}}})}
 if(store.killSwitch)Txt("При обрыве интернет останется заблокированным до подключения или ручного отключения защиты. Работает в обычном режиме VPN.",size=13,secondary=true,maxLines=5)
 Panel{SettingRow("Защита Android",value="Открыть",onClick={store.appContext.startActivity(Intent(Settings.ACTION_VPN_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))})}
 Txt("В настройках Android включите «Постоянная VPN» и «Блокировать соединения без VPN». Исключённые приложения тоже потеряют доступ к сети.",size=13,secondary=true,maxLines=7)
}
@Composable fun DnsSettings(store:UiStore){
 var custom by remember{mutableStateOf(false)};var input by remember{mutableStateOf(store.dnsAddress)}
 var transport by remember{mutableStateOf(store.preference("dnsTransport","doh"))}
 Panel{ChoiceRow("Автоматически",store.dns=="Автоматически",{store.text("dns","Автоматически")});DnsProfiles.all.forEach{p->Sep();ChoiceRow(p.name,DnsProfiles.selected(store)?.id==p.id,{if(p.dotHost==null&&transport=="dot"){transport="doh";store.text("dnsTransport","doh")};store.text("dns",p.id)},p.detail)};Sep();ChoiceRow("Свой DNS",store.dns=="Свой DNS",{input=store.dnsAddress;custom=true})}
 DnsProfiles.selected(store)?.let{profile->
  Panel{SettingChoice("Шифрование",buildList{add("doh" to "DoH");if(profile.dotHost!=null)add("dot" to "DoT");add("plain" to "Без шифрования")},transport){transport=it;store.text("dnsTransport",it)}}
  Txt(if(transport=="plain")"${profile.ip} / ${profile.secondary}"else profile.address(transport),size=13,secondary=true,maxLines=3)
 }
 if(store.dns=="Свой DNS")Panel{SettingRow("Адрес DNS",value=store.dnsAddress,onClick={input=store.dnsAddress;custom=true})}
 if(custom)AppDialog("Свой DNS",{custom=false}){AppField(input,{input=it},"IP, HTTPS или tls://","https://dns.quad9.net/dns-query");Action("Сохранить",Modifier.fillMaxWidth(),runCatching{DnsAddress.normalize(input)}.isSuccess){store.text("dnsAddress",DnsAddress.normalize(input));store.text("dns","Свой DNS");custom=false}}
}
