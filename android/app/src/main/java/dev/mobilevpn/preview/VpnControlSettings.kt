package dev.mobilevpn.preview

import android.app.StatusBarManager
import android.content.ComponentName
import android.graphics.drawable.Icon
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext

@Composable fun VpnControlSettings(store:UiStore){
 val context=LocalContext.current
 var notifications by remember{mutableStateOf(store.appContext.getSharedPreferences("ui-preview",0).getBoolean("controlNotification",true))}
 var status by remember{mutableStateOf("")}
 val permission=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){granted->if(granted)VpnControl.showNotification(context,VpnStatus.state.value)else status="Разрешите уведомления в настройках Android."}
 Panel{
  SettingRow("Плитка SVC в шторке",onClick={context.getSystemService(StatusBarManager::class.java).requestAddTileService(ComponentName(context,SvcTileService::class.java),"SVC",Icon.createWithResource(context,R.drawable.ic_svc_tile),context.mainExecutor){code->status=when(code){StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED,StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED->"Плитка SVC добавлена";else->"Плитку можно добавить через редактирование шторки"}}})
  Sep()
  SettingRow("Управление из уведомления",subtitle="Кнопка подключения доступна и после отключения VPN",trailing={if(LocalLook.current.glass)GSwitch(notifications,{value->notifications=value;store.toggle("controlNotification",value);if(value)permission.launch(android.Manifest.permission.POST_NOTIFICATIONS);VpnControl.showNotification(context,VpnStatus.state.value)})else AppSwitch(notifications){value->notifications=value;store.toggle("controlNotification",value);if(value)permission.launch(android.Manifest.permission.POST_NOTIFICATIONS);VpnControl.showNotification(context,VpnStatus.state.value)}})
  Sep();SettingRow("Разрешить уведомления",onClick={permission.launch(android.Manifest.permission.POST_NOTIFICATIONS)})
 }
 if(status.isNotBlank())Txt(status,size=13,secondary=true,maxLines=3)
}
