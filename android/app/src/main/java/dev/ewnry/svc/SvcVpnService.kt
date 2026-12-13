package dev.ewnry.svc

import android.app.*
import android.content.Intent
import android.net.VpnService
import android.os.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.collectLatest
import libv2ray.*

object VpnStatus{
 val rates=MutableStateFlow<Pair<Long,Long>?>(null)
 val state=MutableStateFlow("disconnected")
 val connectionAttempt=MutableStateFlow(0)
 val error=MutableStateFlow("")
 val blocking=MutableStateFlow(false)
 val started=MutableStateFlow(0L)
 val serverName=MutableStateFlow("")
 val latency=MutableStateFlow<Long?>(null)
 val checkedAt=MutableStateFlow(0L)
 val serverId=MutableStateFlow("")
 val routingMode=MutableStateFlow("")
}
class SvcVpnService:VpnService(){
 private val dispatcher=java.util.concurrent.Executors.newSingleThreadExecutor().asCoroutineDispatcher()
 private val scope=CoroutineScope(SupervisorJob()+dispatcher)
 private var startJob:Job?=null
 private var healthJob:Job?=null
 private var ratesJob:Job?=null
 private var networkJob:Job?=null
 private var rootWatchJob:Job?=null
 private var reconfigureJob:Job?=null
 private val configurationKeys=setOf("lanBlockedPeers","connectionOutput","splitApps","splitPackages","killSwitch","dnsTransport","mode","dns","dnsAddress","backend","lan","expert","rfPreset","customRoutingProfiles","rules","dpiStrategy","dpiBackend","dpiDns","profileRevision","routingIpv4","routingIpv6")
 private val preferencesListener=android.content.SharedPreferences.OnSharedPreferenceChangeListener{_,key->
  if(key=="killSwitch"&&VpnStatus.blocking.value&&!getSharedPreferences("ui-preview",0).getBoolean("killSwitch",false)){android.os.Handler(mainLooper).post{shutdown()}}
  if(key!=null&&(key in configurationKeys||key.startsWith("route:")||key.startsWith("expert")||key.startsWith("fragment")||key.startsWith("noise"))&&VpnStatus.state.value in listOf("connecting","connected")&&!stopping){
   reconfigureJob?.cancel()
   reconfigureJob=scope.launch{delay(450);withContext(Dispatchers.Main){if(!stopping&&VpnControl.active()){pendingServer=VpnStatus.serverId.value;shutdown()}}}
  }
 }
 override fun onCreate(){super.onCreate();getSharedPreferences("ui-preview",0).registerOnSharedPreferenceChangeListener(preferencesListener)}
 private val checkRequests=kotlinx.coroutines.channels.Channel<Unit>(kotlinx.coroutines.channels.Channel.CONFLATED)
 @Volatile private var tunnel:ParcelFileDescriptor?=null
 @Volatile private var core:CoreController?=null
 private var rootDpi:RootDpiSession?=null
 private var tgwsSession:TgWsSession?=null
 private var dpiSession:DpiSession?=null
 private var dpiWatchJob:Job?=null
 @Volatile private var rootTunnel:RootTunnel?=null
 @Volatile private var stopping=false
 private var destroyed=false
 private var cleanupDone=false
 private var pendingServer:String?=null
 private fun update(state:String){VpnStatus.state.value=state;VpnControl.refreshTile(this)}
 private fun createTunnel(settings:UiStore):ParcelFileDescriptor{
  val builder=Builder().setSession("SVC").setMtu(ExpertConfig.mtu(settings)).addAddress("172.30.0.1",30).addRoute("0.0.0.0",0).addDnsServer("1.1.1.1")
  SplitTunnel.apply(builder,settings)
  if(!Ipv6Policy.blocked(settings))builder.addAddress("fdfe:dcba:9876::1",126).addRoute("::",0)
  return builder.establish()?:error("Android не разрешил VPN")
 }
 private fun measure(controller:CoreController):Long{
  for(url in listOf("https://www.gstatic.com/generate_204","https://cp.cloudflare.com/generate_204")){
   if(stopping)return -1L
   val value=runCatching{controller.measureDelay(url)}.getOrDefault(-1L)
   if(value>=0)return value
  }
  return -1L
 }
 override fun onStartCommand(intent:Intent?,flags:Int,startId:Int):Int{
  if(intent?.action==VpnControl.CHECK){if(VpnStatus.state.value=="connected")checkRequests.trySend(Unit);return START_NOT_STICKY}
  if(intent?.action in listOf(VpnControl.STOP,"stop")){pendingServer=null;shutdown();return START_NOT_STICKY}
  if(intent?.action==VpnControl.SWITCH){
   pendingServer=intent.getStringExtra("server")
   if(stopping||VpnControl.active()){shutdown();return START_NOT_STICKY}
  }else if(stopping&&intent?.action==VpnControl.START){
   pendingServer=intent.getStringExtra("server")?:UiStore(this,false).selected
   return START_NOT_STICKY
  }
  if(stopping||VpnControl.active())return START_NOT_STICKY
  cleanupDone=false
  update("connecting");VpnStatus.error.value=""
  getSharedPreferences("vpn-diagnostics",0).edit().remove("last-start-error").apply()
  val manager=getSystemService(NotificationManager::class.java)
  manager.createNotificationChannel(NotificationChannel("vpn",L10n.text("Управление VPN"),NotificationManager.IMPORTANCE_LOW))
  startForeground(1,VpnControl.notification(this,"connecting"))
  val settings=UiStore(this,restoreProfiles=false)
  val selected=pendingServer?:intent?.getStringExtra("server")?:settings.selected
  VpnStatus.serverId.value=selected
  pendingServer=null
  VpnStatus.latency.value=null
  VpnStatus.connectionAttempt.value=0
  startJob=scope.launch{
   var phase="config"
   try{
    if(settings.product=="SVC"&&LanSharing.enabled(settings))LanSharing.prepare(settings)
    val rooted=settings.rootedTransport
    require(!(settings.product=="SVC"&&rooted&&settings.killSwitch)){"Отключите root-режим для Kill switch"}
    if(settings.needsVpnPermission)check(prepare(this@SvcVpnService)==null){"Откройте SVC и подтвердите разрешение Android на VPN"}
    else if(rooted){
     val manager=getSystemService(android.net.ConnectivityManager::class.java)
     check(manager.allNetworks.none{manager.getNetworkCapabilities(it)?.hasTransport(android.net.NetworkCapabilities.TRANSPORT_VPN)==true}){"Отключите другой VPN перед запуском root-режима"}
    }
    if(settings.tgws){
     phase="tgws";VpnStatus.serverName.value="TG WS"
     val session=TgWsSession(this@SvcVpnService);tgwsSession=session;session.open();ensureActive()
     VpnStatus.routingMode.value="TG WS";VpnStatus.started.value=SystemClock.elapsedRealtime();update("connected");VpnControl.showNotification(this@SvcVpnService,"connected")
     dpiWatchJob=scope.launch{session.awaitClosed();if(!stopping){VpnStatus.error.value="TG WS остановлен. Включите прокси повторно.";withContext(Dispatchers.Main){shutdown(failed=true)}}}
     healthJob=scope.launch{while(isActive&&!stopping){checkRequests.receive();val result=TgWsSession.check(this@SvcVpnService);VpnStatus.latency.value=result.millis?:-1L;VpnControl.showNotification(this@SvcVpnService,"connected")}}
     return@launch
    }
    if(settings.product=="SDP"&&DpiCatalog.selected(settings).engine=="zapret2"){
     phase="root"
     val strategy=DpiCatalog.selected(settings);VpnStatus.serverName.value=strategy.name
     val session=RootDpiSession(this@SvcVpnService,strategy);rootDpi=session;session.open();ensureActive();check(RootDpiSession.health()>=0){"Нет ответа после включения DPI"}
     VpnStatus.routingMode.value="SDP";VpnStatus.started.value=SystemClock.elapsedRealtime();update("connected");VpnControl.showNotification(this@SvcVpnService,"connected")
     rootWatchJob=scope.launch{session.awaitClosed();if(!stopping){VpnStatus.error.value="zapret2 остановлен. Сеть восстановлена.";withContext(Dispatchers.Main){shutdown(failed=true)}}}
     healthJob=scope.launch{while(isActive&&!stopping){val measured=if(NetworkAccess.available.value)RootDpiSession.health()else -1L;VpnStatus.latency.value=measured;VpnControl.showNotification(this@SvcVpnService,"connected");withTimeoutOrNull(20000){checkRequests.receive()}}}
     return@launch
    }
    var config=if(settings.product=="SDP"){
     val strategy=DpiCatalog.selected(settings);VpnStatus.serverName.value=strategy.name
     val session=DpiSession(this@SvcVpnService,strategy);dpiSession=session;session.open();session.config(settings)
    }else{
     val servers=ProfileRepository.restore(this@SvcVpnService,settings.subscriptions.map{it.name})
     VpnStatus.serverName.value=servers.firstOrNull{it.id==selected}?.name?:"Выбранный сервер"
     val source=ProfileRepository.config(selected)?:error("Сначала обновите подписку и выберите сервер")
     ConfigAssembler.build(source,settings)
    }
    ensureActive();Libv2ray.initCoreEnv(filesDir.absolutePath,"")
    val controller=Libv2ray.newCoreController(object:CoreCallbackHandler{override fun startup()=0L;override fun shutdown()=0L;override fun onEmitStatus(code:Long,status:String)=0L})
    ensureActive();core=controller
    var descriptor=-1
    if(rooted){
     phase="root"
     val port=java.net.ServerSocket(0,0,java.net.InetAddress.getByName("127.0.0.1")).use{it.localPort}
     val password=java.util.UUID.randomUUID().toString().replace("-","")
     config=RootTunnel.config(config,port,password)
     val session=RootTunnel(this@SvcVpnService,port,password,ExpertConfig.mtu(settings));rootTunnel=session
     session.open();ensureActive()
    }else if(!settings.proxyOnly){
     phase="tun"
     val created=createTunnel(settings)
     if(!isActive||stopping){created.close();throw CancellationException()}
     val previous=tunnel;tunnel=created;descriptor=created.fd;runCatching{previous?.close()}
    }
    if(settings.localProxy)config=LocalSocks.configure(config,settings.proxyOnly)
    if(settings.product=="SVC")config=LanSharing.configure(config,settings)
    if(settings.product=="SVC")config=ConnectionEvidence.configure(config)
    if(settings.product=="SVC")config=org.json.JSONObject(config).apply{
     put("stats",org.json.JSONObject());val policy=optJSONObject("policy")?:org.json.JSONObject();val system=policy.optJSONObject("system")?:org.json.JSONObject()
     system.put("statsOutboundUplink",true).put("statsOutboundDownlink",true);put("policy",policy.put("system",system))
    }.toString()
    phase="core";retryConnection("core"){controller.startLoop(config,descriptor)};ensureActive();VpnStatus.blocking.value=false;check(controller.isRunning){"Ядро не запустилось"}
    phase="probe"
    if(!settings.expert||ExpertConfig.flag(settings,"expertCheckOnConnect",true)){
     val targets=listOf("https://www.gstatic.com/generate_204","https://cp.cloudflare.com/generate_204")
     retryConnection("probe",onAttempt={attempt->VpnStatus.connectionAttempt.value=attempt;ConnectionEvidence.begin()}){attempt->
      try{
       val value=controller.measureDelay(targets[(attempt-1)%targets.size])
       if(value<0)throw java.net.SocketTimeoutException("Probe timed out")
       value
      }catch(e:CancellationException){throw e}catch(e:Exception){
       delay(100);throw ConnectionFailure(ConnectionEvidence.best(ConnectionIssue.from(e,"probe")),e)
      }
     }
    };ConnectionEvidence.finish();ensureActive()
    if(rooted){
     phase="root";val session=rootTunnel?:error("Root-подключение отменено");session.activate();ensureActive()
     rootWatchJob=scope.launch{session.awaitClosed();if(!stopping){VpnStatus.error.value="Root-туннель остановился. Сеть восстановлена, подключитесь повторно.";withContext(Dispatchers.Main){shutdown(failed=true)}}}
    }
    dpiSession?.let{session->dpiWatchJob=scope.launch{session.awaitClosed();if(!stopping){VpnStatus.error.value="DPI остановлен. Подключитесь повторно.";withContext(Dispatchers.Main){shutdown(failed=true)}}}}
    if(stopping)throw CancellationException()
    VpnStatus.routingMode.value=settings.mode;VpnStatus.started.value=SystemClock.elapsedRealtime();update("connected");VpnControl.showNotification(this@SvcVpnService,"connected")
    if(settings.product=="SVC")ratesJob=scope.launch{
     var last=SystemClock.elapsedRealtime()
     while(isActive){
      delay(1000);val now=SystemClock.elapsedRealtime();val dt=(now-last).coerceAtLeast(1);last=now
      VpnStatus.rates.value=runCatching{
       var up=0L;var down=0L
       controller.queryAllOutboundTrafficStats().split(';').forEach{row->val fields=row.split(',');if(fields.size==3){val bytes=fields[2].toLongOrNull()?:0L;when(fields[1]){"uplink"->up+=bytes;"downlink"->down+=bytes}}}
       (down*1000/dt) to (up*1000/dt)
      }.getOrNull()
     }
    }
    healthJob=scope.launch{
     while(isActive&&!stopping){
      if(!controller.isRunning){VpnStatus.error.value="Ядро VPN остановилось";withContext(Dispatchers.Main){shutdown(failed=true)};break}
      val delay=if(NetworkAccess.available.value&&!NetworkAccess.blocked.value)measure(controller)else -1L
      ensureActive();if(stopping)break
      VpnStatus.latency.value=delay;VpnStatus.checkedAt.value=SystemClock.elapsedRealtime();VpnControl.showNotification(this@SvcVpnService,"connected")
      withTimeoutOrNull(20_000){checkRequests.receive()}
     }
    }
    networkJob=CoroutineScope(scope.coroutineContext+Dispatchers.Main).launch{
     NetworkAccess.changes.drop(1).collectLatest{
      delay(700)
      if(!stopping&&VpnStatus.state.value=="connected"&&NetworkAccess.available.value&&!NetworkAccess.blocked.value){
       pendingServer=VpnStatus.serverId.value.ifBlank{selected};shutdown()
      }
     }
    }
   }catch(e:CancellationException){throw e}catch(e:Throwable){
    if(stopping)return@launch
    val diagnostic=(phase+": "+e.javaClass.simpleName+": "+e.message.orEmpty()).replace(Regex("https?://\\S+"),"[URL]").replace(Regex("[0-9a-fA-F]{8}-[0-9a-fA-F-]{27,}"),"[UUID]").replace(Regex("[A-Za-z0-9_+/=-]{36,}"),"[secret]").takeLast(1200)
    getSharedPreferences("vpn-diagnostics",0).edit().putString("last-start-error",diagnostic).apply()
    VpnStatus.error.value=if(phase=="tgws"){if(e is java.net.BindException)"Порт TG WS занят. Отключите другой локальный прокси."else "Не удалось включить TG WS. Попробуйте ещё раз."}else if(settings.product=="SDP")if(phase=="root")"Не удалось включить DPI. Проверьте root-доступ и выбранную стратегию."else"Не удалось включить DPI. Попробуйте другую стратегию."else when(phase){
     "config"->if(e is IllegalArgumentException||e is IllegalStateException)e.message?.takeIf{!it.contains("://")||it.startsWith("Укажите адрес DNS")||it.startsWith("DNS:")}?:"Проверьте DNS и маршрутизацию."else "Не удалось собрать настройки профиля."
     "tun"->"Android не разрешил создать VPN-интерфейс. Подтвердите подключение в SVC."
     "root"->e.message?.takeIf{it.startsWith("Root")||it.startsWith("Требуется root")||it.startsWith("Не получен root")||it.startsWith("Не найден компонент")||it.startsWith("Не удалось настроить root")}?:"Не удалось включить root-режим. Проверьте разрешение root для SVC."
     "probe","core"->ConnectionEvidence.best(if(e is ConnectionFailure)e.issue else ConnectionIssue.from(e,phase)).display()
     else->"Не удалось запустить ядро с этим профилем. Проверьте правила и geodata."
    }
    withContext(Dispatchers.Main){shutdown(failed=true)}
   }
  }
  return START_NOT_STICKY
 }
 private fun shutdown(failed:Boolean=false){
  if(stopping||cleanupDone)return
  val starting=startJob
  ratesJob?.cancel();ratesJob=null;VpnStatus.rates.value=null
  stopping=true;dpiWatchJob?.cancel();dpiWatchJob=null;startJob?.cancel();healthJob?.cancel();healthJob=null;networkJob?.cancel();networkJob=null;rootWatchJob?.cancel();rootWatchJob=null;update("stopping")
  // VpnService remains system-bound: stopSelf alone does not close its TUN.
  val settings=UiStore(this,restoreProfiles=false)
  val protect=!destroyed&&settings.product=="SVC"&&settings.killSwitch&&!settings.rootedTransport&&!settings.proxyOnly&&(failed||pendingServer!=null)
  val descriptor=tunnel;tunnel=null
  if(protect)runCatching{tunnel=createTunnel(settings)}.onFailure{VpnStatus.error.value="Не удалось удержать защиту. Включите блокировку без VPN в настройках Android."}
  VpnStatus.blocking.value=tunnel!=null
  runCatching{descriptor?.close()}
  CoroutineScope(SupervisorJob()+Dispatchers.IO).launch{
   starting?.join()
   val root=rootTunnel;rootTunnel=null;runCatching{root?.close()}
   val rootFilter=rootDpi;rootDpi=null;runCatching{rootFilter?.close()}
   val controller=core;core=null;runCatching{controller?.stopLoop()};ProxyConnections.close();ConnectionEvidence.close()
   val dpi=dpiSession;dpiSession=null;runCatching{dpi?.close()}
   val tg=tgwsSession;tgwsSession=null;runCatching{tg?.close()}
   withContext(Dispatchers.Main){
    VpnStatus.started.value=0L;VpnStatus.latency.value=null;update(if(failed)"error"else"disconnected")
    val next=pendingServer;pendingServer=null
    cleanupDone=true;stopping=false
    if(next!=null&&!destroyed){
     onStartCommand(Intent(this@SvcVpnService,SvcVpnService::class.java).setAction(VpnControl.START).putExtra("server",next),0,0)
    }else{
     if(tunnel!=null&&!destroyed){
      cleanupDone=false
      VpnControl.showNotification(this@SvcVpnService,"error")
      return@withContext
     }
     stopForeground(STOP_FOREGROUND_REMOVE)
     VpnControl.showNotification(this@SvcVpnService,if(failed)"error"else"disconnected")
     stopSelf()
     if(destroyed)dispatcher.close()
    }
   }
  }
 }
 override fun onRevoke(){shutdown();super.onRevoke()}
 override fun onDestroy(){getSharedPreferences("ui-preview",0).unregisterOnSharedPreferenceChangeListener(preferencesListener);reconfigureJob?.cancel();destroyed=true;if(cleanupDone)dispatcher.close()else shutdown();scope.cancel();super.onDestroy()}
}
