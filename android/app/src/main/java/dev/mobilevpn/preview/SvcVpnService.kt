package dev.mobilevpn.preview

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
 val state=MutableStateFlow("disconnected")
 val error=MutableStateFlow("")
 val started=MutableStateFlow(0L)
 val serverName=MutableStateFlow("")
 val latency=MutableStateFlow<Long?>(null)
 val checkedAt=MutableStateFlow(0L)
 val serverId=MutableStateFlow("")
}
class SvcVpnService:VpnService(){
 private val dispatcher=java.util.concurrent.Executors.newSingleThreadExecutor().asCoroutineDispatcher()
 private val scope=CoroutineScope(SupervisorJob()+dispatcher)
 private var startJob:Job?=null
 private var healthJob:Job?=null
 private var networkJob:Job?=null
 private val checkRequests=kotlinx.coroutines.channels.Channel<Unit>(kotlinx.coroutines.channels.Channel.CONFLATED)
 @Volatile private var tunnel:ParcelFileDescriptor?=null
 @Volatile private var core:CoreController?=null
 @Volatile private var stopping=false
 private var destroyed=false
 private var cleanupDone=false
 private var pendingServer:String?=null
 private fun update(state:String){VpnStatus.state.value=state;VpnControl.refreshTile(this)}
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
  startJob=scope.launch{
   var phase="config"
   try{
    check(settings.backend!="Root"){"Root-режим ещё не подключён. Выберите обычный VPN."}
    check(prepare(this@SvcVpnService)==null){"Откройте SVC и подтвердите разрешение Android на VPN"}
    val servers=ProfileRepository.restore(this@SvcVpnService,settings.subscriptions.map{it.name})
    VpnStatus.serverName.value=servers.firstOrNull{it.id==selected}?.name?:"Выбранный сервер"
    val source=ProfileRepository.config(selected)?:error("Сначала обновите подписку и выберите сервер")
    val config=ConfigAssembler.build(source,settings)
    ensureActive();Libv2ray.initCoreEnv(filesDir.absolutePath,"")
    val controller=Libv2ray.newCoreController(object:CoreCallbackHandler{override fun startup()=0L;override fun shutdown()=0L;override fun onEmitStatus(code:Long,status:String)=0L})
    ensureActive();core=controller
    phase="tun"
    val created=Builder().setSession("SVC").setMtu(ExpertConfig.mtu(settings)).addAddress("172.30.0.1",30).addAddress("fdfe:dcba:9876::1",126).addRoute("0.0.0.0",0).addRoute("::",0).addDnsServer("1.1.1.1").addDisallowedApplication(packageName).establish()?:error("Android не разрешил VPN")
    if(!isActive||stopping){created.close();throw CancellationException()}
    tunnel=created
    phase="core";controller.startLoop(config,created.fd);ensureActive();check(controller.isRunning){"Ядро не запустилось"}
    phase="probe";if(!settings.expert||ExpertConfig.flag(settings,"expertCheckOnConnect",true))check(measure(controller)>=0){"Нет ответа через VPN"};ensureActive()
    if(stopping)throw CancellationException()
    VpnStatus.started.value=SystemClock.elapsedRealtime();update("connected");VpnControl.showNotification(this@SvcVpnService,"connected")
    healthJob=scope.launch{
     while(isActive&&!stopping){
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
       pendingServer=selected;shutdown()
      }
     }
    }
   }catch(e:CancellationException){throw e}catch(e:Throwable){
    if(stopping)return@launch
    val diagnostic=(phase+": "+e.javaClass.simpleName+": "+e.message.orEmpty()).replace(Regex("https?://\\S+"),"[URL]").replace(Regex("[0-9a-fA-F]{8}-[0-9a-fA-F-]{27,}"),"[UUID]").replace(Regex("[A-Za-z0-9_+/=-]{36,}"),"[secret]").takeLast(1200)
    getSharedPreferences("vpn-diagnostics",0).edit().putString("last-start-error",diagnostic).apply()
    VpnStatus.error.value=when(phase){
     "config"->if(e is IllegalArgumentException||e is IllegalStateException)e.message?.takeIf{!it.contains("://")||it.startsWith("Укажите адрес DNS")||it.startsWith("DNS:")}?:"Проверьте DNS и маршрутизацию."else "Не удалось собрать настройки профиля."
     "tun"->"Android не разрешил создать VPN-интерфейс. Подтвердите подключение в SVC."
     "probe"->"Ядро запущено, но нет ответа через VPN. Проверьте сервер и DNS."
     else->"Не удалось запустить ядро с этим профилем. Проверьте правила и geodata."
    }
    withContext(Dispatchers.Main){shutdown(failed=true)}
   }
  }
  return START_NOT_STICKY
 }
 private fun shutdown(failed:Boolean=false){
  if(stopping||cleanupDone)return
  stopping=true;startJob?.cancel();healthJob?.cancel();healthJob=null;networkJob?.cancel();networkJob=null;update("stopping")
  // VpnService remains system-bound: stopSelf alone does not close its TUN.
  val descriptor=tunnel;tunnel=null;runCatching{descriptor?.close()}
  CoroutineScope(SupervisorJob()+Dispatchers.IO).launch{
   val controller=core;core=null;runCatching{controller?.stopLoop()}
   withContext(Dispatchers.Main){
    VpnStatus.started.value=0L;VpnStatus.latency.value=null;update(if(failed)"error"else"disconnected")
    val next=pendingServer;pendingServer=null
    cleanupDone=true;stopping=false
    if(next!=null&&!failed&&!destroyed){
     onStartCommand(Intent(this@SvcVpnService,SvcVpnService::class.java).setAction(VpnControl.START).putExtra("server",next),0,0)
    }else{
     stopForeground(STOP_FOREGROUND_REMOVE)
     VpnControl.showNotification(this@SvcVpnService,if(failed)"error"else"disconnected")
     stopSelf()
     if(destroyed)dispatcher.close()
    }
   }
  }
 }
 override fun onRevoke(){shutdown();super.onRevoke()}
 override fun onDestroy(){destroyed=true;if(cleanupDone)dispatcher.close()else shutdown();scope.cancel();super.onDestroy()}
}
