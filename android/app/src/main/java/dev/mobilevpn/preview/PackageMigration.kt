package dev.mobilevpn.preview

import android.content.*
import android.content.pm.PackageManager
import android.database.Cursor
import android.net.Uri
import android.os.*
import android.util.Base64
import org.json.*
import java.io.File

object PackageMigration{
 const val OLD="dev.mobilevpn.preview"
 const val NEW="dev.ewnry.svc"
 private val names=listOf("ui-preview","device-identity")
 fun export(context:Context):String{
  val preferences=JSONObject()
  for(name in names){
   val values=JSONObject()
   context.getSharedPreferences(name,0).all.forEach{(key,value)->
    val type=when(value){is String->"string";is Boolean->"boolean";is Int->"int";is Long->"long";is Float->"float";is Set<*>->"set";else->null}
    if(type!=null)values.put(key,JSONObject().put("type",type).put("value",if(value is Set<*>)JSONArray(value.toList())else value))
   };preferences.put(name,values)
  }
  val links=JSONObject()
  context.getSharedPreferences("subscription-links",0).all.keys.forEach{key->SecureLinks.load(context,key)?.let{links.put(key,it)}}
  val document=JSONObject().put("androidId",DeviceIdentity.originalId(context)).put("language",context.getSystemService(android.app.LocaleManager::class.java).applicationLocales.toLanguageTags()).put("format",1).put("preferences",preferences).put("links",links)
  File(context.filesDir,"glass-wallpaper.jpg").takeIf{it.isFile&&it.length()<=16*1024*1024}?.let{document.put("wallpaper",Base64.encodeToString(it.readBytes(),Base64.NO_WRAP))}
  val bundled=JSONObject(context.assets.open("CORE-ASSETS.json").bufferedReader().use{it.readText()})
  val geo=JSONObject();context.filesDir.listFiles().orEmpty().filter{it.name.matches(Regex("[a-z0-9-]+-(geoip|geosite)[.]dat"))&&!bundled.has(it.name)&&it.length()<=16*1024*1024}.forEach{geo.put(it.name,Base64.encodeToString(it.readBytes(),Base64.NO_WRAP))};document.put("geo",geo)
  return document.toString()
 }
 fun import(context:Context,text:String){
  val document=JSONObject(text);require(document.getInt("format")==1)
  val preferences=document.getJSONObject("preferences");val links=document.getJSONObject("links")
  // Validate before applying any preferences. Secure data is re-encrypted for this package.
  for(name in names){val values=preferences.getJSONObject(name);for(key in values.keys()){val item=values.getJSONObject(key);require(item.getString("type") in listOf("string","boolean","int","long","float","set"))}}
  val wallpaper=document.optString("wallpaper").takeIf{it.isNotBlank()}?.let{Base64.decode(it,Base64.NO_WRAP).also{bytes->require(bytes.size<=16*1024*1024)}}
  for(key in links.keys()){SecureLinks.save(context,key,links.getString(key));check(SecureLinks.load(context,key)==links.getString(key))}
  for(name in names){
   val editor=context.getSharedPreferences(name,0).edit();val values=preferences.getJSONObject(name)
   for(key in values.keys()){val item=values.getJSONObject(key);when(item.getString("type")){
    "string"->editor.putString(key,item.getString("value"));"boolean"->editor.putBoolean(key,item.getBoolean("value"));"int"->editor.putInt(key,item.getInt("value"));"long"->editor.putLong(key,item.getLong("value"));"float"->editor.putFloat(key,item.getDouble("value").toFloat());"set"->{val array=item.getJSONArray("value");editor.putStringSet(key,(0 until array.length()).map{array.getString(it)}.toSet())}
   }};check(editor.commit())
  }
  document.optString("androidId").takeIf{it.matches(Regex("[A-Za-z0-9-]{8,64}"))}?.let{context.getSharedPreferences("device-identity",0).edit().putString("migratedAndroidId",it).commit()}
  document.optJSONObject("geo")?.let{geo->for(name in geo.keys()){require(name.matches(Regex("[a-z0-9-]+-(geoip|geosite)[.]dat")));val data=Base64.decode(geo.getString(name),Base64.NO_WRAP);require(data.size<=16*1024*1024);File(context.filesDir,name).writeBytes(data)}}
  wallpaper?.let{File(context.filesDir,"glass-wallpaper.jpg").writeBytes(it)}
  context.getSharedPreferences("package-migration",0).edit().putBoolean("complete",true).putInt("links",links.length()).commit()
  context.getSystemService(android.app.LocaleManager::class.java).applicationLocales=android.os.LocaleList.forLanguageTags(document.optString("language"))
 }
 fun legacyInstalled(context:Context)=context.packageName==NEW&&runCatching{context.packageManager.getPackageInfo(OLD,0)}.isSuccess
 fun transfer(context:Context){
  check(context.packageName==NEW)
  check(context.packageManager.checkSignatures(OLD,NEW)==PackageManager.SIGNATURE_MATCH){"Подпись старой SVC отличается"}
  val bytes=context.contentResolver.openInputStream(Uri.parse("content://$OLD.migration/export"))!!.use{it.readNBytes(48*1024*1024+1)}
  require(bytes.size<=48*1024*1024){"Слишком большой архив переноса"}
  import(context,String(bytes,Charsets.UTF_8))
 }
}

class MigrationProvider:ContentProvider(){
 override fun onCreate()=true
 override fun openFile(uri:Uri,mode:String):ParcelFileDescriptor{
  val c=context!!;check(c.packageName==PackageMigration.OLD&&uri.path=="/export"&&mode=="r")
  val callers=c.packageManager.getPackagesForUid(Binder.getCallingUid()).orEmpty()
  check(PackageMigration.NEW in callers&&c.packageManager.checkSignatures(PackageMigration.OLD,PackageMigration.NEW)==PackageManager.SIGNATURE_MATCH){"Migration caller not authorized"}
  val pipe=ParcelFileDescriptor.createPipe()
  Thread({ParcelFileDescriptor.AutoCloseOutputStream(pipe[1]).use{output->runCatching{output.write(PackageMigration.export(c).toByteArray(Charsets.UTF_8))}}},"svc-migration").start()
  return pipe[0]
 }
 override fun getType(uri:Uri)="application/json"
 override fun query(uri:Uri,projection:Array<out String>?,selection:String?,selectionArgs:Array<out String>?,sortOrder:String?):Cursor?=null
 override fun insert(uri:Uri,values:ContentValues?):Uri?=null
 override fun update(uri:Uri,values:ContentValues?,selection:String?,selectionArgs:Array<out String>?)=0
 override fun delete(uri:Uri,selection:String?,selectionArgs:Array<out String>?)=0
}
