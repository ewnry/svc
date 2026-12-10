package dev.mobilevpn.preview

import org.json.*

data class DnsProfile(val id:String,val name:String,val detail:String,val ip:String,val secondary:String,val host:String,val dotHost:String?=host){
 fun address(transport:String)=when(transport){"dot"->{require(dotHost!=null);"tls://$dotHost"};"plain"->ip;else->"https://$host/dns-query"}
}
object DnsProfiles{
 val all=listOf(
  DnsProfile("cloudflare","Cloudflare","Без фильтрации","1.1.1.1","1.0.0.1","cloudflare-dns.com","one.one.one.one"),
  DnsProfile("cloudflare-security","Cloudflare Security","Вредоносные сайты","1.1.1.2","1.0.0.2","security.cloudflare-dns.com"),
  DnsProfile("cloudflare-family","Cloudflare Family","Вредоносные сайты и контент 18+","1.1.1.3","1.0.0.3","family.cloudflare-dns.com"),
  DnsProfile("google","Google","Без фильтрации","8.8.8.8","8.8.4.4","dns.google"),
  DnsProfile("quad9","Quad9","Вредоносные сайты","9.9.9.9","149.112.112.112","dns.quad9.net"),
  DnsProfile("opendns","OpenDNS","Фильтрация OpenDNS","208.67.222.222","208.67.220.220","doh.opendns.com",null)
 )
 fun label(store:UiStore)=selected(store)?.name?:store.dns
 fun selected(store:UiStore)=all.find{it.id==store.dns}?:when(store.dns){"Cloudflare · DoH"->all[0];"Google · DoH"->all[3];else->null}
 fun address(store:UiStore):String?=if(store.dns=="Свой DNS")DnsAddress.normalize(store.dnsAddress)else selected(store)?.address(store.preference("dnsTransport","doh"))
 fun hosts()=JSONObject().apply{all.forEach{put(it.host,it.ip);it.dotHost?.let{h->put(h,it.ip)}}}
 // Xray's DNS TCP transport is wrapped in verified TLS using a dedicated outbound.
 // DNS retains its inbound tag so direct DNS and proxied DNS never exchange paths.
 fun prepare(config:JSONObject,store:UiStore,proxy:String,direct:String,tag:(String)->String){
  val dns=config.optJSONObject("dns")?:return
  val hosts=dns.optJSONObject("hosts")?:JSONObject();val known=hosts();known.keys().forEach{if(!hosts.has(it))hosts.put(it,known.get(it))};dns.put("hosts",hosts)
  val servers=dns.optJSONArray("servers")?:return
  val route=config.getJSONObject("routing");var rules=route.getJSONArray("rules")
  for(i in 0 until servers.length()){
   val raw=servers.get(i);val server=if(raw is JSONObject)raw else JSONObject().put("address",raw.toString()).also{servers.put(i,it)}
   val address=server.optString("address")
   if(!address.startsWith("tls://"))continue
   val uri=java.net.URI(DnsAddress.normalize(address));val host=uri.host.removeSurrounding("[","]");val port=if(uri.port>0)uri.port else 853
   val inbound=server.optString("tag").ifBlank{tag("svc-dot-query").also{server.put("tag",it)}}
   val previous=(0 until rules.length()).map{rules.getJSONObject(it)}.firstOrNull{r->r.optJSONArray("inboundTag")?.let{a->(0 until a.length()).any{a.optString(it)==inbound}}==true}
   val via=previous?.optString("outboundTag")?.takeIf{it.isNotBlank()}?:proxy
   val ip=all.firstOrNull{it.dotHost==host||it.host==host}?.ip?:host
   server.put("address","tcp://${if(ip.contains(':'))"[$ip]"else ip}:$port")
   val outbound=tag("svc-dot")
   val o=JSONObject().put("tag",outbound).put("protocol","freedom").put("settings",JSONObject().put("redirect","${if(ip.contains(':'))"[$ip]"else ip}:$port"))
    .put("streamSettings",JSONObject().put("network","tcp").put("security","tls").put("tlsSettings",JSONObject().put("serverName",host).put("allowInsecure",false)))
   if(via!=direct)o.getJSONObject("streamSettings").put("sockopt",JSONObject().put("dialerProxy",via))
   config.getJSONArray("outbounds").put(o)
   val next=JSONArray().put(JSONObject().put("type","field").put("inboundTag",JSONArray().put(inbound)).put("outboundTag",outbound))
   for(j in 0 until rules.length())next.put(rules.get(j));rules=next
  }
  route.put("rules",rules)
 }
}
