package dev.ewnry.svc

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.*
import okhttp3.HttpUrl.Companion.toHttpUrl
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap

data class SubscriptionUpdate(val servers:List<Server>,val metadata:Subscription)

object ProfileRepository{
 private val configs=ConcurrentHashMap<String,String>()
 fun forget(ids:Set<String>){ids.forEach{configs.remove(it)}}
 fun config(id:String)=configs[id]
 private fun id(source:String,index:String)=MessageDigest.getInstance("SHA-256").digest("$source:$index".toByteArray()).take(12).joinToString(""){"%02x".format(it)}
 fun parse(source:String,body:String):List<Server>{
  val text=body.trim().removePrefix("\uFEFF")
  val array=SubscriptionDecoder.decode(text)
  require(array.length() in 1..3000){"Неверное количество профилей"}
  val result=ArrayList<Server>();val staged=HashMap<String,String>()
  for(i in 0 until array.length()){
   val config=array.getJSONObject(i);val out=config.optJSONArray("outbounds")?:throw IllegalArgumentException("В профиле ${i+1} нет outbounds")
   require(out.length()>0){"Пустой профиль"}
   val stable=JSONObject(config.toString()).apply{remove("remarks");remove("remark")};val key=id(source,stable.toString());val name=config.optString("remarks").ifBlank{config.optString("remark").ifBlank{"Сервер ${i+1}"}}.take(180)
   val flag=name.codePoints().toArray().let{a->(0 until (a.size-1).coerceAtLeast(0)).firstOrNull{a[it] in 0x1F1E6..0x1F1FF&&a[it+1] in 0x1F1E6..0x1F1FF}?.let{String(a,it,2)}}?:""
   val protocols=(0 until out.length()).map{out.getJSONObject(it)}.filter{it.optString("protocol") !in listOf("freedom","blackhole","dns")}.map{o->when(val protocol=o.optString("protocol")){"vless"->if(o.optJSONObject("streamSettings")?.optString("security")=="reality")"VLESS · REALITY"else"VLESS";"hysteria"->"Hysteria2";"trojan"->"Trojan";"shadowsocks"->"Shadowsocks";else->protocol}}.distinct().joinToString(" · ").ifBlank{"Xray"}
   staged[key]=config.toString();result.add(Server(key,name,flag,source,protocols,null))
  }
  configs.putAll(staged);return result.distinctBy{it.id}
 }
 fun overrides(context:Context,servers:List<Server>)=servers.map{server->
  val saved=SecureLinks.load(context,"server-edit:${server.id}")?.let(::JSONObject)?:return@map server
  var result=server
  saved.optString("json").takeIf{it.isNotBlank()}?.let{
   val checked=parse("local-validation",it).single();forget(setOf(checked.id));configs[server.id]=it
   result=result.copy(protocol=checked.protocol)
  }
  result.copy(name=saved.optString("name").ifBlank{server.name})
 }
 fun edit(context:Context,server:Server,name:String,json:String?=null):Server{
  require(name.isNotBlank()&&name.length<=180){"Введите название сервера"}
  val saved=SecureLinks.load(context,"server-edit:${server.id}")?.let(::JSONObject)?:JSONObject()
  var metadata=server
  if(json!=null){
   require(json.toByteArray().size<=1024*1024){"Профиль больше 1 МБ"}
   val objectValue=JSONObject(json)
   val outbounds=objectValue.getJSONArray("outbounds");require(outbounds.length()>0&&(0 until outbounds.length()).all{outbounds.getJSONObject(it).optString("protocol").isNotBlank()}){"Неверные outbounds"}
   val checked=parse("local-validation",objectValue.toString()).single()
   metadata=server.copy(protocol=checked.protocol,flag=checked.flag.ifBlank{server.flag})
   forget(setOf(checked.id));saved.put("json",objectValue.toString())
  }
  saved.put("name",name.trim());SecureLinks.save(context,"server-edit:${server.id}",saved.toString());if(json!=null)ProbeCache.remove(setOf(server.id))
  saved.optString("json").takeIf{it.isNotBlank()}?.let{configs[server.id]=it}
  return metadata.copy(name=name.trim())
 }
 fun restore(context:Context,sources:List<String>):List<Server> = sources.flatMap{source->runCatching{SecureLinks.load(context,"profiles:$source")?.let{overrides(context,parse(source,it))}?:emptyList()}.getOrDefault(emptyList())}
 suspend fun refresh(context:Context,source:String):SubscriptionUpdate = withContext(Dispatchers.IO){
  NetworkAccess.requireAccess()
  val link=SecureLinks.load(context,source)?:throw IllegalArgumentException("Добавьте ссылку подписки")
  var current=link.toHttpUrl();require(current.isHttps){"Требуется HTTPS"}
  var attempts=0
  var response:okhttp3.Response
  while(true){
   val request=DeviceIdentity.apply(context,okhttp3.Request.Builder().url(current).header("User-Agent",DeviceIdentity.userAgent(context,source)).header("Accept","application/json"),source).build()
   response=SubscriptionHttp.client.newCall(request).execute()
   if(response.code !in listOf(301,302,303,307,308))break
   val location=response.header("Location");response.close()
   require(++attempts<=5&&!location.isNullOrBlank()){"Слишком много перенаправлений подписки"}
   current=current.resolve(location)?:throw IllegalArgumentException("Неверное перенаправление подписки")
   require(current.isHttps){"Небезопасное перенаправление подписки"}
  }
  try{
   require(response.isSuccessful){"Подписка ответила HTTP ${response.code}"}
   val bytes=response.body?.byteStream()?.use{it.readNBytes(16*1024*1024+1)}?:error("Пустой ответ подписки")
   require(bytes.size<=16*1024*1024){"Подписка больше 16 МБ"}
   val text=String(bytes,Charsets.UTF_8);val servers=overrides(context,parse(source,text))
   SecureLinks.save(context,"profiles:$source",text)
   val fields=response.header("subscription-userinfo").orEmpty().split(';').mapNotNull{entry->val pair=entry.trim().split('=',limit=2);if(pair.size==2)pair[1].toLongOrNull()?.let{pair[0] to it}else null}.toMap()
   val used=runCatching{Math.addExact(fields["upload"]?:0L,fields["download"]?:0L)}.getOrDefault(0L)
   SubscriptionUpdate(servers,Subscription(source,fields["expire"]?.takeIf{it>0&&it<Long.MAX_VALUE/1000}?.times(1000),used.takeIf{fields.isNotEmpty()},fields["total"]?.takeIf{it>0}))
  }finally{response.close()}
 }
}
