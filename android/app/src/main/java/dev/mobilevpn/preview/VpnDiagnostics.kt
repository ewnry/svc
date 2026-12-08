package dev.mobilevpn.preview

import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.*

@Composable fun VpnDiagnostics(store:UiStore){
 val runtime=LocalVpnRuntime.current
 val available by NetworkAccess.available.collectAsState()
 val blocked by NetworkAccess.blocked.collectAsState()
 val latency by VpnStatus.latency.collectAsState()
 val name by VpnStatus.serverName.collectAsState()
 Panel{
  SettingRow("Доступ к сети",value=when{blocked->"Запрещён Android";available->"Есть";else->"Нет сети"})
  Sep();SettingRow("VPN",value=when(runtime.state){"connected"->"Подключён";"connecting"->"Подключение";"stopping"->"Отключение";else->"Отключён"})
  if(runtime.state=="connected"){Sep();SettingRow("Сервер",value=name);Sep();SettingRow("Ответ через VPN",value=latency?.let{if(it<0)"Нет ответа"else"$it мс"}?:"Проверяется")}
 }
 Action(if(store.selected in runtime.checking)"Остановить проверку"else"Проверить выбранный сервер",Modifier.fillMaxWidth()){runtime.ping(store.selected)}
 runtime.reports[store.selected]?.let{Txt(it,size=13,maxLines=30)}
 runtime.failures[store.selected]?.let{Txt(it,size=13,maxLines=4)}
 val context=androidx.compose.ui.platform.LocalContext.current
 val last=remember{context.getSharedPreferences("vpn-diagnostics",0).getString("last-start-error",null)}
 if(!last.isNullOrBlank()){GroupCaption("ПОСЛЕДНЯЯ ОШИБКА");Txt(last,size=12,secondary=true,maxLines=10)}
}
