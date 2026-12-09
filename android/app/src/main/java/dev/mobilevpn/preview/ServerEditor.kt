package dev.mobilevpn.preview

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.*
import org.json.JSONObject

@Composable fun ServerRenameDialog(server:Server,store:UiStore,dismiss:()->Unit){
 var name by remember(server.id){mutableStateOf(server.name)}
 var error by remember{mutableStateOf(false)}
 AppDialog("Переименовать",dismiss){
  AppField(name,{name=it;error=false},"Название сервера")
  if(error)Txt("Не удалось сохранить название",size=13,color=MaterialTheme.colorScheme.error)
  Action("Сохранить",Modifier.fillMaxWidth(),name.isNotBlank()&&name.length<=180){runCatching{store.editServer(server,name)}.onSuccess{dismiss()}.onFailure{error=true}}
 }
}
@Composable fun ServerJsonEditor(server:Server,store:UiStore,dismiss:()->Unit){
 val initial=remember(server.id){runCatching{JSONObject(ProfileRepository.config(server.id)?:"{}").toString(2)}.getOrDefault("{}")}
 var text by remember(server.id){mutableStateOf(initial)}
 var error by remember{mutableStateOf<String?>(null)}
 var discard by remember{mutableStateOf(false)}
 fun leave(){if(text!=initial)discard=true else dismiss()}
 BackHandler{leave()}
 Column(Modifier.fillMaxSize().imePadding()){
  PageHeader("JSON",back={leave()},actions={SmallButton(Icons.Outlined.Save,"Сохранить"){
   runCatching{store.editServer(server,server.name,text)}.onSuccess{dismiss()}.onFailure{error="Не удалось сохранить JSON. Проверьте структуру профиля и outbounds."}
  }})
  Txt(server.name,Modifier.padding(horizontal=20.dp,vertical=8.dp),size=13,secondary=true,maxLines=2)
  error?.let{Txt(it,Modifier.padding(horizontal=20.dp,vertical=8.dp),size=13,color=MaterialTheme.colorScheme.error,maxLines=4)}
  Panel(Modifier.padding(horizontal=20.dp).padding(bottom=20.dp).weight(1f)){
   BasicTextField(text,{if(it.toByteArray().size<=1024*1024){text=it;error=null}},Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),textStyle=TextStyle(color=MaterialTheme.colorScheme.onSurface,fontFamily=FontFamily.Monospace,fontSize=13.sp,lineHeight=19.sp),cursorBrush=SolidColor(MaterialTheme.colorScheme.primary))
  }
 }
 if(discard)RpcAlert(title="Выйти без сохранения?",message="Изменения JSON будут потеряны.",confirmLabel="Выйти",destructive=true,onDismiss={discard=false},onConfirm={discard=false;dismiss()})
}
