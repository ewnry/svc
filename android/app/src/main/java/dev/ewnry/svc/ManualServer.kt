package dev.ewnry.svc

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import org.json.JSONArray
import org.json.JSONObject
import java.net.URI

internal fun manualServer(protocol:String,fields:Map<String,String>):String {
 fun field(key:String)=fields[key].orEmpty()
 if(protocol=="JSON")return field("json").also{require(SubscriptionDecoder.decode(it).length()==1)}
 val host=field("host").trim();val port=field("port").trim().toInt()
 val uri=URI(null,null,host.removePrefix("[").removeSuffix("]"),port,null,null,null)
 require(port in 1..65535&&uri.host!=null)
 val name=field("name").trim().ifEmpty{host}
 val password=field("password")
 val node=JSONObject().put("address",host).put("port",port)
 val outbound=JSONObject().put("tag","proxy")
 when(protocol){
  "HTTP","HTTPS","SOCKS5"->{
   val user=field("user");require(password.isEmpty()||user.isNotEmpty())
   if(user.isNotEmpty())node.put("users",JSONArray().put(JSONObject().put("user",user).put("pass",password)))
   outbound.put("protocol",if(protocol=="SOCKS5")"socks"else"http").put("settings",JSONObject().put("servers",JSONArray().put(node)))
   if(protocol=="HTTPS")outbound.put("streamSettings",JSONObject().put("security","tls").put("tlsSettings",JSONObject().put("serverName",field("sni").ifBlank{host})))
  }
  "Shadowsocks"->{require(password.isNotEmpty()&&field("method").isNotBlank());outbound.put("protocol","shadowsocks").put("settings",JSONObject().put("servers",JSONArray().put(node.put("method",field("method").trim()).put("password",password))))}
  "VMess"->{val id=java.util.UUID.fromString(password).toString();outbound.put("protocol","vmess").put("settings",JSONObject().put("vnext",JSONArray().put(node.put("users",JSONArray().put(JSONObject().put("id",id).put("security","auto"))))));if(field("security")=="tls")outbound.put("streamSettings",JSONObject().put("security","tls").put("tlsSettings",JSONObject().put("serverName",field("sni").ifBlank{host})))}
  "VLESS","Trojan","Hysteria2"->{
   require(password.isNotEmpty())
   val query=mutableMapOf<String,String>()
   if(protocol!="Hysteria2"){
    query["security"]=field("security");query["type"]=field("network")
    if(field("network")=="grpc")query["serviceName"]=field("path") else if(field("path").isNotBlank())query["path"]=field("path")
    if(field("flow").isNotBlank()&&protocol=="VLESS")query["flow"]=field("flow")
    if(field("security")=="reality"){require(field("pbk").isNotBlank());query["pbk"]=field("pbk");query["sid"]=field("sid")}
   }else if(field("obfs").isNotBlank()){query["obfs"]="salamander";query["obfs-password"]=field("obfs")}
   if(field("sni").isNotBlank())query["sni"]=field("sni")
   fun encode(value:String)=android.net.Uri.encode(value)
   return SubscriptionDecoder.decode("${protocol.lowercase()}://${encode(password)}@${uri.rawAuthority}?${query.entries.joinToString("&"){(k,v)->"$k=${encode(v)}"}}#${encode(name)}").getJSONObject(0).toString()
  }
  else->error("Протокол не поддерживается")
 }
 return JSONObject().put("remarks",name).put("outbounds",JSONArray().put(outbound)).toString()
}

