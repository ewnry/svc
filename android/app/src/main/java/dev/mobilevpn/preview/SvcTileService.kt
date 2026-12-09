package dev.mobilevpn.preview

import android.service.quicksettings.*
import android.content.Intent
import android.app.PendingIntent

class SvcTileService:TileService(){
 override fun onStartListening(){super.onStartListening();render()}
 private fun render(){qsTile?.apply{label="SVC";state=if(VpnControl.active())Tile.STATE_ACTIVE else Tile.STATE_INACTIVE;subtitle=L10n.text(when(VpnStatus.state.value){"connected"->"Подключено";"connecting"->"Подключение…";"stopping"->"Отключение…";else->"Отключено"});updateTile()}}
 override fun onClick(){super.onClick()
  val action={
   if(VpnControl.active())VpnControl.stop(this)
   else if(UiStore(this,restoreProfiles=false).needsVpnPermission&&android.net.VpnService.prepare(this)!=null){
    val open=PendingIntent.getActivity(this,5,Intent(this,MainActivity::class.java).setAction(VpnControl.CONNECT_UI).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    if(android.os.Build.VERSION.SDK_INT>=34)startActivityAndCollapse(open)else @Suppress("DEPRECATION") startActivityAndCollapse(Intent(this,MainActivity::class.java).setAction(VpnControl.CONNECT_UI).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP))
   }else VpnControl.start(this)
   render()
  }
  if(isLocked)unlockAndRun(action)else action()
 }
}
