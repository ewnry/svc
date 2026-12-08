package dev.mobilevpn.preview

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier

@Composable fun ProbeSettings(store:UiStore){
 var revision by remember{mutableIntStateOf(0)}
 fun choose(key:String,value:String){store.text(key,value);revision++}
 val method=remember(revision){store.preference("probeMethod","REAL")}
 val mode=remember(revision,store.expert){if(store.expert)store.preference("probeMode","default")else"default"}
 val url=remember(revision){store.preference("probeUrl","https://www.gstatic.com/generate_204")}
 val concurrency=remember(revision){store.preference("probeConcurrency","4")}
 val display=remember(revision){store.preference("probeDisplay","latency")}
 var picker by remember{mutableStateOf<String?>(null)}
 var customUrl by remember{mutableStateOf(url)}
 val methods=listOf("REAL" to "Интернет","GET" to "Прокси · GET","HEAD" to "Прокси · HEAD","TCP" to "TCP","ICMP" to "ICMP")
 val sessions=listOf("default" to "Обычный","double" to "Двойной","keepalive" to "Keepalive")
 Panel{
  SettingChoice("Способ",methods,method){choose("probeMethod",it)}
  if(method in listOf("GET","HEAD")){Sep();SettingChoice("Адрес",listOf("https://www.gstatic.com/generate_204" to "Google","https://cp.cloudflare.com/generate_204" to "Cloudflare","https://www.google.com/generate_204" to "Google · запасной","custom" to "Свой адрес"),url){if(it=="custom"){customUrl=url;picker="custom"}else choose("probeUrl",it)}}
  Sep();SettingChoice("Одновременно",listOf(1,2,4,8,16).map{it.toString() to it.toString()},concurrency){choose("probeConcurrency",it)}
  Sep();SettingChoice("Результат",listOf("latency" to "Время, мс","alive" to "Доступен / нет ответа"),display){choose("probeDisplay",it)}
 }
 if(method=="REAL")Txt("Проверяет сайты и внешний IP через сервер.",size=12,secondary=true,maxLines=2)
 if(store.expert&&method in listOf("GET","HEAD"))Panel{SettingChoice("Режим запроса",sessions,mode){choose("probeMode",it)}}
 when(picker){
  "method"->AppDialog("Способ проверки",{picker=null}){methods.forEach{(key,title)->ChoiceRow(title,method==key,{choose("probeMethod",key);picker=null},if(key=="REAL")"Рекомендуется"else null)}}
  "count"->AppDialog("Одновременно",{picker=null}){listOf(1,2,4,8,16).forEach{n->ChoiceRow(n.toString(),concurrency==n.toString(),{choose("probeConcurrency",n.toString());picker=null})}}
  "display"->AppDialog("Результат",{picker=null}){listOf("latency" to "Время, мс","alive" to "Доступен / нет ответа").forEach{(key,title)->ChoiceRow(title,display==key,{choose("probeDisplay",key);picker=null})}}
  "session"->AppDialog("Режим запроса",{picker=null}){sessions.forEach{(key,title)->ChoiceRow(title,mode==key,{choose("probeMode",key);picker=null})}}
  "url"->AppDialog("Адрес проверки",{picker=null}){
   listOf("Google" to "https://www.gstatic.com/generate_204","Cloudflare" to "https://cp.cloudflare.com/generate_204","Google · запасной" to "https://www.google.com/generate_204").forEach{(title,target)->ChoiceRow(title,url==target,{choose("probeUrl",target);picker=null})}
   SettingRow("Свой адрес",onClick={customUrl=url;picker="custom"})
  }
  "custom"->AppDialog("Свой адрес",{picker=null}){AppField(customUrl,{customUrl=it},"HTTPS-адрес","https://…");Action("Сохранить",Modifier.fillMaxWidth(),runCatching{java.net.URI(customUrl).let{it.scheme=="https"&&!it.host.isNullOrBlank()}}.getOrDefault(false)){choose("probeUrl",customUrl.trim());picker=null}}
 }
}
