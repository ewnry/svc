package dev.mobilevpn.preview

import java.io.File
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import okhttp3.Request
import org.json.JSONObject
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

object CustomGeoFiles{
 suspend fun prepare(store:UiStore,profile:JSONObject){
  val links=listOf("geoip","geosite").associateWith{profile.optString(it+"Url").trim()}.filterValues{it.isNotBlank()}
  if(links.isEmpty())return
  val base=profile.getString("id");require(base.matches(Regex("custom-[a-f0-9-]+"))){"Неверный профиль"}
  val client=SubscriptionHttp.client.newBuilder().callTimeout(120,TimeUnit.SECONDS).build()
  val staged=mutableListOf<Pair<File,File>>()
  try{
   // Each revision has new filenames; a failed refresh cannot replace a working pair.
   val version=java.util.UUID.randomUUID().toString()
   val geo="$base-$version"
   for(kind in listOf("geoip","geosite")){
    val target=File(store.appContext.filesDir,"$geo-$kind.dat")
    val temp=File(store.appContext.filesDir,"$geo-$kind.tmp")
    staged.add(temp to target)
    val url=links[kind]
    if(url==null){val original=File(store.appContext.filesDir,"${profile.getString("geo")}-$kind.dat");CoreAssets.ensure(store.appContext);require(original.exists()){"Укажите оба геофайла"};original.copyTo(temp,true);continue}
    require(url.startsWith("https://")){"Нужна HTTPS-ссылка"}
    var address:String=requireNotNull(url)
    var downloaded=false
    for(hop in 0..5){
     currentCoroutineContext().ensureActive()
     client.newCall(Request.Builder().url(address).build()).execute().use{response->
      if(response.code in listOf(301,302,303,307,308)){
       val next=response.request.url.resolve(response.header("Location")?:error("Нет адреса перенаправления"))?:error("Неверная ссылка")
       require(next.isHttps){"Ссылка должна использовать HTTPS"};address=next.toString()
      }else{
       require(response.isSuccessful){"Не удалось загрузить $kind: HTTP ${response.code}"}
       val body=response.body?:error("Пустой геофайл");require(body.contentLength()<=128L*1024*1024){"Геофайл больше 128 МБ"}
       body.byteStream().use{input->temp.outputStream().use{output->val buffer=ByteArray(65536);var size=0L;while(true){currentCoroutineContext().ensureActive();val n=input.read(buffer);if(n<0)break;size+=n;require(size<=128L*1024*1024){"Геофайл больше 128 МБ"};output.write(buffer,0,n)}}}
       require(temp.length()>2){"Пустой геофайл"}
       require(temp.inputStream().use{it.read()}==10){"$kind: ожидается файл Xray .dat"}
       downloaded=true
      }
     }
     if(downloaded)break
    }
    require(downloaded){"Слишком много перенаправлений"}
   }
   staged.forEach{(temp,target)->check(temp.renameTo(target)){"Не удалось сохранить геофайл"}}
   profile.put("geo",geo)
  }finally{staged.forEach{it.first.delete()}}
 }
}

