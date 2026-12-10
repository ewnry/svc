package dev.mobilevpn.preview

import android.app.*
import android.content.*
import androidx.core.app.NotificationCompat

object VpnControl{
 const val START="dev.mobilevpn.preview.START"
 const val STOP="dev.mobilevpn.preview.STOP"
 const val CHECK="dev.mobilevpn.preview.CHECK"
 const val SWITCH="dev.mobilevpn.preview.SWITCH"
 fun switchServer(context:Context,id:String){context.startService(Intent(context,SvcVpnService::class.java).setAction(SWITCH).putExtra("server",id))}
 const val CONNECT_UI="dev.mobilevpn.preview.CONNECT_UI"
 fun active()=VpnStatus.state.value in listOf("connecting","connected","stopping")
 fun stop(context:Context){context.startService(Intent(context,SvcVpnService::class.java).setAction(STOP))}
 fun start(context:Context,server:String?=null){context.startForegroundService(Intent(context,SvcVpnService::class.java).setAction(START).apply{server?.let{putExtra("server",it)}})}
 fun refreshTile(context:Context){android.service.quicksettings.TileService.requestListeningState(context,ComponentName(context,SvcTileService::class.java))}
 fun notification(context:Context,state:String):android.app.Notification{
  val dpi=context.getSharedPreferences("ui-preview",0).getString("product","SVC")=="SDP"
  val tgws=dpi&&context.getSharedPreferences("ui-preview",0).getString("dpiStrategy","")=="tgws"
  val active=state in listOf("connecting","connected","stopping")
  val open=PendingIntent.getActivity(context,0,Intent(context,MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
  val action=if(active)PendingIntent.getService(context,1,Intent(context,SvcVpnService::class.java).setAction(STOP),PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
   else PendingIntent.getForegroundService(context,2,Intent(context,SvcVpnService::class.java).setAction(START),PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
  val text=when(state){"connecting"->"Подключение…";"connected"->if(dpi)"DPI включён"else"VPN подключён";"stopping"->"Отключение…";"error"->"Не удалось подключиться";else->if(dpi)"DPI отключён"else"VPN отключён"}
  val detail=if(state=="connected")when{
   tgws->"Прокси для Telegram запущен"
   NetworkAccess.blocked.value->"Android ограничил доступ к сети"
   !NetworkAccess.available.value->"Ожидание сети…"
   else->when(val delay=VpnStatus.latency.value){null->"Проверка соединения…";-1L->"Нет ответа через VPN";else->if(dpi)"$delay мс · проверка соединения"else"$delay мс · через VPN"}
  }else if(VpnStatus.blocking.value)"Сеть заблокирована до подключения VPN"else text
  val title=if(active)VpnStatus.serverName.value.ifBlank{"SVC"}else "SVC"
  val b=NotificationCompat.Builder(context,"vpn").setSmallIcon(R.drawable.ic_svc_tile).setContentTitle(L10n.text(title)).setContentText(L10n.text(detail)).setSubText(if(dpi)"SDP"else"SVC").setContentIntent(open).setOngoing(active||VpnStatus.blocking.value).setOnlyAlertOnce(true).setCategory(NotificationCompat.CATEGORY_SERVICE).setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
  if(state=="connected")b.setWhen(System.currentTimeMillis()-(android.os.SystemClock.elapsedRealtime()-VpnStatus.started.value)).setUsesChronometer(true)
  if(state!="stopping")b.addAction(0,L10n.text(if(active)"Отключить"else"Подключить"),action)
  if(VpnStatus.blocking.value&&!active)b.addAction(0,L10n.text("Отключить защиту"),PendingIntent.getService(context,4,Intent(context,SvcVpnService::class.java).setAction(STOP),PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
  if(state=="connected")b.addAction(0,L10n.text("Проверить"),PendingIntent.getService(context,3,Intent(context,SvcVpnService::class.java).setAction(CHECK),PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
  return b.build()
 }
 fun showNotification(context:Context,state:String){
  val manager=context.getSystemService(NotificationManager::class.java)
  manager.createNotificationChannel(NotificationChannel("vpn",L10n.text("Управление VPN"),NotificationManager.IMPORTANCE_LOW))
  if(!active()&&!VpnStatus.blocking.value&&!context.getSharedPreferences("ui-preview",0).getBoolean("controlNotification",true)){manager.cancel(1);return}
  if(androidx.core.app.NotificationManagerCompat.from(context).areNotificationsEnabled())manager.notify(1,notification(context,state))
 }
}
object VpnLaunchRequest{val requests=kotlinx.coroutines.flow.MutableStateFlow(0);fun connect(){requests.value++}}
