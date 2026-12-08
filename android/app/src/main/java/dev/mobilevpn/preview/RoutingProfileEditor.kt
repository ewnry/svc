package dev.mobilevpn.preview

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.*
import kotlinx.coroutines.*
import org.json.*

@Composable fun RoutingProfileEditor(store:UiStore,initial:JSONObject,dismiss:()->Unit,save:(JSONObject)->Unit){
 val draft=remember(initial){JSONObject(initial.toString())}
 var revision by remember{mutableIntStateOf(0)}
 var field by remember{mutableStateOf<String?>(null)}
 var text by remember{mutableStateOf("")}
 var error by remember{mutableStateOf<String?>(null)}
 var busy by remember{mutableStateOf(false)}
 val scope=rememberCoroutineScope()
 val titles=mapOf("name" to "Название","direct" to "Напрямую","proxy" to "Через VPN","block" to "Блокировать","localDns" to "DNS напрямую","remoteDns" to "DNS через VPN","geoipUrl" to "Ссылка на geoip.dat","geositeUrl" to "Ссылка на geosite.dat")
 fun edit(key:String){text=if(key in listOf("direct","proxy","block"))draft.getJSONArray(key).let{a->List(a.length()){a.getString(it)}.joinToString("\n")}else draft.optString(key);field=key;error=null}
 RpcSheet(if(field==null)"Свой профиль"else titles[field]?:"Геоданные",{if(!busy){if(field!=null)field=null else dismiss()}}){
  @Suppress("UNUSED_VARIABLE") val observed=revision
  when(val key=field){
   null->{
    SettingRow("Название",value=draft.getString("name"),onClick={edit("name")})
    SettingRow("Геоданные",value=if(draft.optString("geoipUrl").isNotBlank()||draft.optString("geositeUrl").isNotBlank())"Свои файлы"else RoutingPresets.all(store).firstOrNull{it.geo==draft.getString("geo")}?.name?:draft.getString("geo"),onClick={field="geo"})
    listOf("direct","proxy","block").forEach{group->SettingRow(titles.getValue(group),value=draft.getJSONArray(group).length().toString(),onClick={edit(group)})}
    SettingRow("DNS напрямую",value=draft.getString("localDns"),onClick={edit("localDns")})
    SettingRow("DNS через VPN",value=draft.getString("remoteDns"),onClick={edit("remoteDns")})
    error?.let{Txt(it,size=13)}
    Action(if(busy)"Загрузка геоданных…"else"Сохранить",Modifier.fillMaxWidth(),!busy){busy=true;scope.launch{try{withContext(Dispatchers.IO){CustomGeoFiles.prepare(store,draft)};save(draft)}catch(e:CancellationException){throw e}catch(e:Exception){error=e.message?:"Не удалось сохранить профиль"}finally{busy=false}}}
   }
   "geo"->{
    RoutingPresets.all(store).distinctBy{it.geo}.filter{!it.geo.startsWith("custom-")}.forEach{preset->ChoiceRow(preset.name,draft.getString("geo")==preset.geo,{draft.put("geo",preset.geo).remove("geoipUrl");draft.remove("geositeUrl");revision++;field=null})}
    SettingRow("Ссылка на geoip.dat",value=if(draft.optString("geoipUrl").isBlank())"Добавить"else"Указана",onClick={edit("geoipUrl")})
    SettingRow("Ссылка на geosite.dat",value=if(draft.optString("geositeUrl").isBlank())"Добавить"else"Указана",onClick={edit("geositeUrl")})
    Action("Готово",Modifier.fillMaxWidth()){field=null}
   }
   else->{
    if(key in listOf("direct","proxy","block")){
     Txt("Одно правило на строку: домен, IP, geosite: или geoip:",size=13,secondary=true,maxLines=2)
     Box(Modifier.fillMaxWidth().height(220.dp).background(MaterialTheme.colorScheme.onSurface.copy(alpha=.05f)).padding(12.dp)){BasicTextField(text,{text=it;error=null},Modifier.fillMaxSize().verticalScroll(rememberScrollState()),textStyle=TextStyle(fontSize=15.sp,color=MaterialTheme.colorScheme.onSurface),cursorBrush=SolidColor(MaterialTheme.colorScheme.primary))}
    }else AppField(text,{text=it;error=null},titles[key]?:key)
    error?.let{Txt(it,size=13)}
    Action("Готово",Modifier.fillMaxWidth()){runCatching{
     when(key){
      "direct","proxy","block"->{val rules=text.lines().map{it.trim()}.filter{it.isNotBlank()&&!it.startsWith('#')};rules.forEach{RoutingPresets.entry(it)};draft.put(key,JSONArray(rules))}
      "localDns","remoteDns"->draft.put(key,DnsAddress.normalize(text))
      "geoipUrl","geositeUrl"->{require(text.isBlank()||text.trim().startsWith("https://")){"Нужна HTTPS-ссылка"};draft.put(key,text.trim())}
      else->{require(text.isNotBlank()){"Укажите название"};draft.put(key,text.trim())}
     }
    }.onSuccess{revision++;field=if(key.endsWith("Url"))"geo"else null;error=null}.onFailure{error=it.message}}
   }
  }
 }
}
