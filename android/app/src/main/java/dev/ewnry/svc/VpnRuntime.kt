package dev.ewnry.svc

import android.content.Context
import android.content.Intent
import android.os.SystemClock
import androidx.compose.runtime.*
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import libv2ray.Libv2ray

val LocalVpnRuntime=staticCompositionLocalOf<VpnRuntime>{error("Missing runtime")}
@Stable class VpnRuntime(private val scope:CoroutineScope,private val context:Context,private val store:UiStore){
 var state by mutableStateOf("disconnected");private set
 var stage by mutableStateOf(if(store.product=="SDP")"Включаем DPI"else"Запускаем VPN");private set
 var error by mutableStateOf("");private set
 var seconds by mutableLongStateOf(0);private set
 val elapsed:String get()="%02d:%02d:%02d".format(seconds/3600,seconds/60%60,seconds%60)
 val pings=mutableStateMapOf<String,Int>()
 val checking=mutableStateListOf<String>()
 var refreshing by mutableStateOf<String?>(null);private set
 val updated=mutableStateListOf<String>()
 val reports=mutableStateMapOf<String,String>()
 val failures=mutableStateMapOf<String,String>()
 var batchRunning by mutableStateOf(false);private set
 var batchDone by mutableIntStateOf(0);private set
 var batchTotal by mutableIntStateOf(0);private set
 private var batch:Job?=null
 fun selectServer(id:String){
  if(store.selected==id)return
  store.text("server",id)
  if(!VpnControl.active())return
  VpnControl.switchServer(context,id)
 }
 private val singles=mutableMapOf<String,Job>()
 private var permits=Semaphore(4)
 private var permitCount=4
 private fun gate(count:Int):Semaphore{if(count!=permitCount&&checking.isEmpty()){permitCount=count;permits=Semaphore(count)};return permits}
 private suspend fun probe(id:String,config:String,options:ProbeOptions){
  val result=ProbeEngine.run(context,config,options)
  currentCoroutineContext().ensureActive()
  ProbeCache.put(id,result)
  result.report?.let{reports[id]=it}?:reports.remove(id)
  if(result.millis!=null){pings[id]=result.millis;failures.remove(id)}else{pings.remove(id);failures[id]=result.failure?:"Нет ответа"}
 }
 private fun failed(id:String,e:Throwable){reports.remove(id);pings.remove(id);failures[id]=when(e){is java.net.SocketTimeoutException->"Таймаут";is java.net.UnknownHostException->"Ошибка DNS";is javax.net.ssl.SSLException->"Ошибка TLS";else->e.message?.takeIf{it.startsWith("HTTP ")||it=="ICMP не ответил"}?:"Нет ответа"};ProbeCache.put(id,ProbeResult(null,failures[id]))}
 init{
  fun restoreProbes(values:Map<String,CachedProbe>){
   pings.clear();failures.clear();reports.clear()
   values.forEach{(id,value)->value.millis?.let{pings[id]=it};value.failure?.let{failures[id]=it};value.report?.let{reports[id]=it}}
  }
  ProbeCache.expire();restoreProbes(ProbeCache.values.value)
  scope.launch{ProbeCache.values.collect{restoreProbes(it)}}
  scope.launch{while(isActive){delay(1000);ProbeCache.expire()}}

  scope.launch{VpnStatus.connectionAttempt.collect{attempt->if(store.product=="SVC")stage=if(attempt>0)"Проверка соединения · $attempt/3"else"Запускаем VPN"}}
  scope.launch{VpnStatus.state.collect{state=if(it=="error")"disconnected"else it}}
  scope.launch{VpnStatus.error.collect{if(it.isNotBlank())error=it}}
  scope.launch{while(isActive){seconds=if(VpnStatus.started.value>0)(SystemClock.elapsedRealtime()-VpnStatus.started.value)/1000 else 0;delay(1000)}}
 }
 fun clearError(){error="";VpnStatus.error.value=""}
 fun toggle(selected:String){
  if(state=="stopping")return
  if(store.product=="SDP"&&DpiChecks.current.value!=null){error="Сначала остановите проверку стратегий";return}
  if(VpnControl.active()){VpnControl.stop(context);return}
  try{NetworkAccess.requireAccess()}catch(e:IllegalStateException){error=e.message.orEmpty();return}
  if(store.product!="SDP"&&ProfileRepository.config(selected)==null){error="Обновите подписку и выберите сервер.";return}
  VpnControl.start(context,selected)
 }
 fun ping(id:String){
  if(id in checking){singles.remove(id)?.cancel();return}
  try{NetworkAccess.requireAccess()}catch(e:IllegalStateException){error=e.message.orEmpty();return}
  val config=ProfileRepository.config(id)?:return
  val options=ProbeOptions.from(store);val limiter=gate(options.concurrency)
  checking.add(id)
  singles[id]=scope.launch{
   try{limiter.withPermit{probe(id,config,options)}}catch(e:CancellationException){throw e}catch(e:Throwable){failed(id,e)}finally{checking.remove(id);singles.remove(id)}
  }
 }
 fun addManualServer(config:String,name:String){scope.launch{
  val group="Личные серверы"
  try{
   val servers=withContext(Dispatchers.IO){
    val saved=SecureLinks.load(context,"profiles:$group")?.let(SubscriptionDecoder::decode)?:org.json.JSONArray()
    val profile=SubscriptionDecoder.decode(config).getJSONObject(0)
    if(name.isNotBlank())profile.put("remarks",name.trim())
    saved.put(profile);val text=saved.toString();val result=ProfileRepository.parse(group,text)
    SecureLinks.save(context,"profiles:$group",text);result
   }
   store.addSubscription(group);store.replaceServers(group,servers)
  }catch(e:CancellationException){throw e}catch(_:Exception){error="Не удалось сохранить сервер"}
 }}
 fun importText(name:String,text:String){scope.launch{try{val servers=withContext(Dispatchers.IO){val result=ProfileRepository.parse(name,text);SecureLinks.save(context,"profiles:$name",text);result};store.addSubscription(name);store.replaceServers(name,servers)}catch(_:Throwable){error="Не удалось импортировать профиль. Проверьте формат."}}}
 fun importFile(name:String,uri:android.net.Uri){scope.launch{try{val text=withContext(Dispatchers.IO){val bytes=context.contentResolver.openInputStream(uri)?.use{it.readNBytes(16*1024*1024+1)}?:error("Нет файла");require(bytes.size<=16*1024*1024);String(bytes,Charsets.UTF_8)};importText(name,text)}catch(_:Throwable){error="Не удалось открыть файл профиля."}}}
 fun pingAll(servers:List<Server>,autoChoose:Boolean=false,onWinner:(()->Unit)?=null){
  if(batchRunning){batch?.cancel();return}
  try{NetworkAccess.requireAccess()}catch(e:IllegalStateException){error=e.message.orEmpty();return}
  val targets=servers.mapNotNull{s->ProfileRepository.config(s.id)?.let{s.id to it}}.filter{it.first !in checking}
  if(targets.isEmpty())return
  val options=ProbeOptions.from(store)
  val scopeId=java.security.MessageDigest.getInstance("SHA-256").digest(buildString{
   append(options.method).append('|').append(options.mode).append('|').append(options.url).append('|')
   append(store.collection)
  }.toByteArray()).joinToString(""){"%02x".format(it)}
  val cacheKey="fastest:$scopeId"
  val saved=store.preference(cacheKey,"").split(',').filter{it.isNotBlank()}
  val seen=store.preference("$cacheKey:seen","").split(',').filter{it.isNotBlank()}.toSet()
  val byId=targets.associateBy{it.first}
  val shortlist=saved.mapNotNull(byId::get)
  val initial=if(!autoChoose||seen.isEmpty())targets else (shortlist+targets.filter{it.first !in seen}).distinctBy{it.first}.ifEmpty{targets}
  val limiter=gate(if(autoChoose)options.concurrency.coerceAtMost(8)else options.concurrency)
  batchTotal=initial.size;batchDone=0;batchRunning=true
  batch=scope.launch{
   suspend fun measure(group:List<Pair<String,String>>)=coroutineScope{group.forEach{(id,config)->launch{
    try{limiter.withPermit{checking.add(id);probe(id,config,options)};batchDone++}catch(e:CancellationException){throw e}catch(e:Throwable){failed(id,e);batchDone++}finally{checking.remove(id)}
   }}}
   fun rank(group:List<Pair<String,String>>)=group.mapNotNull{(id,_)->pings[id]?.takeIf{it>=0}?.let{id to it}}.sortedBy{it.second}
   try{
    measure(initial)
    var ranked=rank(initial)
    if(autoChoose){
     val measured=initial.mapTo(hashSetOf()){it.first}
     val remaining=targets.filter{it.first !in measured}
     val formerBestFailed=shortlist.firstOrNull()?.first?.let{id->ranked.none{it.first==id}}==true
     val extras=when{ranked.isEmpty()->remaining;formerBestFailed->remaining.take(12);else->emptyList()}
     if(extras.isNotEmpty()){
      batchTotal+=extras.size;measure(extras);ranked=rank(initial+extras)
      if(ranked.isEmpty()&&extras.size<remaining.size){val rest=remaining.drop(extras.size);batchTotal+=rest.size;measure(rest);ranked=rank(initial+remaining)}
     }
    }
    store.text("$cacheKey:seen",(seen+targets.map{it.first}).joinToString(","))
    store.text(cacheKey,ranked.take(30).joinToString(","){it.first})
    if(autoChoose){
     val winner=ranked.firstOrNull()
     if(winner!=null){store.text("sort","По пингу");selectServer(winner.first);onWinner?.invoke()}
     else error="Нет серверов с успешным замером"
    }
   }finally{batchRunning=false;batch=null}
  }
 }

