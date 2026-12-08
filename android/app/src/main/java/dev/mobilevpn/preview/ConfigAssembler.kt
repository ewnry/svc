package dev.mobilevpn.preview

import org.json.*

object ConfigAssembler{
 fun build(source:String,store:UiStore,presetOverride:RoutingPreset?=null):String{
  CoreAssets.ensure(store.appContext)
  val c=JSONObject(source);c.put("log",JSONObject().put("loglevel","none"));c.remove("api");c.remove("metrics")
  c.put("inbounds",JSONArray().put(JSONObject().put("tag","svc-tun").put("protocol","tun").put("settings",JSONObject().put("name","svc-tun").put("mtu",ExpertConfig.mtu(store))).put("sniffing",JSONObject().put("enabled",true).put("routeOnly",true).put("destOverride",JSONArray(listOf("http","tls","quic"))))))
  val out=c.getJSONArray("outbounds");val used=(0 until out.length()).map{out.getJSONObject(it).optString("tag")}.toMutableSet()
  fun tag(base:String):String{var name=base;while(name in used)name+="_";used.add(name);return name}
  val direct=tag("svc-direct");val block=tag("svc-block")
  out.put(JSONObject().put("tag",direct).put("protocol","freedom"));out.put(JSONObject().put("tag",block).put("protocol","blackhole"))
  val routing=c.optJSONObject("routing")?:JSONObject();val original=routing.optJSONArray("rules")?:JSONArray();val rules=JSONArray()
  val balancer=routing.optJSONArray("balancers")?.optJSONObject(0)?.optString("tag").orEmpty()
  val primary=(0 until out.length()).map{out.getJSONObject(it)}.first{it.optString("protocol") !in listOf("freedom","blackhole","dns")}
  if(primary.optString("tag").isBlank())primary.put("tag",tag("svc-proxy"))
  fun destination(rule:JSONObject,group:String):JSONObject=when(group){"block"->rule.put("outboundTag",block);"direct"->rule.put("outboundTag",direct);else->if(balancer.isNotBlank())rule.put("balancerTag",balancer)else rule.put("outboundTag",primary.getString("tag"))}
  fun entries(values:List<String>,group:String){
   val parsed=values.map{RoutingPresets.entry(it)}
   listOf("domain","ip").forEach{field->val matches=parsed.filter{it.first==field}.map{it.second};if(matches.isNotEmpty())rules.put(destination(JSONObject().put("type","field").put(field,JSONArray(matches)),group))}
  }
  val preset=when(store.mode){"Обход РФ"->presetOverride?:if(store.expert)RoutingPresets.selected(store)else RoutingPresets.all(store).first{it.id=="svc"};"Белый список"->RoutingPresets.all(store).first{it.id=="whitelist"};else->null}
  val order=preset?.order(store)?:listOf("block","direct","proxy")
  require(order.toSet()==setOf("block","direct","proxy")&&order.size==3){"Неверный порядок правил"}
  for(group in order){
   if(store.mode!="Полный"){
   val custom=store.rules.filter{when(it.action){"Заблокировать"->"block";"Через VPN"->"proxy";else->"direct"}==group}.map{it.target}
   entries(custom,group)
   preset?.let{entries(it.list(group,store).map(it::remap),group)}
   }
   if(group=="direct"&&store.localNetwork)entries(listOf("10.0.0.0/8","172.16.0.0/12","192.168.0.0/16","127.0.0.0/8","169.254.0.0/16","fc00::/7","fe80::/10","::1/128"),group)
  }
  if(store.mode=="Авто")for(i in 0 until original.length())rules.put(original.get(i))
  else rules.put(destination(JSONObject().put("type","field").put("network","tcp,udp"),"proxy"))
  routing.put("rules",rules)
  if(preset!=null)routing.put("domainStrategy","IPIfNonMatch")
  c.put("routing",routing)
  var replaceDns=false
  if(preset!=null){
   val directQuery=if(Ipv6Policy.ipv4Blocked(store))"UseIPv6"else if(NetworkAccess.directIpv6Available(store.appContext))"UseIP"else"UseIPv4"
   if(directQuery=="UseIPv4"){
    c.getJSONArray("inbounds").getJSONObject(0).getJSONObject("sniffing").put("routeOnly",false)
    out.getJSONObject((0 until out.length()).first{out.getJSONObject(it).optString("tag")==direct}).put("streamSettings",JSONObject().put("sockopt",JSONObject().put("domainStrategy","UseIPv4")))
   }
   c.remove("fakedns")
   val remote=if(store.expert)store.preference("route:${preset.id}:remoteDns",preset.data.getString("remoteDns"))else when(store.dns){"Cloudflare · DoH"->"https://1.1.1.1/dns-query";"Google · DoH"->"https://8.8.8.8/dns-query";"Свой DNS"->DnsAddress.normalize(store.dnsAddress);else->store.preference("route:${preset.id}:remoteDns",preset.data.getString("remoteDns"))}
   val local=store.preference("route:${preset.id}:localDns",preset.data.getString("localDns"))
   DnsAddress.normalize(remote);DnsAddress.normalize(local)
   val domains=preset.list("direct",store).map(preset::remap).map{RoutingPresets.entry(it)}.filter{it.first=="domain"}.map{it.second}
   val localTag=tag("svc-dns-local");val remoteTag=tag("svc-dns-remote")
   val servers=JSONArray()
   if(domains.isNotEmpty())servers.put(JSONObject().put("address",local).put("domains",JSONArray(domains)).put("skipFallback",true).put("queryStrategy",directQuery).put("tag",localTag))
   servers.put(JSONObject().put("address",remote).put("tag",remoteTag))
   c.put("dns",JSONObject().put("servers",servers).put("disableFallbackIfMatch",true).put("queryStrategy","UseIP").put("hosts",JSONObject().put("cloudflare-dns.com","1.1.1.1").put("dns.google","8.8.8.8")))
   val dnsRouting=JSONArray().put(destination(JSONObject().put("type","field").put("inboundTag",JSONArray().put(localTag)),"direct")).put(destination(JSONObject().put("type","field").put("inboundTag",JSONArray().put(remoteTag)),"proxy"))
   for(i in 0 until rules.length())dnsRouting.put(rules.get(i));routing.put("rules",dnsRouting);replaceDns=true
  }else when(store.dns){
   "Cloudflare · DoH"->{c.put("dns",JSONObject().put("servers",JSONArray().put("https://1.1.1.1/dns-query")));replaceDns=true}
   "Google · DoH"->{c.put("dns",JSONObject().put("servers",JSONArray().put("https://8.8.8.8/dns-query")));replaceDns=true}
   "Свой DNS"->{c.put("dns",JSONObject().put("servers",JSONArray().put(DnsAddress.normalize(store.dnsAddress))));replaceDns=true}
  }
  if(replaceDns){
   val dnsTag=tag("svc-dns");out.put(JSONObject().put("tag",dnsTag).put("protocol","dns"))
   val finalRules=JSONArray().put(JSONObject().put("type","field").put("inboundTag",JSONArray().put("svc-tun")).put("port","53").put("outboundTag",dnsTag))
   val current=routing.getJSONArray("rules");for(i in 0 until current.length())finalRules.put(current.get(i));routing.put("rules",finalRules)
  }
  ExpertConfig.transport(c,store);ExpertConfig.network(c,store,block)
  return c.toString()
 }
}
