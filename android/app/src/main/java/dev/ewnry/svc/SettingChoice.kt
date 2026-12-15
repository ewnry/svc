package dev.ewnry.svc

import androidx.compose.runtime.*

@Composable fun SettingChoice(title:String,options:List<Pair<String,String>>,selected:String,icon:androidx.compose.ui.graphics.vector.ImageVector?=null,onChoose:(String)->Unit){
 val value=options.firstOrNull{it.first==selected}?.second?:selected
 if(LocalLook.current.hyper){HyperDropdownChoice(title,value,options,selected,icon!=null,onChoose);return}
 if(LocalLook.current.glass){GChoice(title,value,options,selected,onChoose,icon);return}
 if(LocalMaterialUi.current.choices=="dropdown"){MaterialDropdownChoice(title,options,selected,onChoose,icon);return}
 var open by remember{mutableStateOf(false)}
 SettingRow(title,icon=icon,value=value,onClick={open=true})
 if(open)AppDialog(title,{open=false}){options.forEach{(key,label)->ChoiceRow(label,selected==key,{onChoose(key);open=false})}}
}
