package dev.mobilevpn.preview

import android.content.Context
import android.os.Build
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Modifier
import okhttp3.Request

object DeviceIdentity{
 fun originalId(context:Context):String=context.getSharedPreferences("device-identity",0).getString("migratedAndroidId",null)?:android.provider.Settings.Secure.getString(context.contentResolver,android.provider.Settings.Secure.ANDROID_ID)?.takeIf{it.isNotBlank()}?:installId(context)
 fun installId(context:Context):String{
  val prefs=context.getSharedPreferences("device-identity",0)
  return synchronized(this){prefs.getString("id",null)?:java.util.UUID.randomUUID().toString().also{prefs.edit().putString("id",it).apply()}}
 }
 fun prefix(source:String?)=if(source==null)""else "spoofer:"+java.security.MessageDigest.getInstance("SHA-256").digest(source.toByteArray()).take(12).joinToString(""){"%02x".format(it)}+":"
 fun read(context:Context,source:String?,key:String,default:String):String{val prefs=context.getSharedPreferences("ui-preview",0);val global=prefs.getString(key,default)?:default;return if(source==null)global else prefs.getString(prefix(source)+key,global)?:global}
 fun userAgent(context:Context,source:String?)=read(context,source,"subscriptionUserAgent","Happ/1.0").also{require(it.length in 1..256&&it.all{ch->ch.code in 32..126}){"Неверный User-Agent"}}
 fun apply(context:Context,builder:Request.Builder,source:String?=null):Request.Builder{
  fun read(key:String,default:String)=read(context,source,key,default)
  if(read("identityMode","Это устройство")=="Не отправлять")return builder
  val custom=read("identityMode","Это устройство")=="Свой профиль"
  val headers=mapOf(
   "x-hwid" to if(custom)read("identityHwid",originalId(context))else originalId(context),
   "x-device-os" to if(custom)read("identityOs","Android")else "Android",
   "x-ver-os" to if(custom)read("identityVersion",Build.VERSION.RELEASE)else Build.VERSION.RELEASE,
   "x-device-model" to if(custom)read("identityModel",Build.MODEL)else "${Build.MANUFACTURER} ${Build.MODEL}",
   "x-client-version" to "SVC/"+context.packageManager.getPackageInfo(context.packageName,0).versionName
  )
  headers.forEach{(key,value)->require(value.length in 1..256&&value.all{it.code in 32..126}){"Используйте латиницу в профиле устройства"};builder.header(key,value)}
  return builder
 }
}

@Composable fun DeviceIdentitySettings(store:UiStore){SpooferSettings(store)}
