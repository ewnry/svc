package dev.ewnry.svc

import android.content.Context
import androidx.compose.runtime.*
import org.json.JSONArray
import org.json.JSONObject

data class Server(val id:String,val name:String,val flag:String,val source:String,val protocol:String,val ping:Int?)
data class Folder(val id:String,val name:String,val servers:List<String>)
data class RouteRule(val id:String,val target:String,val action:String)
data class Subscription(val name:String,val expiresAt:Long?=null,val usedBytes:Long?=null,val limitBytes:Long?=null,val providerMessage:String?=null,val trackedFrom:Long?=null)

// Every record is labelled as a preview in the interface. No credentials or real endpoints.
val previewServers=listOf(
 Server("nl1","Нидерланды · 01","🇳🇱","Личная подписка","VLESS · Reality",42),
 Server("de1","Германия · 01","🇩🇪","Личная подписка","VLESS · Reality",56),
 Server("fi1","Финляндия · 01","🇫🇮","Личная подписка","Hysteria2",34),
 Server("nl2","Нидерланды · 02","🇳🇱","Вторая подписка","VLESS · XHTTP",48),
 Server("fr1","Франция · 01","🇫🇷","Вторая подписка","VLESS · gRPC",73),
 Server("se1","Швеция · 01","🇸🇪","Личная подписка","Hysteria2",null),
 Server("uk1","Великобритания · 01","🇬🇧","Вторая подписка","VLESS · Reality",91),
 Server("us1","США · 01","🇺🇸","Вторая подписка","VLESS · XHTTP",148),
 Server("jp1","Япония · 01","🇯🇵","Личная подписка","Hysteria2",112),
 Server("auto","Автовыбор","◎","Личная подписка","Составной профиль",null)
)

val demoServers=mutableStateListOf<Server>()

