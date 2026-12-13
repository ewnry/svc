package dev.ewnry.svc

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.*
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider

@Composable fun AppUpdateUi(){
 val context=LocalContext.current
 val info by AppUpdates.info.collectAsState();val prompt by AppUpdates.prompt.collectAsState();val progress by AppUpdates.progress.collectAsState();val ready by AppUpdates.ready.collectAsState();val error by AppUpdates.error.collectAsState();val message by AppUpdates.message.collectAsState()
 var handled by rememberSaveable(ready?.absolutePath){mutableStateOf(false)}
 fun install(){
  val file=AppUpdates.ready.value?:return
  runCatching{
   val uri=FileProvider.getUriForFile(context,context.packageName+".updates",file)
   context.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri,"application/vnd.android.package-archive").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
  }.onFailure{AppUpdates.error.value="Не удалось открыть установку. Попробуйте ещё раз.";handled=false}
 }
 val permission=rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()){
  if(context.packageManager.canRequestPackageInstalls())install()
  else{handled=false;AppUpdates.error.value="Разрешите SVC устанавливать обновления в настройках Android."}
 }
 fun requestInstall(){
  handled=true
  if(context.packageManager.canRequestPackageInstalls())install()
  else runCatching{permission.launch(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:${context.packageName}")))}.onFailure{handled=false;AppUpdates.error.value="Откройте настройки Android и разрешите установку из SVC."}
 }
 LaunchedEffect(Unit){AppUpdates.check(context)}
 val lifecycle=androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
 DisposableEffect(lifecycle,context){
  val observer=androidx.lifecycle.LifecycleEventObserver{_,event->if(event==androidx.lifecycle.Lifecycle.Event.ON_RESUME)AppUpdates.check(context)}
  lifecycle.addObserver(observer);onDispose{lifecycle.removeObserver(observer)}
 }
 LaunchedEffect(ready){if(ready!=null&&!handled)requestInstall()}
 if(prompt&&info!=null)RpcAlert("Доступна SVC ${info!!.version}",info!!.localizedChanges().take(5).joinToString("\n• ",prefix="• ").take(650),"Обновить",{AppUpdates.dismiss(context)},{AppUpdates.start(context)},cancelLabel="Позже")
 if(progress!=null)RpcAlert("Загрузка обновления","${progress}%","Загрузка",{AppUpdates.cancel()},{},cancelLabel="Отменить",enabled=false)
 if(error.isNotBlank())RpcAlert("Обновление SVC",error,"Понятно",{AppUpdates.error.value=""},{AppUpdates.error.value=""})
 if(message.isNotBlank())RpcAlert("Обновление SVC",message,"Понятно",{AppUpdates.message.value=""},{AppUpdates.message.value=""})
}

@Composable fun AppUpdateSettings(){
 val context=LocalContext.current
 val info by AppUpdates.info.collectAsState();val checking by AppUpdates.checking.collectAsState();val progress by AppUpdates.progress.collectAsState();val ready by AppUpdates.ready.collectAsState()
 var automatic by remember{mutableStateOf(AppUpdates.auto(context))}
 Panel{
  SettingRow("Версия SVC",value=AppUpdates.installed(context).versionName)
  Sep();SettingRow(if(checking)"Проверяем…"else"Проверить обновления",value=info?.takeIf{it.code>=AppUpdates.installed(context).longVersionCode}?.version,onClick={AppUpdates.check(context,manual=true)})
  Sep();SettingRow("Проверять автоматически",trailing={if(LocalLook.current.glass)GSwitch(automatic,{automatic=it;AppUpdates.setAuto(context,it)})else AppSwitch(automatic){automatic=it;AppUpdates.setAuto(context,it)}})
 }
 if(ready==null&&progress==null&&info?.code?.let{it>AppUpdates.installed(context).longVersionCode}==true)
  Action("Скачать обновление",Modifier.fillMaxWidth()){AppUpdates.start(context)}
 if(ready!=null)Action("Установить скачанное обновление",Modifier.fillMaxWidth()){
  if(context.packageManager.canRequestPackageInstalls()){
   val uri=FileProvider.getUriForFile(context,context.packageName+".updates",ready!!)
   runCatching{context.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri,"application/vnd.android.package-archive").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))}.onFailure{AppUpdates.error.value="Не удалось открыть установку"}
  }else context.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:${context.packageName}")))
 }
 val localNotes=remember{runCatching{org.json.JSONObject(context.assets.open("release-notes.json").bufferedReader().use{it.readText()})}.getOrNull()}
 val localCode=AppUpdates.installed(context).longVersionCode
 val remote=info?.takeIf{it.code>=localCode&&it.localizedChanges().isNotEmpty()}
 if(remote!=null){
  GroupCaption(if(remote.code>localCode)"ДОСТУПНО · ${remote.version}"else "ЧТО НОВОГО · ${remote.version}")
  remote.localizedChanges().forEach{Txt("• $it",size=14,maxLines=8)}
 }else if(localNotes?.optLong("versionCode")==localCode){
  GroupCaption("ЧТО НОВОГО · ${localNotes.getString("versionName")}")
  val changes=localNotes.getJSONArray(if(L10n.english&&localNotes.has("changelogEn"))"changelogEn"else"changelog")
  for(i in 0 until changes.length())Txt("• ${changes.getString(i)}",size=14,maxLines=8)
 }
 LaunchedEffect(Unit){AppUpdates.check(context,refreshNotes=true)}
}
