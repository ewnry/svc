package dev.mobilevpn.preview

import org.json.*

/** Imports server definitions; SVC owns the Android tunnel and routing policy. */
object SingBoxCatalog{
 fun decode(source:JSONObject):JSONArray{
  val all=source.getJSONArray("outbounds");require(all.length() in 1..3000){"Неверное количество профилей"}
  val nodes=(0 until all.length()).map{all.getJSONObject(it)}.associateBy{it.getString("tag")}
  val allowed=setOf("vless","trojan","hysteria2","shadowsocks","selector","urltest","direct","block","dns")
  require(nodes.values.all{it.optString("type") in allowed}){"Этот sing-box каталог содержит неподдерживаемый протокол"}
  val converted=nodes.values.filter{it.optString("type") in setOf("vless","trojan","hysteria2","shadowsocks")}.associate{it.getString("tag") to outbound(it)}
  require(converted.isNotEmpty()){"В каталоге нет поддерживаемых серверов"}
  fun leaves(tag:String,seen:Set<String> = emptySet()):List<String>{
   if(tag in seen)return emptyList()
   if(tag in converted)return listOf(tag)
   val children=nodes[tag]?.optJSONArray("outbounds")?:return emptyList()
   return (0 until children.length()).flatMap{leaves(children.getString(it),seen+tag)}.distinct()
  }
  return JSONArray().apply{nodes.values.forEach{node->
   val tag=node.getString("tag");val ids=leaves(tag)
   if(ids.isNotEmpty()){
    val group=node.optString("type") in setOf("selector","urltest")
    val config=JSONObject().put("remarks",tag).put("outbounds",JSONArray(ids.map{JSONObject(converted.getValue(it).toString())})).put("dns",JSONObject().put("servers",JSONArray().put("1.1.1.1")))
    if(group&&ids.size>1){
     val balance="svc-import-auto"
     config.put("routing",JSONObject().put("balancers",JSONArray().put(JSONObject().put("tag",balance).put("selector",JSONArray(ids)).put("strategy",JSONObject().put("type","leastPing")))).put("rules",JSONArray().put(JSONObject().put("type","field").put("network","tcp,udp").put("balancerTag",balance))))
     config.put("observatory",JSONObject().put("subjectSelector",JSONArray(ids)).put("probeURL",node.optString("url","https://www.gstatic.com/generate_204")).put("probeInterval",node.optString("interval","3m")).put("enableConcurrency",true))
    }
    put(config)
   }
  }}
 }
 private fun outbound(node:JSONObject):JSONObject{
  val type=node.getString("type");val address=node.getString("server");val port=node.getInt("server_port");require(port in 1..65535)
  val result=JSONObject().put("tag",node.getString("tag"));val stream=JSONObject()
  when(type){
   "vless"->{
    java.util.UUID.fromString(node.getString("uuid"))
    result.put("protocol","vless").put("settings",JSONObject().put("vnext",JSONArray().put(JSONObject().put("address",address).put("port",port).put("users",JSONArray().put(JSONObject().put("id",node.getString("uuid")).put("encryption","none").put("flow",node.optString("flow")))))))
   }
   "trojan"->result.put("protocol","trojan").put("settings",JSONObject().put("servers",JSONArray().put(JSONObject().put("address",address).put("port",port).put("password",node.getString("password")))))
   "shadowsocks"->result.put("protocol","shadowsocks").put("settings",JSONObject().put("servers",JSONArray().put(JSONObject().put("address",address).put("port",port).put("method",node.getString("method")).put("password",node.getString("password")))))
   "hysteria2"->{
    result.put("protocol","hysteria").put("settings",JSONObject().put("version",2).put("address",address).put("port",port))
    stream.put("network","hysteria").put("hysteriaSettings",JSONObject().put("version",2).put("auth",node.getString("password")))
    node.optJSONObject("obfs")?.let{obfs->require(obfs.getString("type")=="salamander"){"Неизвестный тип маскировки Hysteria2"};stream.put("finalmask",JSONObject().put("udp",JSONArray().put(JSONObject().put("type","salamander").put("settings",JSONObject().put("password",obfs.getString("password"))))))}
   }
  }
  if(type!="hysteria2"){
   val transport=node.optJSONObject("transport");val network=transport?.optString("type")?.ifBlank{"tcp"}?:"tcp"
   require(network in setOf("tcp","ws","grpc","httpupgrade","xhttp")){"Неизвестный транспорт"};stream.put("network",network)
   if(transport!=null)when(network){
    "grpc"->stream.put("grpcSettings",JSONObject().put("serviceName",transport.optString("service_name")))
    "ws"->stream.put("wsSettings",JSONObject().put("path",transport.optString("path","/")).apply{transport.optJSONObject("headers")?.let{put("headers",it)}})
    "httpupgrade"->stream.put("httpupgradeSettings",JSONObject().put("path",transport.optString("path","/")).put("host",transport.optString("host")))
    "xhttp"->stream.put("xhttpSettings",JSONObject().put("path",transport.optString("path","/")).put("host",transport.optString("host")).put("mode",transport.optString("mode","auto")))
   }
  }
  val tls=node.optJSONObject("tls")
  if(tls?.optBoolean("enabled")==true){
   val reality=tls.optJSONObject("reality")
   if(reality?.optBoolean("enabled")==true){stream.put("security","reality").put("realitySettings",JSONObject().put("serverName",tls.optString("server_name",address)).put("fingerprint",tls.optJSONObject("utls")?.optString("fingerprint","chrome")?:"chrome").put("publicKey",reality.getString("public_key")).put("shortId",reality.optString("short_id")))}
   else stream.put("security","tls").put("tlsSettings",JSONObject().put("serverName",tls.optString("server_name",address)).put("allowInsecure",tls.optBoolean("insecure")).apply{tls.optJSONArray("alpn")?.let{put("alpn",it)};tls.optJSONObject("utls")?.takeIf{it.optBoolean("enabled")}?.let{put("fingerprint",it.optString("fingerprint","chrome"))}})
  }else stream.put("security","none")
  return result.put("streamSettings",stream)
 }
}
