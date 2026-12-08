package dev.mobilevpn.preview

import org.json.*

object ExpertConfig{
 fun mtu(store:UiStore)=if(store.expert)store.preference("expertMtu","1500").toIntOrNull()?.coerceIn(1280,1500)?:1500 else 1500
 fun flag(store:UiStore,key:String,default:Boolean=false)=store.preference(key,default.toString()).toBooleanStrictOrNull()?:default
 fun range(value:String,min:Int,max:Int):String{
  require(value.matches(Regex("[0-9]{1,5}(-[0-9]{1,5})?"))){"Неверный диапазон"}
  val parts=value.split('-').map{it.toInt()};require(parts.all{it in min..max}&&parts.first()<=parts.last()){"Неверный диапазон"};return value
 }
 fun transport(config:JSONObject,store:UiStore){
  if(!store.expert)return
  val fragment=flag(store,"expertFragment");val noise=flag(store,"expertNoise")
  val out=config.getJSONArray("outbounds")
  for(i in 0 until out.length()){
   val o=out.getJSONObject(i);if(o.optString("protocol") in listOf("freedom","blackhole","dns","wireguard"))continue
   val stream=o.optJSONObject("streamSettings")?:continue
   val network=stream.optString("method").ifBlank{stream.optString("network","tcp")}
   val mask=stream.optJSONObject("finalmask")?:JSONObject()
   fun install(kind:String,type:String,settings:JSONObject){
    val original=mask.optJSONArray(kind)?:JSONArray();val list=JSONArray()
    for(n in 0 until original.length())if(original.optJSONObject(n)?.optString("type")!=type)list.put(original.get(n))
    list.put(JSONObject().put("type",type).put("settings",settings));mask.put(kind,list);stream.put("finalmask",mask)
   }
   if(fragment&&network in listOf("tcp","raw","ws","websocket","grpc","httpupgrade","xhttp","splithttp")&&stream.optString("security") in listOf("tls","reality")){
    val settings=JSONObject().put("packets","tlshello").put("length",range(store.preference("fragmentLength","100-200"),1,4096)).put("delay",range(store.preference("fragmentDelay","0-1"),0,1000)).put("maxSplit","8-16")
    install("tcp","fragment",settings)
   }
   if(noise&&network=="hysteria"){
    val item=JSONObject().put("rand",range(store.preference("noiseLength","8-32"),1,1200)).put("delay",range(store.preference("noiseDelay","0-1"),0,1000))
    install("udp","noise",JSONObject().put("noise",JSONArray().put(item)))
   }
  }
 }
 fun network(config:JSONObject,store:UiStore,blockTag:String){
  val blockIpv6=Ipv6Policy.blocked(store);val blockIpv4=Ipv6Policy.ipv4Blocked(store)
  if(!store.expert&&!blockIpv6&&!blockIpv4)return
  val dns=config.optJSONObject("dns")?:JSONObject().put("servers",JSONArray().put("https://1.1.1.1/dns-query"))
  val query=if(store.expert)store.preference("expertDnsQuery","UseIP")else"UseIP";require(query in listOf("UseIP","UseIPv4","UseIPv6"))
  dns.put("queryStrategy",if(blockIpv6)"UseIPv4"else if(blockIpv4)"UseIPv6"else query)
  if(blockIpv6||blockIpv4){val servers=dns.optJSONArray("servers");if(servers!=null)for(i in 0 until servers.length())servers.optJSONObject(i)?.put("queryStrategy",if(blockIpv6)"UseIPv4"else"UseIPv6")}
  if(store.expert){dns.put("disableCache",!flag(store,"expertDnsCache",true));dns.put("disableFallback",!flag(store,"expertDnsFallback",true))};config.put("dns",dns)
  val routing=config.getJSONObject("routing");val strategy=if(store.expert)store.preference("expertDomainStrategy","IPIfNonMatch")else routing.optString("domainStrategy","IPIfNonMatch");require(strategy in listOf("AsIs","IPIfNonMatch","IPOnDemand"));routing.put("domainStrategy",strategy)
  if(blockIpv6||blockIpv4){
   val original=routing.getJSONArray("rules");val rules=JSONArray().put(JSONObject().put("type","field").put("ip",JSONArray().put(if(blockIpv6)"::/0"else"0.0.0.0/0")).put("inboundTag",JSONArray().put("svc-tun")).put("port","0-52,54-65535").put("outboundTag",blockTag))
   for(i in 0 until original.length())rules.put(original.get(i));routing.put("rules",rules)
  }
  config.getJSONArray("inbounds").optJSONObject(0)?.optJSONObject("sniffing")?.put("enabled",flag(store,"expertSniffing",true))
 }
}
