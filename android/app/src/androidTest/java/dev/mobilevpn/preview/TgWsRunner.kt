package dev.mobilevpn.preview

import android.app.Instrumentation
import android.content.*
import android.os.*
import kotlinx.coroutines.*
import java.io.File
import java.net.*

class TgWsRunner:Instrumentation(){
 override fun onCreate(args:Bundle?){super.onCreate(args);start()}
 override fun onStart(){
  val c=targetContext;val out=Bundle();val log=mutableListOf<String>()
  val prefs=c.getSharedPreferences("ui-preview",0);val keys=listOf("product","dpiStrategy","dpiBackend");val original=keys.associateWith{prefs.getString(it,null)}
  fun waitFor(state:String){val end=SystemClock.elapsedRealtime()+35000;while(SystemClock.elapsedRealtime()<end){if(VpnStatus.state.value=="error")error(VpnStatus.error.value+" / "+c.getSharedPreferences("vpn-diagnostics",0).getString("last-start-error","")?.take(180));if(VpnStatus.state.value==state)return;SystemClock.sleep(100)};error("State timeout: $state")}
  try{
   VpnControl.stop(c);SystemClock.sleep(1500)
   val store=UiStore(c,false);store.text("product","SDP");store.text("dpiStrategy","tgws");store.text("dpiBackend","Root")
   check(store.tgws&&!store.rootedTransport&&!store.needsVpnPermission)
   check(DpiCatalog.available(store).any{it.id=="tgws"});log.add("no root or VPN permission")
   val link=TgWsSession.link(c);check(link==TgWsSession.link(c));check(link.getQueryParameter("server")=="127.0.0.1");check(link.getQueryParameter("port")==TgWsSession.PORT.toString())
   val secret=link.getQueryParameter("secret")!!;check(secret.matches(Regex("dd[0-9a-f]{32}")))
   val p=ProcessBuilder(File(c.applicationInfo.nativeLibraryDir,"libsvc-tgws.so").absolutePath,"--host","127.0.0.1","--link-ip","127.0.0.1","--port",TgWsSession.PORT.toString(),"--secret",secret,"--print-links").redirectErrorStream(true).start()
   val links=p.inputStream.bufferedReader().readText();check(p.waitFor()==0)
   check(links.contains(link.toString())){"Generated link differs from upstream"};log.add("persistent link matches upstream")
   runBlocking{
    val session=TgWsSession(c)
    try{session.open();check(runCatching{Socket().use{it.connect(InetSocketAddress("127.0.0.1",TgWsSession.PORT),500)}}.isSuccess)}finally{session.close()}
    check(runCatching{Socket().use{it.connect(InetSocketAddress("127.0.0.1",TgWsSession.PORT),500)}}.isFailure);log.add("local listener starts/stops")
   }
   VpnControl.start(c);waitFor("connected");check(VpnStatus.routingMode.value=="TG WS");log.add("foreground service ready")
   runBlocking{val result=TgWsSession.check(c);log.add("MTProto ${result.passed}/${result.total}");check(result.passed==1){result.error.orEmpty()+" / "+c.getSharedPreferences("vpn-diagnostics",0).getString("tgws-check-detail","")}}
   VpnControl.stop(c);waitFor("disconnected")
   check(runCatching{Socket().use{it.connect(InetSocketAddress("127.0.0.1",TgWsSession.PORT),500)}}.isFailure);log.add("service stop closes listener")
   out.putString("stream","PASS "+log.joinToString("; "))
  }catch(e:Throwable){out.putString("stream","FAIL ${e.javaClass.simpleName}: ${e.message?.take(180)}; "+log.joinToString("; "))}
  finally{VpnControl.stop(c);SystemClock.sleep(1500);val edit=prefs.edit();for((k,v)in original){if(v==null)edit.remove(k)else edit.putString(k,v)};edit.commit()}
  finish(0,out)
 }
}