@Stable class UiStore(context:Context,restoreProfiles:Boolean=true){
 internal val appContext=context.applicationContext
 private val prefs=context.getSharedPreferences("ui-preview",Context.MODE_PRIVATE)
 private fun read(k:String,d:String)=prefs.getString(k,d)?:d
 fun preference(k:String,d:String)=read(k,d)
 fun floatPreference(k:String,d:Float)=prefs.getFloat(k,d)
 var materialRevision by mutableIntStateOf(0);private set
 var homeRevision by mutableIntStateOf(0);private set
 var expert by mutableStateOf(prefs.getBoolean("expert",false));private set
 internal var nothingDock by mutableStateOf(NothingDockStyle.entries.firstOrNull{it.id==read("nothing:dock","")}?:NothingDockStyle.Current);private set
 internal fun setNothingDock(style:NothingDockStyle){nothingDock=style;prefs.edit().putString("nothing:dock",style.id).apply()}
 var design by mutableStateOf(read("design","material"));private set
 var theme by mutableStateOf(read("theme","system"));private set
 var accent by mutableStateOf(read("accent","system"));private set
 var product by mutableStateOf(read("product","SVC"));private set
 var dpiBackend by mutableStateOf(read("dpiBackend","Обычный"));private set
 var dpiStrategy by mutableStateOf(read("dpiStrategy",""));private set
 val tgws get()=product=="SDP"&&DpiCatalog.selected(this).engine=="tgws"
 var connectionOutput by mutableStateOf(read("connectionOutput","tun"));private set
 val proxyOnly get()=product=="SVC"&&connectionOutput=="proxy"
 val localProxy get()=product=="SVC"&&connectionOutput in listOf("proxy","both")
 val needsVpnPermission get()=!rootedTransport&&!tgws&&!proxyOnly
 val rootedTransport get()=if(tgws||proxyOnly)false else if(product=="SDP")DpiCatalog.selected(this).engine=="zapret2"||dpiBackend=="Root"else backend=="Root"||LanSharing.autoRoot(this)
 var selected by mutableStateOf(read("server","nl1"));private set
 var mode by mutableStateOf(read("mode","Авто"));private set
 var backend by mutableStateOf(read("backend","Обычный"));private set
 var splitApps by mutableStateOf(read("splitApps","all"));private set
 var splitPackages by mutableStateOf(prefs.getStringSet("splitPackages",emptySet())!!.toSet());private set
 var killSwitch by mutableStateOf(prefs.getBoolean("killSwitch",false));private set
 fun setSplitPackage(name:String,selected:Boolean){splitPackages=if(selected)splitPackages+name else splitPackages-name;prefs.edit().putStringSet("splitPackages",splitPackages).apply()}
 var dns by mutableStateOf(read("dns","Автоматически"));private set
 var dnsAddress by mutableStateOf(read("dnsAddress",""));private set
 var liquid by mutableStateOf(read("liquid","Blur"));private set
 var blur by mutableFloatStateOf(prefs.getFloat("blur",GlassMaterials.get(read("liquid","blur")).blur));private set
 var refraction by mutableFloatStateOf(prefs.getFloat("refraction",GlassMaterials.get(read("liquid","blur")).refraction));private set
 var reduceMotion by mutableStateOf(prefs.getBoolean("motion",false));private set
 var localNetwork by mutableStateOf(prefs.getBoolean("lan",true));private set
 var collection by mutableStateOf(read("collection","all"));private set
 var source by mutableStateOf(read("source","Личная подписка").let{if(it=="Все подписки")"Личная подписка"else it});private set
 var subscriptions by mutableStateOf(runCatching{JSONArray(read("subscriptions","[]")).let{a->List(a.length()){Subscription(a.getString(it))}}}.getOrDefault(emptyList()).let{if(!prefs.contains("subscriptions"))listOf(Subscription("Личная подписка"),Subscription("Вторая подписка"))else it});private set
 var sort by mutableStateOf(read("sort","Мой порядок"));private set
 var favorites by mutableStateOf(prefs.getStringSet("favorites",setOf("nl1","fi1"))!!.toSet());private set
 var order by mutableStateOf(runCatching{JSONArray(read("order","[]")).let{a->List(a.length()){a.getString(it)}}}.getOrDefault(emptyList()).let{saved->saved+demoServers.map{it.id}.filter{it !in saved}});private set
 var folders by mutableStateOf(runCatching{JSONArray(read("folders","[]")).let{a->List(a.length()){i->val o=a.getJSONObject(i);Folder(o.getString("id"),o.getString("name"),o.getJSONArray("servers").let{b->List(b.length()){b.getString(it)}})}}}.getOrDefault(emptyList()));private set
 var rules by mutableStateOf(runCatching{JSONArray(read("rules","[]")).let{a->List(a.length()){i->val o=a.getJSONObject(i);RouteRule(o.getString("id"),o.getString("target"),o.getString("action"))}}}.getOrDefault(emptyList()));private set
 init{subscriptions=subscriptions.map{sub->runCatching{
  val data=JSONObject(read("meta:${sub.name}","{}"));val expiry=data.optLong("expire").takeIf{it>0}
  val tracked=data.optLong("trackedFrom").takeIf{it>0}?:expiry?.let{System.currentTimeMillis().also{time->data.put("trackedFrom",time);prefs.edit().putString("meta:${sub.name}",data.toString()).apply()}}
  sub.copy(expiresAt=expiry,usedBytes=data.optLong("used").takeIf{data.has("used")},limitBytes=data.optLong("total").takeIf{it>0},trackedFrom=tracked)
 }.getOrDefault(sub)}}
 suspend fun loadProfiles(){
  val names=subscriptions.map{it.name};val removed=prefs.getStringSet("removedServers",emptySet())!!.toSet()
  val restored=kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO){ProfileRepository.restore(appContext,names).filter{it.id !in removed}}
  demoServers.clear();demoServers.addAll(restored);order=order+restored.map{it.id}.filter{it !in order}
  if(demoServers.none{it.id==selected}&&restored.isNotEmpty())text("server",restored.first().id)
 }
 fun updateMetadata(sub:Subscription){
  val previous=subscriptions.find{it.name==sub.name}
  val renewed=sub.expiresAt!=null&&(previous?.expiresAt==null||sub.expiresAt>previous.expiresAt)
  val tracked=if(renewed)System.currentTimeMillis()else previous?.trackedFrom?:sub.trackedFrom?:sub.expiresAt?.let{System.currentTimeMillis()}
  val updated=sub.copy(trackedFrom=tracked)
  subscriptions=subscriptions.map{if(it.name==sub.name)updated else it}
  val data=JSONObject();sub.expiresAt?.let{data.put("expire",it)};sub.usedBytes?.let{data.put("used",it)};sub.limitBytes?.let{data.put("total",it)};tracked?.let{data.put("trackedFrom",it)}
  prefs.edit().putString("meta:${sub.name}",data.toString()).apply()
 }
 fun editServer(server:Server,name:String,json:String?=null){
  val updated=ProfileRepository.edit(appContext,server,name,json)
  val index=demoServers.indexOfFirst{it.id==server.id};if(index>=0)demoServers[index]=updated
  if(json!=null&&selected==server.id)text("profileRevision",System.nanoTime().toString())
 }
 fun replaceServers(source:String,servers:List<Server>){demoServers.removeAll{it.source==source};demoServers.addAll(servers.filter{it.id !in prefs.getStringSet("removedServers",emptySet())!!});order=order+servers.map{it.id}.filter{it !in order};if(demoServers.none{it.id==selected}&&servers.isNotEmpty())text("server",servers.first().id)}
 fun text(key:String,value:String){if(key=="design"&&value!=design){prefs.edit().putString("appFont","default").apply();AppFonts.revision++};if(key.startsWith("md3:"))materialRevision++;if(key.startsWith("home:"))homeRevision++;prefs.edit().putString(key,value).apply();when(key){"connectionOutput"->connectionOutput=value;"splitApps"->splitApps=value;"product"->product=value;"dpiBackend"->dpiBackend=value;"dpiStrategy"->dpiStrategy=value;"design"->design=value;"theme"->theme=value;"accent"->accent=value;"server"->selected=value;"mode"->mode=value;"backend"->backend=value;"dns"->dns=value;"dnsAddress"->dnsAddress=value;"liquid"->liquid=value;"collection"->{collection=value;sort=read("sort:$value","Мой порядок")};"source"->source=value;"sort"->{sort=value;prefs.edit().putString("sort:$collection",value).apply()}}}
 fun number(key:String,value:Float){prefs.edit().putFloat(key,value).apply();when(key){"blur"->blur=value;"refraction"->refraction=value}}
 fun toggle(key:String,value:Boolean){prefs.edit().putBoolean(key,value).apply();when(key){"killSwitch"->killSwitch=value;"expert"->expert=value;"motion"->reduceMotion=value;"lan"->localNetwork=value}}
 fun favorite(id:String){favorites=if(id in favorites)favorites-id else favorites+id;prefs.edit().putStringSet("favorites",favorites).apply()}
 fun saveFolder(id:String?,name:String,ids:List<String>){val folder=Folder(id?:System.nanoTime().toString(),name.trim(),ids);folders=folders.filterNot{it.id==id}+folder;persistFolders()}
 fun removeFolder(id:String){folders=folders.filterNot{it.id==id};if(collection==id)text("collection","all");persistFolders()}
 private fun persistFolders(){prefs.edit().putString("folders",JSONArray().apply{folders.forEach{put(JSONObject().put("id",it.id).put("name",it.name).put("servers",JSONArray(it.servers)))}}.toString()).apply()}
 fun move(id:String,delta:Int){
  if(collection!in listOf("all","favorites")){val f=folders.find{it.id==collection}?:return;val a=f.servers.toMutableList();val i=a.indexOf(id);if(i<0)return;val to=(i+delta).coerceIn(0,a.lastIndex);if(i==to)return;a.add(to,a.removeAt(i));saveFolder(f.id,f.name,a)}else{
   val a=order.toMutableList();val visible=a.filter{key->(collection!="favorites"||key in favorites)&&(source=="Все подписки"||demoServers.find{it.id==key}?.source==source)};val i=visible.indexOf(id);if(i<0)return;val destination=(i+delta).coerceIn(0,visible.lastIndex);if(i==destination)return;val target=visible[destination];val from=a.indexOf(id);val to=a.indexOf(target);a.add(to,a.removeAt(from));order=a;prefs.edit().putString("order",JSONArray(a).toString()).apply()
  };text("sort","Мой порядок")
 }
 fun addRule(target:String,action:String){rules=rules+RouteRule(System.nanoTime().toString(),target.trim(),action);persistRules()}
 fun addSubscription(name:String){if(subscriptions.none{it.name==name}){subscriptions=subscriptions+Subscription(name);prefs.edit().putString("subscriptions",JSONArray(subscriptions.map{it.name}).toString()).apply()};text("source",name);text("collection","all")}
 fun editSubscription(old:String,newName:String,url:String?){
  val name=newName.trim()
  require(name.isNotBlank()&&name.length<=80){"Введите название до 80 символов"}
  require(name==old||subscriptions.none{it.name==name}){"Это название уже используется"}
  val subscription=subscriptions.firstOrNull{it.name==old}?:error("Подписка не найдена")
  if(url!=null){val parsed=java.net.URI(url.trim());require(parsed.scheme=="https"&&!parsed.host.isNullOrBlank()&&parsed.rawUserInfo==null){"Нужна ссылка https://…"}}
  if(name==old){if(url!=null)SecureLinks.save(appContext,name,url.trim());return}
  val raw=SecureLinks.load(appContext,"profiles:$old")
  val previous=raw?.let{ProfileRepository.parse(old,it)}.orEmpty()
  val renamed=raw?.let{ProfileRepository.parse(name,it)}.orEmpty()
  val remap=previous.zip(renamed).associate{(a,b)->a.id to b.id}
  // Write the new encrypted records before switching the subscription list.
  val link=url?.trim()?:SecureLinks.load(appContext,old)
  if(raw!=null)SecureLinks.save(appContext,"profiles:$name",raw)
  if(link!=null)SecureLinks.save(appContext,name,link)
  remap.forEach{(a,b)->SecureLinks.load(appContext,"server-edit:$a")?.let{SecureLinks.save(appContext,"server-edit:$b",it)}}
  val migrated=ProfileRepository.overrides(appContext,renamed)
  val removed=prefs.getStringSet("removedServers",emptySet()).orEmpty().map{remap[it]?:it}.toSet()
  val metadata=prefs.getString("meta:$old",null)
  val editor=prefs.edit()
  val oldPrefix=DeviceIdentity.prefix(old);val newPrefix=DeviceIdentity.prefix(name)
  prefs.all.forEach{(key,value)->if(key.startsWith(oldPrefix)){val newKey=newPrefix+key.removePrefix(oldPrefix);when(value){is String->editor.putString(newKey,value);is Boolean->editor.putBoolean(newKey,value);is Int->editor.putInt(newKey,value);is Long->editor.putLong(newKey,value);is Float->editor.putFloat(newKey,value)};editor.remove(key)}}
  if(metadata!=null)editor.putString("meta:$name",metadata)
  editor.remove("meta:$old").putStringSet("removedServers",removed).apply()
  subscriptions=subscriptions.map{if(it.name==old)subscription.copy(name=name)else it}
  prefs.edit().putString("subscriptions",JSONArray(subscriptions.map{it.name}).toString()).apply()
  demoServers.removeAll{it.source==old};demoServers.addAll(migrated.filterNot{it.id in removed})
  order=order.map{remap[it]?:it};favorites=favorites.map{remap[it]?:it}.toSet()
  folders=folders.map{it.copy(servers=it.servers.map{key->remap[key]?:key})};persistFolders()
  prefs.edit().putString("order",JSONArray(order).toString()).putStringSet("favorites",favorites).apply()
  remap[selected]?.let{text("server",it)}
  remap[VpnStatus.serverId.value]?.let{VpnStatus.serverId.value=it}
  if(source==old)text("source",name)
  ProbeCache.remap(remap)
  SecureLinks.delete(appContext,old);SecureLinks.delete(appContext,"profiles:$old")
  remap.keys.forEach{SecureLinks.delete(appContext,"server-edit:$it")};ProfileRepository.forget(remap.keys)
 }
 fun deleteServer(id:String){
  val removed=prefs.getStringSet("removedServers",emptySet())!!.toSet()+id
  prefs.edit().putStringSet("removedServers",removed).apply()
  demoServers.removeAll{it.id==id};order=order-id;favorites=favorites-id;folders=folders.map{it.copy(servers=it.servers-id)};persistFolders()
  prefs.edit().putString("order",JSONArray(order).toString()).putStringSet("favorites",favorites).apply()
  ProbeCache.remove(setOf(id));SecureLinks.delete(appContext,"server-edit:$id");ProfileRepository.forget(setOf(id));if(selected==id)text("server",demoServers.firstOrNull()?.id.orEmpty())
 }
 fun deleteSubscription(name:String){
  val ids=demoServers.filter{it.source==name}.map{it.id}.toSet()
  demoServers.removeAll{it.source==name};order=order.filter{it !in ids};favorites=favorites-ids
  folders=folders.map{it.copy(servers=it.servers.filter{key->key !in ids})};persistFolders()
  subscriptions=subscriptions.filterNot{it.name==name}
  prefs.edit().putString("subscriptions",JSONArray(subscriptions.map{it.name}).toString()).putString("order",JSONArray(order).toString()).putStringSet("favorites",favorites).remove("meta:$name").apply()
  SecureLinks.delete(appContext,name);SecureLinks.delete(appContext,"profiles:$name");ids.forEach{SecureLinks.delete(appContext,"server-edit:$it")};ProfileRepository.forget(ids)
  if(source==name)text("source",subscriptions.firstOrNull()?.name.orEmpty());if(selected in ids)text("server",demoServers.firstOrNull()?.id.orEmpty())
 }
 fun deleteRule(id:String){rules=rules.filterNot{it.id==id};persistRules()}
 private fun persistRules(){prefs.edit().putString("rules",JSONArray().apply{rules.forEach{put(JSONObject().put("id",it.id).put("target",it.target).put("action",it.action))}}.toString()).apply()}
 fun visible(query:String):List<Server>{val folder=folders.find{it.id==collection};val ids=folder?.servers?:order;val list=demoServers.filter{(folder==null||it.id in ids)&&(collection!="favorites"||it.id in favorites)&&((folder!=null||collection=="favorites")||it.source==source)&&(query.isBlank()||"${it.name} ${it.protocol} ${it.source}".contains(query,true))};return when(sort){"По пингу"->list.sortedWith(compareBy<Server>{it.ping?:Int.MAX_VALUE}.thenBy{it.name});"По названию"->list.sortedBy{it.name};"По подписке"->list.sortedWith(compareBy<Server>{it.source}.thenBy{it.name});else->list.sortedBy{ids.indexOf(it.id)}}}
}
