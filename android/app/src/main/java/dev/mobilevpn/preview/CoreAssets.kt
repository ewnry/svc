package dev.mobilevpn.preview

import android.content.Context
import java.io.File
import java.security.MessageDigest
import org.json.JSONObject

object CoreAssets{
 @Volatile private var ready=false
 @Synchronized fun ensure(context:Context){
  if(ready)return
  val manifest=JSONObject(context.assets.open("CORE-ASSETS.json").bufferedReader().use{it.readText()})
  for(name in manifest.keys()){
   require(name.matches(Regex("[a-z0-9-]+\\.dat")))
   val info=manifest.getJSONObject(name);val expected=info.getString("sha256")
   val target=File(context.filesDir,name);val stamp=File(context.filesDir,"$name.sha256")
   if(target.length()==info.getLong("size")&&stamp.exists()&&stamp.readText()==expected)continue
   val temp=File(context.filesDir,"$name.tmp");val digest=MessageDigest.getInstance("SHA-256")
   try{
    context.assets.open(name).use{input->temp.outputStream().use{output->val buffer=ByteArray(65536);while(true){val n=input.read(buffer);if(n<0)break;digest.update(buffer,0,n);output.write(buffer,0,n)}}}
    check(temp.length()==info.getLong("size")&&digest.digest().joinToString(""){"%02x".format(it)}==expected){"Повреждены базы маршрутизации. Переустановите SVC."}
    check(temp.renameTo(target)){"Не удалось подготовить базы маршрутизации"};stamp.writeText(expected)
   }finally{temp.delete()}
  }
  ready=true
 }
}
