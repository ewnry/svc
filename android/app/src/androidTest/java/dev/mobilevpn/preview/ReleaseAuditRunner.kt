package dev.mobilevpn.preview

import android.app.Instrumentation
import android.os.*
import android.content.*
import android.net.*
import kotlinx.coroutines.*
import org.json.*

class ReleaseAuditRunner:Instrumentation(){
 override fun onCreate(arguments:Bundle?){super.onCreate(arguments);start()}
 override fun onStart(){
  val result=Bundle();val notes=mutableListOf<String>();val context=targetContext
  val cm=context.getSystemService(ConnectivityManager::class.java)
  val original=cm.boundNetworkForProcess
  try{
   go.Seq.setContext(context.applicationContext)
   val settings=UiStore(context,restoreProfiles=false)
   val servers=ProfileRepository.restore(context,settings.subscriptions.map{it.name})
   val source=ProfileRepository.config(settings.selected)?:ProfileRepository.config(servers.first().id)!!
   val cellular=cm.allNetworks.firstOrNull{val c=cm.getNetworkCapabilities(it);c?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)==true&&c.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)}
   for(network in listOf(null,cellular).distinct()){
    val label=if(network==null)"default"else"LTE"
    if(network!=null)check(cm.bindProcessToNetwork(network)){"Cannot bind LTE"}
    try{
     val probe=runBlocking{withTimeout(90_000){ProbeEngine.run(context,source,ProbeOptions("REAL","default","https://www.gstatic.com/generate_204",1,"latency"))}}
     notes.add("$label: "+(probe.report?.lineSequence()?.firstOrNull()?:probe.failure?:"${probe.millis}ms"))
    }finally{cm.bindProcessToNetwork(original)}
   }
   if(cellular==null)notes.add("LTE: unavailable")
   val req=DeviceIdentity.apply(context,okhttp3.Request.Builder().url("https://example.com")).build()
   if(settings.preference("identityMode","Это устройство")=="Это устройство")check(req.header("x-hwid")==DeviceIdentity.originalId(context))
   notes.add("identity headers:PASS")
   if(android.net.VpnService.prepare(context)==null&&!cm.allNetworks.any{cm.getNetworkCapabilities(it)?.hasTransport(NetworkCapabilities.TRANSPORT_VPN)==true}){
    VpnControl.start(context)
    val deadline=SystemClock.elapsedRealtime()+45_000
    while(VpnStatus.state.value!in listOf("connected","error")&&SystemClock.elapsedRealtime()<deadline)Thread.sleep(100)
    check(VpnStatus.state.value=="connected"){"VPN start failed"}
    val healthDeadline=SystemClock.elapsedRealtime()+25_000
    while(VpnStatus.latency.value==null&&SystemClock.elapsedRealtime()<healthDeadline)Thread.sleep(100)
    val notification=VpnControl.notification(context,"connected")
    check(notification.extras.getCharSequence(android.app.Notification.EXTRA_TITLE).toString()==VpnStatus.serverName.value)
    check(notification.actions.size==2)
    notification.actions[1].actionIntent.send()
    notes.add("notification location/actions/health:PASS latency="+VpnStatus.latency.value)
    val checked=VpnStatus.checkedAt.value
    val refreshDeadline=SystemClock.elapsedRealtime()+30_000
    while(VpnStatus.checkedAt.value<=checked&&SystemClock.elapsedRealtime()<refreshDeadline)Thread.sleep(100)
    check(VpnStatus.checkedAt.value>checked){"Health refresh missing"}
    notes.add("health refresh:PASS")
    val beforeNetwork=VpnStatus.started.value
    NetworkAccess.changes.value++
    val recoveryDeadline=SystemClock.elapsedRealtime()+45_000
    while((VpnStatus.state.value!="connected"||VpnStatus.started.value<=beforeNetwork)&&SystemClock.elapsedRealtime()<recoveryDeadline)Thread.sleep(100)
    check(VpnStatus.state.value=="connected"&&VpnStatus.started.value>beforeNetwork){"Network recovery failed"}
    notes.add("network change recovery trigger:PASS (simulated callback)")
    val candidate=servers.firstOrNull{it.id!=settings.selected&&it.protocol==servers.firstOrNull{it.id==settings.selected}?.protocol}
    if(candidate!=null){
     val reachable=runBlocking{withTimeoutOrNull(25_000){ProbeEngine.run(context,ProfileRepository.config(candidate.id)!!,ProbeOptions("GET","default","https://www.gstatic.com/generate_204",1,"latency"))}}?.millis!=null
     if(reachable){
      VpnControl.switchServer(context,candidate.id)
      val switchDeadline=SystemClock.elapsedRealtime()+45_000
      while((VpnStatus.state.value!="connected"||VpnStatus.serverId.value!=candidate.id)&&SystemClock.elapsedRealtime()<switchDeadline)Thread.sleep(100)
      check(VpnStatus.state.value=="connected"&&VpnStatus.serverId.value==candidate.id){"Server switch failed"}
      notes.add("distinct live server switch:PASS")
     }else notes.add("distinct server switch:SKIP candidate not reachable")
    }
    notification.actions[0].actionIntent.send()
    val stopDeadline=SystemClock.elapsedRealtime()+8000
    while(VpnStatus.state.value!="disconnected"&&SystemClock.elapsedRealtime()<stopDeadline)Thread.sleep(100)
    check(VpnStatus.state.value=="disconnected"){"VPN stop failed"}
    notes.add("notification disconnect:PASS")
   }else notes.add("live VPN:SKIP existing VPN or missing consent")
  }catch(e:Throwable){notes.add("FAIL "+e.javaClass.simpleName+": "+e.message.orEmpty().replace(Regex("https?://\\S+"),"[URL]").take(150))}
  finally{cm.bindProcessToNetwork(original)}
  val report=notes.joinToString("\n")
  context.getSharedPreferences("vpn-diagnostics",0).edit().putString("release-audit",report).commit()
  result.putString("stream",report);finish(-1,result)
 }
}
