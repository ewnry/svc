package dev.mobilevpn.preview

import android.app.Instrumentation
import android.os.Bundle
import android.content.*
import java.net.*
import okhttp3.*
import org.json.*
import libv2ray.*
import java.util.concurrent.TimeUnit

class RoutingNetworkRunner:Instrumentation(){
 override fun onCreate(arguments:Bundle?){super.onCreate(arguments);start()}
 override fun onStart(){
  val context=targetContext;val result=Bundle();var core:CoreController?=null;var client:OkHttpClient?=null
  try{
   val sourceStore=UiStore(context,restoreProfiles=false)
   val servers=ProfileRepository.restore(context,sourceStore.subscriptions.map{it.name})
   val source=ProfileRepository.config(sourceStore.selected)?:ProfileRepository.config(servers.first().id)!!
   val isolated=object:ContextWrapper(context){override fun getApplicationContext():Context=this;override fun getSharedPreferences(name:String,mode:Int)=super.getSharedPreferences("routing-network-$name",mode)}
   isolated.getSharedPreferences("ui-preview",0).edit().clear().commit()
   val settings=UiStore(isolated,restoreProfiles=false);settings.text("mode","Обход РФ")
   val config=JSONObject(ConfigAssembler.build(source,settings));config.put("stats",JSONObject())
   val policy=config.optJSONObject("policy")?:JSONObject();policy.put("system",JSONObject().put("statsOutboundUplink",true).put("statsOutboundDownlink",true));config.put("policy",policy)
   val port=ServerSocket(0,1,InetAddress.getByName("127.0.0.1")).use{it.localPort}
   config.put("inbounds",JSONArray().put(JSONObject().put("tag","test-socks").put("listen","127.0.0.1").put("port",port).put("protocol","socks").put("settings",JSONObject().put("auth","noauth"))))
   Libv2ray.initCoreEnv(context.filesDir.absolutePath,"")
   val controller=Libv2ray.newCoreController(object:CoreCallbackHandler{override fun startup()=0L;override fun shutdown()=0L;override fun onEmitStatus(code:Long,status:String)=0L});core=controller;controller.startLoop(config.toString(),-1)
   client=OkHttpClient.Builder().proxy(Proxy(Proxy.Type.SOCKS,InetSocketAddress("127.0.0.1",port))).callTimeout(20,TimeUnit.SECONDS).followRedirects(false).build()
   controller.queryAllOutboundTrafficStats()
   val russian=client.newCall(Request.Builder().url("https://ya.ru/").get().build()).execute().use{response->check(response.code==200);response.body!!.byteStream().readNBytes(65536);true}
   val counters=controller.queryAllOutboundTrafficStats()
   val directTraffic=counters.split(';').any{entry->val parts=entry.split(',');parts.size==3&&parts[0].startsWith("svc-direct")&&(parts[2].toLongOrNull()?:0)>0}
   val remoteIp=client.newCall(Request.Builder().url("https://api.ipify.org?format=json").get().build()).execute().use{response->check(response.code==200);JSONObject(response.body!!.string()).getString("ip")}
   val localIp=SubscriptionHttp.client.newCall(Request.Builder().url("https://api.ipify.org?format=json").get().build()).execute().use{response->check(response.code==200);JSONObject(response.body!!.string()).getString("ip")}
   check(russian&&directTraffic&&remoteIp!=localIp){"Route did not match expected egress"}
   result.putString("stream","PASS RF routing: Russian site HTTP200 via direct counter; foreign IP-check egress differs from local. No system VPN interface created.")
  }catch(e:Throwable){result.putString("stream","FAIL RF network: "+e.javaClass.simpleName+": "+e.message.orEmpty().replace(Regex("https?://\\S+"),"[URL]").replace(Regex("[A-Za-z0-9_+/=-]{36,}"),"[secret]").takeLast(800))}
  finally{client?.dispatcher?.cancelAll();client?.connectionPool?.evictAll();runCatching{core?.stopLoop()}}
  context.getSharedPreferences("vpn-diagnostics",0).edit().putString("routing-network-test",result.getString("stream")).commit()
  finish(-1,result)
 }
}
