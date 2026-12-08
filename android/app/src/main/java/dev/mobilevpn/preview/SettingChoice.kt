package dev.mobilevpn.preview

import androidx.compose.runtime.*

@Composable fun SettingChoice(title:String,options:List<Pair<String,String>>,selected:String,onChoose:(String)->Unit){
 val value=options.firstOrNull{it.first==selected}?.second?:selected
 if(LocalLook.current.glass){GChoice(title,value,options,selected,onChoose);return}
 var open by remember{mutableStateOf(false)}
 SettingRow(title,value=value,onClick={open=true})
 if(open)AppDialog(title,{open=false}){options.forEach{(key,label)->ChoiceRow(label,selected==key,{onChoose(key);open=false})}}
}
