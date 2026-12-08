package dev.mobilevpn.preview

import android.app.Instrumentation
import android.os.Bundle
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest

class UpdateValidationRunner:Instrumentation(){
 override fun onCreate(arguments:Bundle?){super.onCreate(arguments);start()}
 override fun onStart(){
  val result=Bundle();val context=targetContext
  val saved=AppUpdates.info.value
  val folder=File(context.cacheDir,"updates").apply{mkdirs()};val file=File(folder,"validation.apk")
  try{
   File(context.applicationInfo.sourceDir).copyTo(file,true)
   val digest=MessageDigest.getInstance("SHA-256");file.inputStream().use{input->val buffer=ByteArray(65536);while(true){val n=input.read(buffer);if(n<0)break;digest.update(buffer,0,n)}}
   val installed=AppUpdates.installed(context)
   val info=UpdateInfo(installed.longVersionCode,installed.versionName!!,"https://github.com/ewnry/svc/releases/download/v0.3.2-preview/SVC-0.3.2-release.apk",digest.digest().joinToString(""){"%02x".format(it)},file.length(),listOf("Проверка обновлений"))
   check(UpdateInfo.parse(info.serialized())==info)
   check(runCatching{UpdateInfo.parse(JSONObject(info.serialized()).put("apkUrl","http://example.com/app.apk").toString())}.isFailure)
   check(runCatching{UpdateInfo.parse(JSONObject(info.serialized()).put("sha256","invalid").toString())}.isFailure)
   check(AppUpdates.inspect(context,file,info).longVersionCode==installed.longVersionCode)
   check(runCatching{AppUpdates.verify(context,file,info)}.isFailure)
   check(runCatching{AppUpdates.inspect(context,file,info.copy(sha256="0".repeat(64)))}.isFailure)
   check(runCatching{AppUpdates.inspect(context,file,info.copy(size=file.length()+1))}.isFailure)
   check(runCatching{AppUpdates.inspect(context,file,info.copy(code=installed.longVersionCode+1))}.isFailure)
   AppUpdates.info.value=info.copy(code=installed.longVersionCode+1);check(AppUpdates.newer(context))
   AppUpdates.info.value=info;check(!AppUpdates.newer(context))
   val uri=androidx.core.content.FileProvider.getUriForFile(context,context.packageName+".updates",file)
   check(context.contentResolver.openInputStream(uri)!!.use{it.read()==80})
   result.putString("stream","PASS update manifest/URL validation, actual APK hash/package/signature, tamper rejection, version comparison, no downgrade, installer content URI")
  }catch(e:Throwable){result.putString("stream","FAIL updates: "+e.javaClass.simpleName+": "+e.message?.take(100))}
  finally{AppUpdates.info.value=saved;file.delete()}
  context.getSharedPreferences("vpn-diagnostics",0).edit().putString("update-test",result.getString("stream")).commit()
  finish(-1,result)
 }
}
