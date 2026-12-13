package dev.ewnry.svc

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import okhttp3.Request
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest

data class UpdateInfo(val code:Long,val version:String,val url:String,val sha256:String,val size:Long,val changes:List<String>,val changesEn:List<String> = emptyList()){
 fun localizedChanges()=if(L10n.english&&changesEn.isNotEmpty())changesEn else changes
 fun serialized()=JSONObject().put("versionCode",code).put("versionName",version).put("apkUrl",url).put("sha256",sha256).put("size",size).put("changelog",org.json.JSONArray(changes)).put("changelogEn",org.json.JSONArray(changesEn)).toString()
 companion object{
  fun parse(text:String):UpdateInfo{
   val data=JSONObject(text);val list=data.getJSONArray("changelog")
   val en=data.optJSONArray("changelogEn")
   val result=UpdateInfo(data.getLong("versionCode"),data.getString("versionName"),data.getString("apkUrl"),data.getString("sha256").lowercase(),data.getLong("size"),List(list.length()){list.getString(it).take(500)},if(en!=null)List(en.length()){en.getString(it).take(500)}else emptyList())
   require(result.code>0&&result.version.length in 1..40&&result.sha256.matches(Regex("[0-9a-f]{64}"))&&result.size in 1..160L*1024*1024&&result.changes.size<=40&&result.changesEn.size<=40){"Некорректные данные обновления"}
   val url=result.url.toHttpUrl()
   require(url.isHttps&&url.host=="github.com"&&url.encodedPath.startsWith("/ewnry/svc/releases/download/")){"Неверная ссылка обновления"}
   return result
  }
 }
}
object AppUpdates{
 private const val INFO="https://raw.githubusercontent.com/ewnry/svc/main/info-release.txt"
 private val scope=CoroutineScope(SupervisorJob()+Dispatchers.Main.immediate)
 val info=MutableStateFlow<UpdateInfo?>(null)
 val checking=MutableStateFlow(false)
 val progress=MutableStateFlow<Int?>(null)
 val ready=MutableStateFlow<File?>(null)
 val prompt=MutableStateFlow(false)
 val error=MutableStateFlow("")
 val message=MutableStateFlow("")
 private var download:Job?=null
 @Volatile private var downloadCall:okhttp3.Call?=null
 fun installed(context:Context)=context.packageManager.getPackageInfo(context.packageName,0)
 fun newer(context:Context)=info.value?.code?.let{it>installed(context).longVersionCode}==true
 private fun prefs(context:Context)=context.getSharedPreferences("app-updates",0)
 fun auto(context:Context)=prefs(context).getBoolean("auto",true)
 fun setAuto(context:Context,value:Boolean){prefs(context).edit().putBoolean("auto",value).apply()}
 fun dismiss(context:Context){prompt.value=false;prefs(context).edit().putLong("dismissedUntil",System.currentTimeMillis()+86400000).apply()}
 private fun response(url:String,onCall:(okhttp3.Call)->Unit={}):okhttp3.Response{
  var current=url
  for(hop in 0..5){
   val parsed=current.toHttpUrl()
   require(parsed.isHttps&&parsed.host in setOf("raw.githubusercontent.com","github.com","release-assets.githubusercontent.com","objects.githubusercontent.com")){"Небезопасный адрес обновления"}
   val call=SubscriptionHttp.client.newCall(Request.Builder().url(parsed).header("User-Agent","SVC-Updater").build());onCall(call)
   val response=call.execute()
   if(response.code !in listOf(301,302,303,307,308))return response
   val next=response.header("Location");response.close()
   current=parsed.resolve(next?:error("Нет ссылки обновления"))?.toString()?:error("Неверная ссылка обновления")
  }
  error("Слишком много перенаправлений")
 }
 fun check(context:Context,manual:Boolean=false,refreshNotes:Boolean=false){
  if(checking.value)return
  val prefs=prefs(context)
  val localCode=installed(context).longVersionCode
  if(info.value==null)prefs.getString("infoCache",null)?.let{cached->runCatching{UpdateInfo.parse(cached)}.getOrNull()}?.let{info.value=it}
  if(!manual&&!refreshNotes&&(!auto(context)||(prefs.getLong("checkedInstalledCode",-1)==localCode&&System.currentTimeMillis()-prefs.getLong("lastCheck",0)<6*3600000)))return
  checking.value=true
  scope.launch{
   try{
    val result=withContext(Dispatchers.IO){response(INFO+"?installed=$localCode&minute="+System.currentTimeMillis()/60000).use{response->
     check(response.isSuccessful){"Не удалось проверить обновление"}
     val bytes=response.body?.byteStream()?.use{it.readNBytes(65537)}?:error("Пустой ответ")
     require(bytes.size<=65536){"Слишком большой ответ"};UpdateInfo.parse(String(bytes,Charsets.UTF_8))
    }}
    info.value=result;prefs.edit().putLong("lastCheck",System.currentTimeMillis()).putLong("checkedInstalledCode",localCode).putString("infoCache",result.serialized()).apply()
    if(!refreshNotes&&newer(context)&&(manual||System.currentTimeMillis()>prefs.getLong("dismissedUntil",0)))prompt.value=true
    else if(manual)message.value="Установлена последняя версия"
   }catch(cancelled:CancellationException){throw cancelled}catch(_:Exception){if(manual)error.value="Не удалось проверить обновления. Попробуйте позже."}
   finally{checking.value=false}
  }
 }
 fun inspect(context:Context,file:File,expected:UpdateInfo):android.content.pm.PackageInfo{
  require(file.length()==expected.size){"Файл скачан не полностью"}
  val digest=MessageDigest.getInstance("SHA-256");file.inputStream().use{input->val buffer=ByteArray(65536);while(true){val n=input.read(buffer);if(n<0)break;digest.update(buffer,0,n)}}
  require(digest.digest().joinToString(""){"%02x".format(it)}==expected.sha256){"Контрольная сумма APK не совпала"}
  val pm=context.packageManager
  val archive=pm.getPackageArchiveInfo(file.absolutePath,PackageManager.GET_SIGNING_CERTIFICATES)?:error("Неверный APK")
  val local=pm.getPackageInfo(context.packageName,PackageManager.GET_SIGNING_CERTIFICATES)
  val compatiblePackage=archive.packageName==context.packageName||(context.packageName==PackageMigration.OLD&&archive.packageName==PackageMigration.NEW)
  require(compatiblePackage&&archive.longVersionCode==expected.code&&archive.versionName==expected.version){"Неверная версия приложения"}
  require(archive.applicationInfo?.minSdkVersion?.let{it<=Build.VERSION.SDK_INT}==true){"Нужна более новая версия Android"}
  val old=local.signingInfo?.apkContentsSigners?.map{it.toCharsString()}?.toSet()
  val next=archive.signingInfo?.apkContentsSigners?.map{it.toCharsString()}?.toSet()
  val history=archive.signingInfo?.signingCertificateHistory?.map{it.toCharsString()}.orEmpty()
  val rotated=old?.size==1&&next?.size==1&&archive.signingInfo?.hasMultipleSigners()==false&&history.lastOrNull()==next.single()&&history.indexOf(old.single()).let{it>=0&&it<history.lastIndex}
  require(!old.isNullOrEmpty()&&(old==next||rotated)){"Подпись APK отличается от установленной SVC"}
  return archive
 }
 fun verify(context:Context,file:File,expected:UpdateInfo){
  val archive=inspect(context,file,expected)
  require(archive.longVersionCode>installed(context).longVersionCode){"Эта версия уже установлена или устарела"}
 }
 fun start(context:Context){
  if(download!=null)return
  val expected=info.value?:return
  if(!newer(context))return
  prompt.value=false;error.value="";message.value="";progress.value=0;ready.value=null
  val task=scope.launch(start=CoroutineStart.LAZY){
   val folder=File(context.cacheDir,"updates");val part=File(folder,"update-pending.apk");val apk=File(folder,"svc-update.apk")
   try{
    withContext(Dispatchers.IO){
     folder.mkdirs()
     response(expected.url){call->
      downloadCall=call
      if(!isActive){call.cancel();ensureActive()}
     }.use{response->
      check(response.isSuccessful){"Не удалось скачать APK"}
      val body=response.body?:error("Пустой APK");require(body.contentLength()<=expected.size){"Неверный размер APK"}
      body.byteStream().use{input->part.outputStream().use{output->val buffer=ByteArray(65536);var count=0L;while(true){ensureActive();val n=input.read(buffer);if(n<0)break;count+=n;require(count<=expected.size){"Неверный размер APK"};output.write(buffer,0,n);progress.value=(count*100/expected.size).toInt()}}}
     }
     ensureActive();verify(context,part,expected);ensureActive();check(part.renameTo(apk)){"Не удалось сохранить обновление"}
    }
    ready.value=apk
   }catch(cancelled:CancellationException){throw cancelled}catch(_:Exception){if(isActive)error.value="Не удалось скачать обновление. Попробуйте ещё раз."}
   finally{
    try{withContext(NonCancellable+Dispatchers.IO){runCatching{part.delete()}}}
    finally{downloadCall=null;download=null;progress.value=null}
   }
  }
  download=task
  task.start()
 }
 fun cancel(){download?.cancel();downloadCall?.cancel()}
}
