package dev.mobilevpn.preview

import android.os.Build
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Modifier

@Composable fun SpooferSettings(store:UiStore){
 var revision by remember{mutableIntStateOf(0)}
 var selection by remember{mutableStateOf(store.source.takeIf{name->store.subscriptions.any{it.name==name}}?:"*")}
 val source=selection.takeIf{it!="*"};val context=store.appContext
 fun read(key:String,default:String)=DeviceIdentity.read(context,source,key,default)
 fun set(key:String,value:String){store.text(DeviceIdentity.prefix(source)+key,value);revision++}
 var edit by remember{mutableStateOf<String?>(null)};var input by remember{mutableStateOf("")}
 @Suppress("UNUSED_VARIABLE") val observed=revision
 val mode=read("identityMode","Это устройство")
 val agent=read("subscriptionUserAgent","Happ/1.0")
 Panel{SettingChoice("Подписка",listOf("*" to "Для всех подписок")+store.subscriptions.map{it.name to it.name},selection){selection=it;revision++}}
 Panel{
  SettingChoice("User-Agent",listOf("default" to "По умолчанию","custom" to "Свой"),if(agent=="Happ/1.0")"default"else"custom"){if(it=="custom"){input=agent;edit="subscriptionUserAgent"}else set("subscriptionUserAgent","Happ/1.0")}
  if(agent!="Happ/1.0"){Sep();SettingRow("Свой User-Agent",value=agent,onClick={input=agent;edit="subscriptionUserAgent"})}
 }
 Panel{
  SettingChoice("Данные устройства",listOf("Не отправлять","Это устройство","Свой профиль").map{it to it},mode){set("identityMode",it)}
  if(mode=="Свой профиль"){
   Sep();SettingChoice("Готовый профиль",listOf("samsung" to "Samsung Galaxy","oppo" to "OPPO","windows" to "Windows PC","custom" to "Свой"),read("identityPreset","custom")){preset->
    set("identityPreset",preset)
    when(preset){
     "samsung"->{set("identityOs","Android");set("identityModel","Samsung Galaxy S25");set("identityVersion","16")}
     "oppo"->{set("identityOs","Android");set("identityModel","OPPO Find X8");set("identityVersion","16")}
     "windows"->{set("identityOs","Windows");set("identityModel","Windows PC");set("identityVersion","11")}
    }
   }
  }
 }
 if(mode!="Не отправлять")Panel{
  val defaults=mapOf("identityHwid" to DeviceIdentity.originalId(context),"identityOs" to "Android","identityVersion" to Build.VERSION.RELEASE,"identityModel" to "${Build.MANUFACTURER} ${Build.MODEL}")
  listOf("identityHwid" to "HWID","identityModel" to "Модель","identityOs" to "Система","identityVersion" to "Версия системы").forEachIndexed{i,(key,label)->
   if(i>0)Sep();SettingRow(label,value=if(mode=="Это устройство")defaults.getValue(key)else read(key,defaults.getValue(key)),onClick=if(mode=="Свой профиль")({input=read(key,defaults.getValue(key));edit=key})else null)
  }
 }
 Txt("Изменения применяются при обновлении подписки. Настройки VPN-соединения не меняются.",size=13,secondary=true,maxLines=3)
 if(source!=null){
  val runtime=LocalVpnRuntime.current
  Action(if(runtime.refreshing==source)"Обновляем подписку…"else"Обновить подписку",Modifier.fillMaxWidth(),runtime.refreshing==null){runtime.refresh(source)}
  Panel{SettingRow("Сбросить настройки подписки",subtitle="Будут применяться настройки, выбранные для всех подписок.",onClick={val prefs=context.getSharedPreferences("ui-preview",0);val prefix=DeviceIdentity.prefix(source);val editor=prefs.edit();prefs.all.keys.filter{it.startsWith(prefix)}.forEach{editor.remove(it)};editor.apply();revision++})}
 }
 edit?.let{key->AppDialog(if(key=="subscriptionUserAgent")"User-Agent"else"Данные устройства",{edit=null}){
  AppField(input,{input=it},if(key=="subscriptionUserAgent")"User-Agent"else"Значение")
  Action("Сохранить",Modifier.fillMaxWidth(),input.length in 1..256&&input.all{it.code in 32..126}){set(key,input);edit=null}
 }}
}
