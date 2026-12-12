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