@Composable internal fun ManualServerForm(store:UiStore,dismiss:()->Unit,initial:String){
 val runtime=LocalVpnRuntime.current
 var protocol by remember{mutableStateOf("SOCKS5")}
 val fields=remember(protocol){mutableStateMapOf("security" to if(protocol=="Trojan")"tls"else"none","network" to "tcp","port" to when(protocol){"SOCKS5"->"10810";"HTTP"->"10809";else->"443"})}
 var error by remember{mutableStateOf(false)}
 fun update(key:String,value:String){fields[key]=value;error=false}
 var manual by remember{mutableStateOf(false)}
 var link by remember{mutableStateOf(initial.trim())}
 val clipboard=androidx.compose.ui.platform.LocalClipboardManager.current
 val protocols=listOf("SOCKS5","HTTP","HTTPS","VLESS","VMess","Trojan","Shadowsocks","Hysteria2","JSON")
 RpcSheet("Добавить сервер",dismiss){
  val modes=listOf("Ссылка","Вручную")
  if(LocalLook.current.glass)GSegment(modes,if(manual)1 else 0){manual=it==1;error=false}
  else Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly){modes.forEachIndexed{i,label->androidx.compose.material3.FilterChip(selected=manual==(i==1),onClick={manual=i==1;error=false},label={LocalizedText(label)})}}
  if(!manual){
   AppField(link,{link=it.trim();error=false},"Ссылка на сервер","vless://…",secret=true)
   SettingRow("Вставить из буфера",onClick={link=clipboard.getText()?.text.orEmpty().trim();error=link.isEmpty()})
   if(error)Txt("Проверьте ссылку на сервер",color=androidx.compose.material3.MaterialTheme.colorScheme.error)
   Action("Добавить",Modifier.fillMaxWidth(),link.isNotBlank()){
    val config=runCatching{serverKey(link)}.getOrElse{error=true;return@Action}
    runtime.addManualServer(config,"");dismiss()
   }
   return@RpcSheet
  }
  SettingChoice("Протокол",protocols.map{it to it},protocol){protocol=it;error=false}
  AppField(fields["name"].orEmpty(),{update("name",it)},"Название")
  if(protocol=="JSON")AppField(fields["json"].orEmpty(),{update("json",it)},"Xray JSON") else {
   AppField(fields["host"].orEmpty(),{update("host",it)},"Адрес")
   AppField(fields["port"].orEmpty(),{update("port",it)},"Порт")
   if(protocol in listOf("SOCKS5","HTTP","HTTPS"))AppField(fields["user"].orEmpty(),{update("user",it)},"Логин")
   AppField(fields["password"].orEmpty(),{update("password",it)},if(protocol in listOf("VLESS","VMess"))"UUID"else"Пароль",secret=true)
   if(protocol=="Shadowsocks")AppField(fields["method"].orEmpty(),{update("method",it)},"Шифр","aes-256-gcm")
   if(protocol in listOf("VLESS","VMess","Trojan")){
    val options=if(protocol=="VMess")listOf("none","tls")else listOf("none","tls","reality")
    SettingChoice("Защита",options.map{it to it},fields["security"].orEmpty()){update("security",it)}
   }
   if(protocol in listOf("VLESS","Trojan")){
    val networks=listOf("tcp","ws","grpc","xhttp","httpupgrade")
    SettingChoice("Транспорт",networks.map{it to it},fields["network"].orEmpty()){update("network",it)}
    if(fields["network"]!="tcp")AppField(fields["path"].orEmpty(),{update("path",it)},if(fields["network"]=="grpc")"Имя сервиса"else"Путь")
    if(protocol=="VLESS")AppField(fields["flow"].orEmpty(),{update("flow",it)},"Flow")
    if(fields["security"]=="reality"){
     AppField(fields["pbk"].orEmpty(),{update("pbk",it)},"Публичный ключ REALITY")
     AppField(fields["sid"].orEmpty(),{update("sid",it)},"Short ID")
    }
   }
   if(protocol in listOf("HTTPS","Hysteria2")||fields["security"] in listOf("tls","reality"))AppField(fields["sni"].orEmpty(),{update("sni",it)},"SNI")
   if(protocol=="Hysteria2")AppField(fields["obfs"].orEmpty(),{update("obfs",it)},"Пароль Salamander",secret=true)
  }
  if(error)Txt("Проверьте параметры сервера",secondary=true)
  Action("Добавить",Modifier.fillMaxWidth()){
   val config=runCatching{manualServer(protocol,fields)}.getOrElse{error=true;return@Action}
   runtime.addManualServer(config,fields["name"].orEmpty());dismiss()
  }
 }
}
