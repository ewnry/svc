package dev.mobilevpn.preview

import org.json.*

data class RoutingPreset(val data:JSONObject){
 val id get()=data.getString("id")
 val name get()=data.getString("name")
 val geo get()=data.getString("geo")
 fun list(group:String,store:UiStore):List<String>{val defaults=data.getJSONArray(group).let{a->List(a.length()){a.getString(it)}}.joinToString("\n");return store.preference("route:$id:$group",defaults).lines().map{it.trim()}.filter{it.isNotEmpty()&&!it.startsWith('#')}}
 fun order(store:UiStore)=store.preference("route:$id:order",data.getJSONArray("order").let{a->List(a.length()){a.getString(it)}}.joinToString(",")).split(',')
 fun snapshot(store:UiStore):JSONObject=JSONObject(data.toString()).also{copy->listOf("block","direct","proxy").forEach{copy.put(it,JSONArray(list(it,store)))};copy.put("order",JSONArray(order(store)));listOf("remoteDns","localDns").forEach{copy.put(it,store.preference("route:$id:$it",data.getString(it)))}}
 fun remap(value:String):String=when{
  value.startsWith("geosite:")->"ext:$geo-geosite.dat:"+value.substringAfter(':')
  value.startsWith("geoip:")->{val category=value.substringAfter(':');if(geo=="svc-rf"&&category!="ru-blocked")value else "ext:$geo-geoip.dat:$category"}
  else->value
 }
}
object RoutingPresets{
 fun all(store:UiStore):List<RoutingPreset>{val a=JSONArray(store.appContext.assets.open("routing-profiles.json").bufferedReader().use{it.readText()});val custom=runCatching{JSONArray(store.preference("customRoutingProfiles","[]"))}.getOrDefault(JSONArray());return List(a.length()){RoutingPreset(a.getJSONObject(it))}+List(custom.length()){RoutingPreset(custom.getJSONObject(it))}}
 fun save(store:UiStore,profile:JSONObject){
  require(profile.getString("name").isNotBlank()){"Укажите название"}
  require(profile.getString("geo") in all(store).map{it.geo}||listOf("geoip","geosite").all{java.io.File(store.appContext.filesDir,"${profile.getString("geo") }-$it.dat").exists()}){"Выберите установленный набор геоданных"}
  val order=profile.getJSONArray("order");require(order.length()==3&&(0..2).map{order.getString(it)}.toSet()==setOf("block","direct","proxy")){"Неверный порядок правил"}
  listOf("block","direct","proxy").forEach{key->val rules=profile.getJSONArray(key);for(i in 0 until rules.length())entry(rules.getString(i))}
  listOf("remoteDns","localDns").forEach{DnsAddress.normalize(profile.getString(it))}
  val profiles=JSONArray(store.preference("customRoutingProfiles","[]"));val result=JSONArray()
  for(i in 0 until profiles.length())if(profiles.getJSONObject(i).getString("id")!=profile.getString("id"))result.put(profiles.getJSONObject(i))
  result.put(profile);store.text("customRoutingProfiles",result.toString())
  val id=profile.getString("id");listOf("block","direct","proxy").forEach{key->val a=profile.getJSONArray(key);store.text("route:$id:$key",List(a.length()){a.getString(it)}.joinToString("\n"))};store.text("route:$id:order",(0..2).map{order.getString(it)}.joinToString(","));listOf("remoteDns","localDns").forEach{store.text("route:$id:$it",profile.getString(it))}
 }
 fun delete(store:UiStore,id:String){val profiles=JSONArray(store.preference("customRoutingProfiles","[]"));val result=JSONArray();for(i in 0 until profiles.length())if(profiles.getJSONObject(i).getString("id")!=id)result.put(profiles.getJSONObject(i));store.text("customRoutingProfiles",result.toString());if(selected(store).id==id)store.text("rfPreset","svc")}
 fun selected(store:UiStore)=all(store).firstOrNull{it.id==store.preference("rfPreset","svc")}?:all(store).first()
 fun entry(value:String):Pair<String,String>{
  val v=value.trim();require(v.isNotEmpty()&&v.length<=512&&!v.any{it.isWhitespace()}){"Неверное правило маршрутизации"}
  return when{
   v.startsWith("geoip:")->"ip" to v
   v.startsWith("geosite:")->"domain" to v
   v.startsWith("ext:")->(if(v.substringAfter(':').substringBefore(':').contains("geoip"))"ip"else"domain") to v
   v.startsWith("domain:")||v.startsWith("full:")||v.startsWith("regexp:")->"domain" to v
   v.contains(':')||v.matches(Regex("[0-9./]+"))->"ip" to v
   else->"domain" to "domain:"+v.removePrefix("www.")
  }
 }
}
