package dev.mobilevpn.preview

import android.app.*
import android.content.*
import androidx.core.app.NotificationCompat

object VpnControl{
 const val START="dev.mobilevpn.preview.START"
 const val STOP="dev.mobilevpn.preview.STOP"
 const val CONNECT_UI="dev.mobilevpn.preview.CONNECT_UI"
 fun active()=VpnStatus.state.value in listOf("connecting","connected","stopping")
 fun stop(context:Context){context.startService(Intent(context,SvcVpnService::class.java).setAction(STOP))}
 fun start(context:Context,server:String?=null){context.startForegroundService(Intent(context,SvcVpnService::class.java).setAction(START).apply{server?.let{putExtra("server",it)}})}
 fun refreshTile(context:Context){android.service.quicksettings.TileService.requestListeningState(context,ComponentName(context,SvcTileService::class.java))}
 fun notification(context:Context,state:String):android.app.Notification{
  val active=state in listOf("connecting","connected","stopping")
  val open=PendingIntent.getActivity(context,0,Intent(context,MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
  val action=if(active)PendingIntent.getService(context,1,Intent(context,SvcVpnService::class.java).setAction(STOP),PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
   else PendingIntent.getForegroundService(context,2,Intent(context,SvcVpnService::class.java).setAction(START),PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
  val text=when(state){"connecting"->"Подключение…";"connected"->"VPN подключён";"stopping"->"Отключение…";"error"->"Не удалось подключиться";else->"VPN отключён"}
  val b=NotificationCompat.Builder(context,"vpn").setSmallIcon(R.drawable.ic_svc_tile).setContentTitle("SVC").setContentText(text).setContentIntent(open).setOngoing(active).setOnlyAlertOnce(true).setCategory(NotificationCompat.CATEGORY_SERVICE).setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
  if(state=="connected")b.setWhen(System.currentTimeMillis()-(android.os.SystemClock.elapsedRealtime()-VpnStatus.started.value)).setUsesChronometer(true)
  if(state!="stopping")b.addAction(0,if(active)"Отключить"else"Подключить",action)
  return b.build()
 }
 fun showNotification(context:Context,state:String){
  val manager=context.getSystemService(NotificationManager::class.java)
  manager.createNotificationChannel(NotificationChannel("vpn","Управление VPN",NotificationManager.IMPORTANCE_LOW))
  if(!active()&&!context.getSharedPreferences("ui-preview",0).getBoolean("controlNotification",true)){manager.cancel(1);return}
  if(androidx.core.app.NotificationManagerCompat.from(context).areNotificationsEnabled())manager.notify(1,notification(context,state))
 }
}
object VpnLaunchRequest{val requests=kotlinx.coroutines.flow.MutableStateFlow(0);fun connect(){requests.value++}}
