package dev.ewnry.svc

import org.json.JSONArray
import org.json.JSONObject

internal object LanPeerAccess {
 private fun valid(address:String)=address.matches(Regex("[0-9]{1,3}(?:[.][0-9]{1,3}){3}"))&&address.split('.').all{it.toInt() in 0..255}
 fun blocked(store:UiStore):Set<String> =runCatching{val list=JSONArray(store.preference("lanBlockedPeers","[]"));(0 until list.length()).map{list.getString(it)}.filter(::valid).take(128).toSet()}.getOrDefault(emptySet())
 fun set(store:UiStore,address:String,deny:Boolean):Boolean{
  require(valid(address))
  val values=blocked(store).toMutableSet()
  if(deny&&address !in values&&values.size>=128)return false
  if(deny)values.add(address)else values.remove(address)
  store.text("lanBlockedPeers",JSONArray(values.sorted()).toString());return true
 }
 fun configure(source:String,addresses:Set<String>):String{
  require(addresses.size<=128&&addresses.all(::valid))
  if(addresses.isEmpty())return source
  val config=JSONObject(source);val out=config.getJSONArray("outbounds")
  val used=(0 until out.length()).map{out.getJSONObject(it).optString("tag")}.toSet()
  var tag="svc-lan-deny";while(tag in used)tag+="_"
  out.put(JSONObject().put("tag",tag).put("protocol","blackhole"))
  val routing=config.optJSONObject("routing")?:JSONObject()
  val old=routing.optJSONArray("rules")?:JSONArray()
  val rules=JSONArray().put(JSONObject().put("type","field").put("inboundTag",JSONArray(listOf("svc-lan-http","svc-lan-socks"))).put("source",JSONArray(addresses.sorted())).put("outboundTag",tag))
  for(i in 0 until old.length())rules.put(old.get(i))
  routing.put("rules",rules);config.put("routing",routing)
  return config.toString()
 }
}
