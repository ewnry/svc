package dev.ewnry.svc

import android.util.Base64
import android.net.Uri
import java.net.URI
import org.json.JSONObject

internal fun isServerKey(text:String)=text.trim().substringBefore("://").lowercase() in setOf("vless","trojan","hy2","hysteria2","vmess","ss","socks","socks5","http") && text.contains("://")

internal fun serverKey(raw:String):String {
 val text=raw.trim();require(text.length in 1..65536 && text.none{it.isWhitespace()})
 val scheme=text.substringBefore("://").lowercase();val body=text.substringAfter("://")
 fun decode(value:String)=String(Base64.decode(value.replace('-','+').replace('_','/'),Base64.DEFAULT),Charsets.UTF_8)
 if(scheme in listOf("vless","trojan","hy2","hysteria2"))return SubscriptionDecoder.decode("$scheme://$body").getJSONObject(0).toString()
 if(scheme=="vmess"){
  val v=JSONObject(decode(body.substringBefore('#')))
  val net=v.optString("net").ifBlank{"tcp"};require(net in listOf("tcp","ws","grpc")&&v.optString("type") in listOf("","none")&&v.optInt("aid")==0)
  val tls=v.optString("tls").ifBlank{"none"};require(tls in listOf("none","tls"))
  val host=v.getString("add");val name=v.optString("ps").ifBlank{host}
  val c=JSONObject(manualServer("VMess",mapOf("name" to name,"host" to host,"port" to v.getString("port"),"password" to v.getString("id"),"security" to tls,"sni" to v.optString("sni").ifBlank{v.optString("host")})))
  val out=c.getJSONArray("outbounds").getJSONObject(0);val stream=out.optJSONObject("streamSettings")?:JSONObject()
  stream.put("network",net)
  if(net=="ws")stream.put("wsSettings",JSONObject().put("path",v.optString("path").ifBlank{"/"}).apply{if(v.optString("host").isNotBlank())put("headers",JSONObject().put("Host",v.getString("host")))})
  if(net=="grpc")stream.put("grpcSettings",JSONObject().put("serviceName",v.optString("path")))
  out.put("streamSettings",stream);return c.toString()
 }
 val address=body.substringBefore('#');val label=Uri.decode(body.substringAfter('#',""))
 val legacy=scheme=="ss"&&!address.contains('@')
 val target=if(legacy)decode(address)else address
 val uri=URI("http://"+target.substringAfterLast('@'));require(uri.port in 1..65535&&uri.host!=null&&uri.rawQuery==null&&uri.path.orEmpty() in listOf("","/"))
 val auth=target.substringBeforeLast('@',"")
 val credentials=when{legacy->auth;auth.isNotEmpty()&&':' !in auth&&scheme in listOf("ss","socks","socks5")->decode(Uri.decode(auth));else->Uri.decode(auth)}
 val protocol=when(scheme){"ss"->"Shadowsocks";"socks","socks5"->"SOCKS5";"http"->"HTTP";"https"->"HTTPS";else->error("protocol")}
 val user=credentials.substringBefore(':')
 return manualServer(protocol,mapOf("host" to uri.host,"port" to uri.port.toString(),"user" to user,"method" to user,"password" to credentials.substringAfter(':',""),"name" to label))
}
