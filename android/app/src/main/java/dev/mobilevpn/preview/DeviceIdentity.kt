package dev.mobilevpn.preview

import android.content.Context
import android.os.Build
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Modifier
import okhttp3.Request

object DeviceIdentity{
 fun originalId(context:Context):String=android.provider.Settings.Secure.getString(context.contentResolver,android.provider.Settings.Secure.ANDROID_ID)?.takeIf{it.isNotBlank()}?:installId(context)
 fun installId(context:Context):String{
  val prefs=context.getSharedPreferences("device-identity",0)
  return synchronized(this){prefs.getString("id",null)?:java.util.UUID.randomUUID().toString().also{prefs.edit().putString("id",it).apply()}}
 }
 fun apply(context:Context,builder:Request.Builder):Request.Builder{
  val prefs=context.getSharedPreferences("ui-preview",0)
  fun read(key:String,default:String)=prefs.getString(key,default)?:default
  if(read("identityMode","Это устройство")=="Не отправлять")return builder
  val custom=read("identityMode","Это устройство")=="Свой профиль"
  val headers=mapOf(
   "x-hwid" to if(custom)read("identityHwid",installId(context))else originalId(context),
   "x-device-os" to if(custom)read("identityOs","Android")else "Android",
   "x-ver-os" to if(custom)read("identityVersion",Build.VERSION.RELEASE)else Build.VERSION.RELEASE,
   "x-device-model" to if(custom)read("identityModel",Build.MODEL)else "${Build.MANUFACTURER} ${Build.MODEL}",
   "x-client-version" to "SVC/0.3.2"
  )
  headers.forEach{(key,value)->require(value.length in 1..256&&value.all{it.code in 32..126}){"Используйте латиницу в профиле устройства"};builder.header(key,value)}
  return builder
 }
}

@Composable fun DeviceIdentitySettings(store:UiStore){
 var revision by remember{mutableIntStateOf(0)}
 var editing by remember{mutableStateOf<String?>(null)}
 var input by remember{mutableStateOf("")}
 val mode=remember(revision){store.preference("identityMode","Это устройство")}
 val defaults=mapOf("identityHwid" to DeviceIdentity.originalId(store.appContext),"identityOs" to "Android","identityVersion" to Build.VERSION.RELEASE,"identityModel" to "${Build.MANUFACTURER} ${Build.MODEL}")
 val labels=mapOf("identityHwid" to "HWID","identityOs" to "Система","identityVersion" to "Версия системы","identityModel" to "Модель")
 Panel{SettingChoice("Данные устройства",listOf("Не отправлять","Это устройство","Свой профиль").map{it to it},mode){store.text("identityMode",it);revision++}}
 Txt("Отправляются провайдеру при обновлении подписки. Поддержка зависит от провайдера.",size=13,secondary=true,maxLines=3)
 if(mode!="Не отправлять"){
  Panel{labels.entries.forEachIndexed{i,(key,label)->if(i>0)Sep();SettingRow(label,value=if(mode=="Это устройство")defaults.getValue(key)else store.preference(key,defaults.getValue(key)),onClick=if(mode=="Свой профиль")({input=store.preference(key,defaults.getValue(key));editing=key})else null)}}
  Txt("Исходный HWID — Android ID для SVC. У другого клиента он может отличаться.",size=13,secondary=true,maxLines=3)
 }
 if(editing=="mode")AppDialog("Данные устройства",{editing=null}){listOf("Не отправлять","Это устройство","Свой профиль").forEach{option->ChoiceRow(option,mode==option,{store.text("identityMode",option);revision++;editing=null})}}
 editing?.takeIf{it!="mode"}?.let{key->AppDialog(labels[key]?:"Профиль",{editing=null}){
  AppField(input,{input=it},labels[key]?:"Значение")
  Action("Сохранить",Modifier.fillMaxWidth(),input.length in 1..256&&input.all{it.code in 32..126}){store.text(key,input.trim());revision++;editing=null}
 }}
}
