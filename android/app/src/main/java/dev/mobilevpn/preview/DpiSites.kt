package dev.mobilevpn.preview

import android.content.Context
import android.os.SystemClock
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import okhttp3.*
import org.json.JSONArray
import java.net.Proxy
import java.util.concurrent.TimeUnit

data class DpiSite(val id:String,val name:String,val url:String,val control:Boolean=false,val default:Boolean=true)
data class DpiSiteResult(val id:String,val name:String,val control:Boolean,val millis:Long?,val failure:String?=null)

object DpiSites {
 val all=listOf(
  DpiSite("youtube","YouTube","https://www.youtube.com/"),
  DpiSite("discord","Discord","https://discord.com/"),
  DpiSite("telegram","Telegram Web","https://web.telegram.org/k/"),
  DpiSite("instagram","Instagram","https://www.instagram.com/"),
  DpiSite("x","X","https://x.com/",default=false),
  DpiSite("reddit","Reddit","https://www.reddit.com/",default=false),
  DpiSite("vk","VK","https://vk.com/",control=true),
  DpiSite("yandex","Яндекс","https://ya.ru/",control=true),
  DpiSite("wikipedia","Wikipedia","https://www.wikipedia.org/"),
  DpiSite("google","Google","https://www.gstatic.com/generate_204",control=true),
  DpiSite("github","GitHub","https://github.com/",control=true,default=false)
 )
 fun selected(store:UiStore):List<DpiSite>{
  val saved=store.preference("dpiCheckSites","")
  val ids=if(saved.isBlank())all.filter{it.default}.map{it.id}.toSet()else runCatching{JSONArray(saved).let{a->List(a.length()){a.getString(it)}.toSet()}}.getOrDefault(emptySet())
  return all.filter{it.id in ids}.ifEmpty{all.filter{it.default}}
 }
 fun save(store:UiStore,ids:Set<String>){
  require(all.any{it.id in ids});store.text("dpiCheckSites",JSONArray(all.filter{it.id in ids}.map{it.id}).toString())
  DpiChecks.stop();DpiChecks.results.value=emptyMap();DpiChecks.done.value=0;DpiChecks.total.value=0
 }
 suspend fun check(context:Context,proxy:Proxy?=null,sites:List<DpiSite> = selected(UiStore(context,false))):DpiResult=coroutineScope{
  val client=OkHttpClient.Builder().proxy(proxy?:Proxy.NO_PROXY).connectTimeout(4,TimeUnit.SECONDS).readTimeout(4,TimeUnit.SECONDS).callTimeout(6,TimeUnit.SECONDS).followRedirects(true).followSslRedirects(false).build()
  val slots=Semaphore(3)
  try{
   val checks=sites.map{site->async(Dispatchers.IO){slots.withPermit{
    val start=SystemClock.elapsedRealtime();val call=client.newCall(Request.Builder().url(site.url).header("User-Agent","SVC/0.7 (Android; https://github.com/ewnry/svc)").header("Cache-Control","no-cache").header("Connection","close").build())
    val cleanup=launch(start=CoroutineStart.UNDISPATCHED){try{awaitCancellation()}finally{call.cancel()}}
    try{
     runInterruptible{call.execute().use{response->
      check(response.request.url.isHttps){"Небезопасный переход"}
      val expected=if(site.id=="google")response.code==204 else response.code in 200..299
      check(expected){"HTTP ${response.code}"}
      if(site.id!="google")check((response.body?.byteStream()?.readNBytes(1024)?.size?:0)>0){"Пустой ответ"}
     }}
     DpiSiteResult(site.id,site.name,site.control,SystemClock.elapsedRealtime()-start)
    }catch(e:CancellationException){throw e}catch(e:Exception){
     val failure=when(e){is java.net.SocketTimeoutException->"Таймаут";is java.net.UnknownHostException->"Ошибка DNS";is javax.net.ssl.SSLException->"Ошибка TLS";else->e.message?.takeIf{it.startsWith("HTTP ")}?:"Нет ответа"}
     DpiSiteResult(site.id,site.name,site.control,null,failure)
    }finally{cleanup.cancel()}
   }}}.awaitAll()
   val timings=checks.mapNotNull{it.millis}.sorted()
   DpiResult(timings.size,checks.size,timings.getOrNull(timings.size/2),sites=checks)
  }finally{client.dispatcher.cancelAll();client.connectionPool.evictAll();client.dispatcher.executorService.shutdown()}
 }
}
