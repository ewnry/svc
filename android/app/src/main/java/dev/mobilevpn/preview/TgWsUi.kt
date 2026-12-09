package dev.mobilevpn.preview

import android.content.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Composable internal fun TgWsActions(){
 val context=LocalContext.current
 val state by VpnStatus.state.collectAsState()
 val name by VpnStatus.serverName.collectAsState()
 var guide by remember{mutableStateOf(false)};var missing by remember{mutableStateOf(false)}
 val ready=state=="connected"&&name=="TG WS"&&!LocalHomePreview.current
 Row(Modifier.fillMaxWidth().padding(horizontal=24.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
  Action("Открыть Telegram",Modifier.weight(1f),ready){try{context.startActivity(Intent(Intent.ACTION_VIEW,TgWsSession.link(context)))}catch(_:ActivityNotFoundException){missing=true}}
  SmallButton(Icons.Outlined.HelpOutline,"Как подключить"){guide=true}
 }
 if(guide)AppDialog("TG WS",{guide=false}){
  TgWsGuide()
  Action("Скопировать ссылку",Modifier.fillMaxWidth()){
   context.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("TG WS",TgWsSession.link(context).toString()));guide=false
  }
 }
 if(missing)AppDialog("Telegram не найден",{missing=false}){Txt("Установите Telegram или добавьте прокси вручную по инструкции.",size=15,maxLines=4)}
}

@Composable internal fun TgWsGuide(){
 Txt("1. Включите TG WS в SDP.\n2. Нажмите «Открыть Telegram».\n3. В Telegram подтвердите «Подключить прокси».",size=15,maxLines=8)
 Txt("Оставьте TG WS включённым, пока пользуетесь прокси. Он работает только на этом телефоне и только для Telegram.",size=13,secondary=true,maxLines=5)
 Txt("Вручную: Telegram → Настройки → Данные и память → Настройки прокси → Добавить прокси → MTProto.",size=13,secondary=true,maxLines=5)
 Txt("Адрес: 127.0.0.1 · Порт: ${TgWsSession.PORT}. Секрет указан в ссылке подключения.",size=13,secondary=true,maxLines=3)
}
