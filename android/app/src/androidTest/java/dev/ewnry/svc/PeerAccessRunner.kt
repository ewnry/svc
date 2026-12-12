package dev.ewnry.svc

import android.app.Instrumentation
import android.os.Bundle
import libv2ray.*
import org.json.*
import java.net.*

class PeerAccessRunner:Instrumentation(){
 override fun onCreate(arguments:Bundle?){super.onCreate(arguments);start()}
 override fun onStart(){val result=Bundle();var core:CoreController?=null
 try{
  check(targetContext.packageName=="dev.ewnry.svc.materialaudit")
  check(cupertinoSymbols.keys.containsAll(listOf("WifiTethering","Info","Devices","Save","VpnKey","TextFields","Code")))
  val store=UiStore(targetContext,false)
  check(LanPeerAccess.set(store,"127.0.0.1",true));check("127.0.0.1" in LanPeerAccess.blocked(UiStore(targetContext,false)))
  check(runCatching{LanPeerAccess.set(store,"not-an-ip",true)}.isFailure)
  val source=JSONObject().put("outbounds",JSONArray().put(JSONObject().put("tag","direct").put("protocol","freedom"))).toString()
  val inbound=LanSharing.addInbounds(source,"127.0.0.1",true,"isolated-test-password")
  val blocked=LanPeerAccess.configure(inbound,LanPeerAccess.blocked(store))
  val rule=JSONObject(blocked).getJSONObject("routing").getJSONArray("rules").getJSONObject(0)
  check(rule.getJSONArray("inboundTag").toString()==JSONArray(listOf("svc-lan-http","svc-lan-socks")).toString())
  check(rule.getJSONArray("source").getString(0)=="127.0.0.1")
  Libv2ray.initCoreEnv(targetContext.filesDir.path,"")
  core=Libv2ray.newCoreController(object:CoreCallbackHandler{override fun startup()=0L;override fun shutdown()=0L;override fun onEmitStatus(code:Long,status:String)=0L})
  core.startLoop(ProxyConnections.open(blocked),-1);check(core.isRunning)
  val local=InetAddress.getByName("127.0.0.1")
  ServerSocket(0,1,local).use{target->
   target.soTimeout=1200
   Socket(local,10809).use{s->s.soTimeout=2000
    val eol=13.toChar().toString()+10.toChar()
    val auth=android.util.Base64.encodeToString("svc:isolated-test-password".toByteArray(),android.util.Base64.NO_WRAP)
    s.getOutputStream().write((listOf("GET http://127.0.0.1:${target.localPort}/ HTTP/1.1","Host: localhost","Proxy-Authorization: Basic $auth","Connection: close","").joinToString(eol)+eol).toByteArray())
    check(runCatching{target.accept().use{}}.exceptionOrNull() is SocketTimeoutException){"Blocked request reached destination"}
   }
  }
  check(ProxyConnections.peers.value.isEmpty()){"Denied traffic counted as successful proxy use"}
  check(LanPeerAccess.set(store,"127.0.0.1",false));check(LanPeerAccess.blocked(UiStore(targetContext,false)).isEmpty())
  check(LanPeerAccess.configure(inbound,emptySet())==inbound)
  result.putString("result","PASS: persistent IP block/unblock, core blocked authenticated request before destination, LAN-only rule, denied events excluded, named Cupertino mappings present")
  finish(-1,result)
 }catch(t:Throwable){result.putString("error",t.stackTraceToString());finish(0,result)}finally{runCatching{core?.stopLoop()};ProxyConnections.close()}
 }
}
