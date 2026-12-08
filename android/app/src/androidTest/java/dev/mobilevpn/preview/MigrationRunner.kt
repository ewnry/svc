package dev.mobilevpn.preview

import android.app.Instrumentation
import android.content.*
import android.net.Uri
import android.os.Bundle
import org.json.JSONObject
import java.security.MessageDigest

class MigrationRunner:Instrumentation(){
 override fun onCreate(arguments:Bundle?){super.onCreate(arguments);start()}
 override fun onStart(){
  val result=Bundle();val context=targetContext
  try{
   check(context.packageName==PackageMigration.NEW)
   val before=context.contentResolver.openInputStream(Uri.parse("content://${PackageMigration.OLD}.migration/export"))!!.use{String(it.readBytes(),Charsets.UTF_8)}
   val original=JSONObject(before)
   PackageMigration.transfer(context)
   val after=JSONObject(PackageMigration.export(context))
   val a=original.getJSONObject("links");val b=after.getJSONObject("links")
   check(a.length()==b.length());for(key in a.keys())check(a.getString(key)==b.getString(key)){"Encrypted data mismatch"}
   val preferences=original.getJSONObject("preferences");val actual=after.getJSONObject("preferences")
   for(name in preferences.keys())for(key in preferences.getJSONObject(name).keys())check(preferences.getJSONObject(name).getJSONObject(key).toString()==actual.getJSONObject(name).getJSONObject(key).toString()){"Preference mismatch"}
   check(original.getString("androidId")==DeviceIdentity.originalId(context))
   val store=UiStore(context,false);val servers=ProfileRepository.restore(context,store.subscriptions.map{it.name})
   check(servers.isNotEmpty());check(servers.any{it.id==store.selected})
   result.putString("stream","PASS migration: encrypted links/profiles, preferences/folders/styles, device identity and selected server restored; "+servers.size+" profiles")
  }catch(e:Throwable){result.putString("stream","FAIL migration: ${e.javaClass.simpleName}: ${e.message?.take(100)}")}
  context.getSharedPreferences("vpn-diagnostics",0).edit().putString("migration-test",result.getString("stream")).commit()
  finish(-1,result)
 }
}
