package dev.ewnry.svc

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.material3.MaterialTheme

@Composable internal fun EditSubscriptionForm(store:UiStore,original:String,dismiss:()->Unit){
 val runtime=LocalVpnRuntime.current
 val existing=remember(original){runCatching{SecureLinks.load(store.appContext,original)}.getOrNull()}
 var name by remember(original){mutableStateOf(original)}
 var url by remember(original){mutableStateOf(existing.orEmpty())}
 var error by remember{mutableStateOf("")}
 RpcSheet("Изменить подписку",dismiss){
  AppField(name,{name=it;error=""},"Название")
  if(existing!=null)AppField(url,{url=it;error=""},"Ссылка на подписку",secret=true)
  if(error.isNotBlank())Txt(error,color=MaterialTheme.colorScheme.error,maxLines=3)
  Action("Сохранить",Modifier.fillMaxWidth(),runtime.refreshing==null&&runtime.checking.isEmpty()&&!runtime.batchRunning){
   runCatching{store.editSubscription(original,name,if(existing!=null)url else null)}.onSuccess{dismiss()}.onFailure{error=when(it){is IllegalArgumentException->it.message.orEmpty();else->"Не удалось сохранить подписку"}}
  }
 }
}

@Composable internal fun SubscriptionActions(store:UiStore,name:String?,close:()->Unit,removed:(String)->Unit={}){
 val runtime=LocalVpnRuntime.current
 var editing by androidx.compose.runtime.remember{androidx.compose.runtime.mutableStateOf<String?>(null)}
 var deleting by androidx.compose.runtime.remember{androidx.compose.runtime.mutableStateOf<String?>(null)}
 name?.let{n->AppDialog(n,close){
  if(SecureLinks.load(store.appContext,n)!=null)SettingRow("Обновить подписку",onClick={close();runtime.refresh(n)})
  SettingRow("Изменить подписку",onClick={close();editing=n})
  SettingRow("Удалить подписку",onClick={close();deleting=n})
 }}
 editing?.let{n->EditSubscriptionForm(store,n){editing=null}}
 deleting?.let{n->RpcAlert(title="Удалить подписку?",message="Серверы и ссылка этой подписки будут удалены.",confirmLabel="Удалить",destructive=true,onDismiss={deleting=null},onConfirm={deleting=null;store.deleteSubscription(n);removed(n)})}
}
