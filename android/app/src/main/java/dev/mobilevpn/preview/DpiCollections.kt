package dev.mobilevpn.preview
import androidx.compose.runtime.*
import org.json.*
@Stable class DpiCollections(private val store:UiStore){
 private fun ids(key:String)=runCatching{JSONArray(store.preference(key,"[]")).let{a->List(a.length()){a.getString(it)}}}.getOrDefault(emptyList())
 var favorites by mutableStateOf(ids("dpiFavorites").toSet());private set
 var folders by mutableStateOf(runCatching{JSONArray(store.preference("dpiFolders","[]")).let{a->List(a.length()){i->val o=a.getJSONObject(i);val s=o.getJSONArray("items");Folder(o.getString("id"),o.getString("name"),List(s.length()){s.getString(it)})}}}.getOrDefault(emptyList()));private set
 var collection by mutableStateOf(store.preference("dpiCollection","all"));private set
 var origin by mutableStateOf(store.preference("dpiOrigin","Все"));private set
 var sort by mutableStateOf(store.preference("dpiSort","Мой порядок"));private set
 var order by mutableStateOf(ids("dpiOrder").let{saved->saved+DpiCatalog.all(store.appContext).sortedBy{if(it.engine=="tgws")0 else 1}.map{it.id}.filter{it !in saved}});private set
 private var names by mutableStateOf(runCatching{JSONObject(store.preference("dpiNames","{}"))}.getOrDefault(JSONObject()))
 fun name(s:DpiStrategy)=names.optString(s.id).ifBlank{s.name}
 fun rename(id:String,name:String){require(name.isNotBlank()&&name.length<=180);names=JSONObject(names.toString()).put(id,name.trim());store.text("dpiNames",names.toString())}
 fun choose(id:String){collection=id;store.text("dpiCollection",id)}
 fun source(value:String){origin=value;store.text("dpiOrigin",value);choose("all")}
 fun sort(value:String){sort=value;store.text("dpiSort",value)}
 fun favorite(id:String){favorites=if(id in favorites)favorites-id else favorites+id;store.text("dpiFavorites",JSONArray(favorites.toList()).toString())}
 private fun persist(){store.text("dpiFolders",JSONArray().apply{folders.forEach{put(JSONObject().put("id",it.id).put("name",it.name).put("items",JSONArray(it.servers)))}}.toString())}
 fun save(id:String?,name:String,items:List<String>){require(name.isNotBlank()&&name.length<=80);val folder=Folder(id?:java.util.UUID.randomUUID().toString(),name.trim(),items.distinct());folders=if(folders.any{it.id==id})folders.map{if(it.id==id)folder else it}else folders+folder;persist()}
 fun delete(id:String){folders=folders.filterNot{it.id==id};persist();if(collection==id)choose("all")}
 fun toggleFolder(folder:Folder,id:String){save(folder.id,folder.name,if(id in folder.servers)folder.servers-id else folder.servers+id)}
 fun move(id:String,target:String){val folder=folders.firstOrNull{it.id==collection};val values=(folder?.servers?:order).toMutableList();val from=values.indexOf(id);val to=values.indexOf(target);if(from<0||to<0)return;values.add(to,values.removeAt(from));if(folder!=null)save(folder.id,folder.name,values)else{order=values;store.text("dpiOrder",JSONArray(values).toString())}}
 fun visible(query:String,results:Map<String,DpiResult>):List<DpiStrategy>{val folder=folders.firstOrNull{it.id==collection};val ids=folder?.servers?:order
  val available=DpiCatalog.available(store);val origins=available.map{it.origin}.toSet()
  val list=available.filter{s->(folder==null||s.id in ids)&&(collection!="favorites"||s.id in favorites)&&((folder!=null||collection=="favorites")||origin=="Все"||origin !in origins||s.origin==origin)&&(query.isBlank()||name(s).contains(query,true)||s.args.joinToString(" ").contains(query,true))}
  return when(sort){"По названию"->list.sortedBy{this.name(it)};"По результату"->list.sortedWith(compareByDescending<DpiStrategy>{s->results[s.id]?.let{it.passed.toDouble()/it.total.coerceAtLeast(1)}?:-1.0}.thenBy{results[it.id]?.millis?:Long.MAX_VALUE});else->list.sortedBy{ids.indexOf(it.id)}}
 }
}
