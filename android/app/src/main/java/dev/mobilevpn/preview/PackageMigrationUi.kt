package dev.mobilevpn.preview

import android.content.Intent
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.*

@Composable fun PackageMigrationUi(){
 val context=LocalContext.current
 val prefs=remember{context.getSharedPreferences("package-migration",0)}
 var show by remember{mutableStateOf(PackageMigration.legacyInstalled(context)&&!prefs.getBoolean("complete",false))}
 var busy by remember{mutableStateOf(false)};var error by remember{mutableStateOf("")};val scope=rememberCoroutineScope()
 if(show)RpcAlert(title="Перенести данные SVC?",message=if(busy)"Переносим подписки и настройки…"else error.ifBlank{"На телефоне найдена предыдущая SVC. Перенести подписки, серверы и оформление?"},confirmLabel=if(busy)"Перенос…"else"Перенести",cancelLabel="Позже",enabled=!busy,onDismiss={if(!busy){show=false}},onConfirm={
  busy=true;scope.launch{try{withContext(Dispatchers.IO){PackageMigration.transfer(context)};show=false;(context as? ComponentActivity)?.recreate()}catch(_:Exception){error="Не удалось перенести данные. Обновите старую SVC до версии с поддержкой переноса."}finally{busy=false}}
 })
 var removal by remember{mutableStateOf(PackageMigration.legacyInstalled(context)&&prefs.getBoolean("complete",false)&&!prefs.getBoolean("keepLegacy",false))}
 if(removal)RpcAlert(title="Данные перенесены",message="Подписки и настройки сохранены в новой SVC. Удалить предыдущую версию?",confirmLabel="Удалить старую SVC",cancelLabel="Оставить",onDismiss={removal=false;prefs.edit().putBoolean("keepLegacy",true).apply()},onConfirm={
  removal=false;prefs.edit().putBoolean("keepLegacy",true).apply();context.startActivity(Intent(Intent.ACTION_DELETE,Uri.parse("package:"+PackageMigration.OLD)))
 })
}