 fun refresh(source:String){if(refreshing!=null)return;refreshing=source;scope.launch{try{val batch=ProfileRepository.refresh(context,source);store.replaceServers(source,batch.servers);store.updateMetadata(batch.metadata);if(source !in updated)updated.add(source)}catch(_:CancellationException){throw CancellationException()}catch(e:Throwable){error=when(e){
 is IllegalStateException->e.message?.takeIf{!it.contains("://")&&it.length<220}?:"Проверьте доступ SVC к сети в настройках Android."
 is java.net.SocketTimeoutException->"Сервер подписки не ответил вовремя. Попробуйте обновить через работающее VPN-подключение."
 is java.net.UnknownHostException->"Не удалось найти сервер подписки. Проверьте DNS и подключение."
 is javax.net.ssl.SSLException->"Не удалось установить защищённое соединение с сервером подписки."
 is org.json.JSONException->"Сервер прислал ответ, который не является JSON-подпиской или списком ссылок."
 is IllegalArgumentException->e.message?.takeIf{!it.contains("://")&&!it.contains("@")&&it.length<180}?:"Формат подписки пока не поддержан."
 else->"Не удалось загрузить подписку (${e.javaClass.simpleName}). Попробуйте через работающее VPN-подключение."
 }}finally{refreshing=null}}}
}
