package dev.mobilevpn.preview

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*

@Composable fun ExpertModeToggle(store:UiStore){
 SettingRow("Подробные настройки",trailing={if(LocalLook.current.glass)GSwitch(store.expert,{store.toggle("expert",it)})else AppSwitch(store.expert){store.toggle("expert",it)}})
}
@Composable fun ExpertSettings(page:String,store:UiStore,open:(String)->Unit){
 var revision by remember{mutableIntStateOf(0)}
 fun set(key:String,value:String){store.text(key,value);revision++}
 var profileDraft by remember{mutableStateOf<org.json.JSONObject?>(null)}
 
 var picker by remember{mutableStateOf<String?>(null)};var input by remember{mutableStateOf("")}
 val currentPreset=remember(revision){RoutingPresets.selected(store)}
 @Composable fun flag(key:String,label:String,default:Boolean=false){
  val checked=remember(revision){ExpertConfig.flag(store,key,default)}
  SettingRow(label,trailing={if(LocalLook.current.glass)GSwitch(checked,{set(key,it.toString())})else AppSwitch(checked){set(key,it.toString())}})
 }
 @Composable fun value(key:String,label:String,default:String){val values=when(key){"expertMtu"->listOf("1280","1400","1420","1500");"expertDnsQuery"->listOf("UseIP","UseIPv4","UseIPv6");else->listOf("AsIs","IPIfNonMatch","IPOnDemand")};SettingChoice(label,values.map{it to it},remember(revision){store.preference(key,default)}){set(key,it)}}
 if(!store.expert){Panel{ExpertModeToggle(store)};return}
 when(page){
  "advanced/identity"->DeviceIdentitySettings(store)
  "advanced"->{
   Panel{SettingRow("Устройство и подписки",icon=Icons.Outlined.PhoneAndroid,onClick={open("advanced/identity")});Sep();SettingRow("Маршрутизация",icon=Icons.Outlined.AltRoute,onClick={open("advanced/routing")});Sep();SettingRow("Подключение",icon=Icons.Outlined.PowerSettingsNew,onClick={open("advanced/connection")});Sep();SettingRow("DNS",icon=Icons.Outlined.Language,onClick={open("advanced/dns")});Sep();SettingRow("Фрагментация и шумы",icon=Icons.Outlined.Tune,onClick={open("advanced/packets")});Sep();SettingRow("Проверка серверов",icon=Icons.Outlined.NetworkCheck,onClick={open("probe")})}
   Txt("Изменения соединения применяются после переподключения.",size=13,secondary=true,maxLines=3)
  }
  "advanced/routing"->{
   Panel{SettingRow("Режим",value=store.mode,onClick={open("tunnel")});Sep();SettingChoice("Профиль обхода РФ",RoutingPresets.all(store).filter{it.id!="whitelist"}.map{it.id to it.name},currentPreset.id){set("rfPreset",it)};Sep();SettingChoice("Порядок правил",listOf("block,direct,proxy","block,proxy,direct","direct,block,proxy","direct,proxy,block","proxy,block,direct","proxy,direct,block").map{it to it.split(',').joinToString(" → "){group->when(group){"block"->"Блокировать";"direct"->"Напрямую";else->"VPN"}}},currentPreset.order(store).joinToString(",")){set("route:${currentPreset.id}:order",it)}}
   Panel{listOf("block" to "Block","direct" to "Direct","proxy" to "Proxy").forEachIndexed{i,(key,label)->if(i>0)Sep();SettingRow(label,value="${currentPreset.list(key,store).size}",onClick={input=currentPreset.list(key,store).joinToString("\n");picker="rules:$key"})}}
   Panel{SettingRow("Создать профиль",icon=Icons.Outlined.Add,onClick={profileDraft=currentPreset.snapshot(store).put("id","custom-"+java.util.UUID.randomUUID()).put("name","Мой профиль");input=profileDraft!!.toString(2);picker="profile"});if(currentPreset.id.startsWith("custom-")){Sep();SettingRow("Редактировать профиль",onClick={profileDraft=currentPreset.snapshot(store);input=profileDraft!!.toString(2);picker="profile"});Sep();SettingRow("Удалить профиль",onClick={RoutingPresets.delete(store,currentPreset.id);set("rfPreset","svc")})}}
   Panel{value("expertDomainStrategy","Стратегия доменов","IPIfNonMatch");Sep();flag("expertSniffing","Определять домены",true)}
   Txt("Профиль применяется в режиме «Обход РФ».",size=12,secondary=true,maxLines=2)
  }
  "advanced/connection"->{Panel{value("expertMtu","MTU","1500");Sep();flag("expertBlockIPv6","Отключить IPv6");Sep();flag("expertCheckOnConnect","Проверять интернет при подключении",true)};Txt("При отключении IPv6 его трафик блокируется внутри VPN.",size=12,secondary=true,maxLines=3)}
  "advanced/dns"->{
   Panel{SettingRow("DNS остальных режимов",value=store.dns,onClick={open("dns")});Sep();value("expertDnsQuery","Тип адресов","UseIP");Sep();flag("expertDnsCache","Кэш DNS",true);Sep();flag("expertDnsFallback","Запасные DNS",true)}
   GroupCaption("DNS ПРОФИЛЯ ОБХОДА РФ")
   Panel{listOf("remoteDns" to "Через VPN","localDns" to "Напрямую").forEachIndexed{i,(key,label)->if(i>0)Sep();SettingRow(label,value=store.preference("route:${currentPreset.id}:$key",currentPreset.data.getString(key)),onClick={input=store.preference("route:${currentPreset.id}:$key",currentPreset.data.getString(key));picker=key})}}
  }
  "advanced/packets"->{
   Panel{flag("expertFragment","Фрагментация TLS")}
   if(remember(revision){ExpertConfig.flag(store,"expertFragment")})Panel{SettingRow("Размер фрагментов",value=store.preference("fragmentLength","100-200"),onClick={input=store.preference("fragmentLength","100-200");picker="fragmentLength"});Sep();SettingRow("Задержка, мс",value=store.preference("fragmentDelay","0-1"),onClick={input=store.preference("fragmentDelay","0-1");picker="fragmentDelay"})}
   Panel{flag("expertNoise","Шум для Hysteria2")}
   if(remember(revision){ExpertConfig.flag(store,"expertNoise")})Panel{SettingRow("Размер пакетов",value=store.preference("noiseLength","8-32"),onClick={input=store.preference("noiseLength","8-32");picker="noiseLength"});Sep();SettingRow("Задержка, мс",value=store.preference("noiseDelay","0-1"),onClick={input=store.preference("noiseDelay","0-1");picker="noiseDelay"})}
   Txt("TLS-фрагментация — для TCP. Шум — для UDP-транспорта Hysteria2. По умолчанию выключены.",size=12,secondary=true,maxLines=4)
  }
 }
 val choices=when(picker){
  "expertMtu"->listOf("1280","1400","1420","1500")
  "expertDnsQuery"->listOf("UseIP","UseIPv4","UseIPv6")
  "expertDomainStrategy"->listOf("AsIs","IPIfNonMatch","IPOnDemand")
  else->emptyList()
 }
 val choiceKey=picker
 if(choices.isNotEmpty()&&choiceKey!=null)AppDialog(when(picker){"expertMtu"->"MTU";"expertDnsQuery"->"Тип адресов";else->"Стратегия доменов"},{picker=null}){choices.forEach{option->ChoiceRow(option,store.preference(choiceKey,if(picker=="expertMtu")"1500"else if(picker=="expertDnsQuery")"UseIP"else"IPIfNonMatch")==option,{set(choiceKey,option);picker=null})}}
 if(picker=="preset")AppDialog("Профиль обхода РФ",{picker=null}){RoutingPresets.all(store).filter{it.id!="whitelist"}.forEach{preset->ChoiceRow(preset.name,preset.id==currentPreset.id,{set("rfPreset",preset.id);picker=null})}}
 if(picker=="order")AppDialog("Порядок правил",{picker=null}){listOf("block,direct,proxy","block,proxy,direct","direct,block,proxy","direct,proxy,block","proxy,block,direct","proxy,direct,block").map{it to it.split(',').joinToString(" → "){group->when(group){"block"->"Блокировать";"direct"->"Напрямую";else->"VPN"}}}.forEach{(key,label)->ChoiceRow(label,currentPreset.order(store).joinToString(",")==key,{set("route:${currentPreset.id}:order",key);picker=null})}}
 picker?.takeIf{it.startsWith("rules:")||it in listOf("remoteDns","localDns","fragmentLength","fragmentDelay","noiseLength","noiseDelay")}?.let{key->
  AppDialog(if(key.startsWith("rules:"))"Правила"else if(key.endsWith("Dns"))"DNS"else"Диапазон",{picker=null}){
   if(key.startsWith("rules:")){
    if(LocalLook.current.glass)Box(Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.onSurface.copy(alpha=.06f)).padding(12.dp)){BasicTextField(input,{input=it},Modifier.fillMaxSize().verticalScroll(rememberScrollState()),textStyle=androidx.compose.ui.text.TextStyle(fontFamily=GlassFont,fontSize=15.sp,color=MaterialTheme.colorScheme.onSurface),cursorBrush=SolidColor(MaterialTheme.colorScheme.primary))}
    else OutlinedTextField(input,{input=it},Modifier.fillMaxWidth().height(180.dp),label={Text("По одному правилу на строку")})
   }else AppField(input,{input=it},if(key.endsWith("Dns"))"IP или HTTPS"else"Число или диапазон",if(key.endsWith("Dns"))"1.1.1.1"else"100-200")
   val valid=runCatching{when{key.startsWith("rules:")->input.lines().map{it.trim()}.filter{it.isNotBlank()&&!it.startsWith('#')}.forEach{RoutingPresets.entry(it)};key.endsWith("Dns")->DnsAddress.normalize(input);else->ExpertConfig.range(input,if(key.endsWith("Length"))1 else 0,if(key=="fragmentLength")4096 else if(key=="noiseLength")1200 else 1000)}}.isSuccess
   Action("Сохранить",Modifier.fillMaxWidth(),valid){val setting=if(key.startsWith("rules:"))"route:${currentPreset.id}:${key.substringAfter(':')}"else if(key.endsWith("Dns"))"route:${currentPreset.id}:$key"else key;set(setting,input.trim());picker=null}
  }
 }
 profileDraft?.takeIf{picker=="profile"}?.let{draft->RoutingProfileEditor(store,draft,{picker=null},{data->RoutingPresets.save(store,data);set("rfPreset",data.getString("id"));picker=null})}
}
