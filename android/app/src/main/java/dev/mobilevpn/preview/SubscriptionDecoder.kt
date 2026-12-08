package dev.mobilevpn.preview

import org.json.*
import java.net.URI
import java.net.URLDecoder
import android.util.Base64

object SubscriptionDecoder{
 fun decode(raw:String):JSONArray{
  val text=raw.trim().removePrefix("\uFEFF")
  require(!text.startsWith("<")){"Провайдер вернул веб-страницу вместо подписки. Проверьте ссылку и User-Agent."}
  if(text.startsWith("[Interface]",true))return JSONArray().put(wireguard(text))
  if(text.startsWith("["))return JSONArray(text)
  if(text.startsWith("{")){val obj=JSONObject(text);if(obj.optJSONArray("outbounds")?.optJSONObject(0)?.has("type")==true)return SingBoxCatalog.decode(obj);return JSONArray().put(obj)}
  if(!text.contains("://")){
   val decoded=runCatching{String(Base64.decode(text,Base64.DEFAULT),Charsets.UTF_8)}.getOrElse{throw IllegalArgumentException("Ответ провайдера не похож на поддерживаемую подписку. Попробуйте другой User-Agent.")}
   require(decoded!=text&&decoded.contains("://")){"Ответ провайдера не похож на поддерживаемую подписку. Попробуйте другой User-Agent."};return decode(decoded)
  }
  val lines=text.lines().map{it.trim()}.filter{it.isNotBlank()&&!it.startsWith("#")};require(lines.size in 1..3000)
  return JSONArray().apply{lines.forEach{put(link(it))}}
 }
 private fun unescape(s:String)=URLDecoder.decode(s.replace("+","%2B"),"UTF-8")
 private fun link(text:String):JSONObject{
  val u=URI(text);if(u.scheme in listOf("hysteria2","hy2"))return hysteriaLink(u);require(u.scheme in listOf("vless","trojan")){"Подписка содержит неподдерживаемый тип сервера: ${u.scheme?.take(24)}. Попробуйте другой User-Agent."}
  val host=u.host?:error("Нет адреса сервера");val port=if(u.port>0)u.port else 443;require(port in 1..65535)
  val q=u.rawQuery.orEmpty().split('&').filter{it.contains('=')}.associate{it.substringBefore('=') to unescape(it.substringAfter('='))}
  val security=q["security"]?:if(u.scheme=="trojan")"tls"else"none"
  require(security in listOf("none","tls","reality")){"Неизвестный тип защиты"}
  val type=q["type"]?:"tcp";require(type in listOf("tcp","raw","ws","grpc","xhttp","httpupgrade")){"Неизвестный транспорт"}
  val stream=JSONObject().put("network",type).put("security",security)
  val sni=q["sni"]?:q["peer"]?:host
  if(security=="tls")stream.put("tlsSettings",JSONObject().put("serverName",sni).put("fingerprint",q["fp"]?:"chrome").apply{q["alpn"]?.let{put("alpn",JSONArray(it.split(',')))}})
  if(security=="reality")stream.put("realitySettings",JSONObject().put("serverName",sni).put("fingerprint",q["fp"]?:"chrome").put("publicKey",q["pbk"]?:error("Нет ключа Reality")).put("shortId",q["sid"].orEmpty()).put("spiderX",q["spx"]?:"/"))
  when(type){
   "grpc"->stream.put("grpcSettings",JSONObject().put("serviceName",q["serviceName"].orEmpty()).put("multiMode",q["mode"]=="multi"))
   "xhttp"->stream.put("xhttpSettings",JSONObject().put("path",q["path"]?:"/").put("host",q["host"].orEmpty()).put("mode",q["mode"]?:"auto").apply{q["extra"]?.let{put("extra",JSONObject(it))}})
   "ws"->stream.put("wsSettings",JSONObject().put("path",q["path"]?:"/").apply{q["host"]?.let{put("headers",JSONObject().put("Host",it))}})
   "httpupgrade"->stream.put("httpupgradeSettings",JSONObject().put("path",q["path"]?:"/").put("host",q["host"].orEmpty()))
  }
  val auth=unescape(u.rawUserInfo?:error("Нет данных авторизации"))
  val settings=if(u.scheme=="vless"){
   java.util.UUID.fromString(auth)
   JSONObject().put("vnext",JSONArray().put(JSONObject().put("address",host).put("port",port).put("users",JSONArray().put(JSONObject().put("id",auth).put("encryption",q["encryption"]?:"none").put("flow",q["flow"].orEmpty())))))
  }else JSONObject().put("servers",JSONArray().put(JSONObject().put("address",host).put("port",port).put("password",auth)))
  return JSONObject().put("remarks",u.rawFragment?.let{unescape(it)}?:host).put("outbounds",JSONArray().put(JSONObject().put("tag","proxy").put("protocol",u.scheme).put("settings",settings).put("streamSettings",stream)))
 }
 private fun hysteriaLink(u:URI):JSONObject{
  val host=u.host?:error("Нет адреса сервера");val port=if(u.port>0)u.port else 443
  val q=u.rawQuery.orEmpty().split('&').filter{it.contains('=')}.associate{it.substringBefore('=') to unescape(it.substringAfter('='))}
  val node=JSONObject().put("type","hysteria2").put("tag",u.rawFragment?.let(::unescape)?:host).put("server",host).put("server_port",port).put("password",unescape(u.rawUserInfo?:error("Нет данных авторизации")))
  node.put("tls",JSONObject().put("enabled",true).put("server_name",q["sni"]?:host).put("insecure",q["insecure"] in listOf("1","true")||q["allowInsecure"] in listOf("1","true")))
  q["obfs"]?.let{node.put("obfs",JSONObject().put("type",it).put("password",q["obfs-password"]?:error("Нет пароля маскировки")))}
  return SingBoxCatalog.decode(JSONObject().put("outbounds",JSONArray().put(node))).getJSONObject(0)
 }
 private fun wireguard(text:String):JSONObject{
  var section="";val iface=linkedMapOf<String,String>();val peers=mutableListOf<MutableMap<String,String>>()
  text.lines().forEach{raw->val line=raw.substringBefore('#').trim();if(line.startsWith('[')){section=line.lowercase();if(section=="[peer]")peers.add(linkedMapOf())}else if(line.contains('=')){val key=line.substringBefore('=').trim();val value=line.substringAfter('=').trim();require(key !in listOf("PreUp","PostUp","PreDown","PostDown")){"Скрипты WireGuard не поддерживаются"};if(section=="[interface]")iface[key]=value else if(section=="[peer]")peers.last()[key]=value}}
  fun key(value:String?):String{require(value!=null&&Base64.decode(value,Base64.DEFAULT).size==32){"Неверный ключ WireGuard"};return value}
  require(peers.isNotEmpty());val addresses=iface["Address"]?.split(',')?.map{it.trim()}?:error("Нет адреса WireGuard")
  val settings=JSONObject().put("secretKey",key(iface["PrivateKey"])).put("address",JSONArray(addresses)).put("mtu",iface["MTU"]?.toIntOrNull()?:1420).put("noKernelTun",true)
  settings.put("peers",JSONArray().apply{peers.forEach{p->put(JSONObject().put("endpoint",p["Endpoint"]?:error("Нет адреса пира")).put("publicKey",key(p["PublicKey"])).put("allowedIPs",JSONArray((p["AllowedIPs"]?:"0.0.0.0/0,::/0").split(',').map{it.trim()})).apply{p["PresharedKey"]?.let{put("preSharedKey",key(it))};p["PersistentKeepalive"]?.toIntOrNull()?.let{put("keepAlive",it)}})}})
  return JSONObject().put("remarks","WireGuard").put("outbounds",JSONArray().put(JSONObject().put("tag","proxy").put("protocol","wireguard").put("settings",settings))).apply{iface["DNS"]?.let{put("dns",JSONObject().put("servers",JSONArray(it.split(',').map{it.trim()})))}}
 }
}
