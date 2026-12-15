package dev.ewnry.svc

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

// Stable editor layout: changing a preview's row/card style must not reflow the editor itself.
@Composable internal fun MaterialSettingsGroup(title:String,content:@Composable ColumnScope.()->Unit){
 Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(8.dp)){
  LocalizedText(title,Modifier.padding(horizontal=4.dp),style=MaterialTheme.typography.titleSmall,color=MaterialTheme.colorScheme.primary)
  Surface(shape=RoundedCornerShape(20.dp),color=MaterialTheme.colorScheme.surfaceContainerLow){Column(Modifier.fillMaxWidth(),content=content)}
 }
}
@Composable internal fun MaterialEditorDivider(){HorizontalDivider(Modifier.padding(horizontal=16.dp),color=MaterialTheme.colorScheme.outlineVariant.copy(alpha=.45f))}

@Composable internal fun MaterialEditorRow(title:String,detail:String?=null,icon:androidx.compose.ui.graphics.vector.ImageVector?=null,onClick:(()->Unit)?=null,trailing:(@Composable ()->Unit)?=null){
 ListItem(
  headlineContent={LocalizedText(title,style=MaterialTheme.typography.bodyLarge,maxLines=2,overflow=TextOverflow.Ellipsis)},
  supportingContent=detail?.let{{LocalizedText(it,style=MaterialTheme.typography.bodyMedium,maxLines=3,overflow=TextOverflow.Ellipsis)}},
  leadingContent=icon?.let{{Icon(it,null,tint=MaterialTheme.colorScheme.onSurfaceVariant)}},
  trailingContent=trailing?:onClick?.let{{Icon(Icons.Outlined.ChevronRight,null,tint=MaterialTheme.colorScheme.onSurfaceVariant)}},
  colors=ListItemDefaults.colors(containerColor=Color.Transparent),
  modifier=Modifier.fillMaxWidth().then(if(onClick!=null)Modifier.clickable(role=Role.Button,onClick=onClick)else Modifier)
 )
}

@Composable internal fun MaterialEditorChoice(title:String,options:List<Pair<String,String>>,selected:String,onChoose:(String)->Unit){
 var open by remember{mutableStateOf(false)}
 Box{
  MaterialEditorRow(title,options.firstOrNull{it.first==selected}?.second?:selected,onClick={open=true},trailing={Icon(Icons.Outlined.ExpandMore,null,tint=MaterialTheme.colorScheme.onSurfaceVariant)})
  DropdownMenu(open,{open=false},Modifier.widthIn(min=240.dp,max=340.dp).heightIn(max=420.dp)){
   options.forEach{(key,label)->DropdownMenuItem(text={LocalizedText(label,maxLines=2)},onClick={onChoose(key);open=false},trailingIcon=if(key==selected){{Icon(Icons.Outlined.Check,null)}}else null)}
  }
 }
}

@Composable internal fun MaterialAppearanceSettings(store:UiStore,open:(String)->Unit){
 var colorPrompt by remember{mutableStateOf(false)}
 var hex by remember{mutableStateOf(store.accent.takeIf{it!="system"}?:"#6750A4")}
 Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(24.dp)){
  Column(verticalArrangement=Arrangement.spacedBy(12.dp)){
   LocalizedText("Дизайн приложения",style=MaterialTheme.typography.titleMedium)
   Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(12.dp)){
    DesignTile("Material",false,store.design=="material",Modifier.weight(1f)){store.text("design","material")}
    DesignTile("Glassy",true,store.design=="glassy",Modifier.weight(1f)){store.text("design","glassy")}
   }
   Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(12.dp)){
    DesignTile("Nothing",false,store.design=="nothing",Modifier.weight(1f)){store.text("design","nothing")}
    DesignTile("HyperOS",false,store.design=="hyperos",Modifier.weight(1f)){store.text("design","hyperos")}
   }
  }
  Column(verticalArrangement=Arrangement.spacedBy(10.dp)){
   LocalizedText("Цветовая тема",Modifier.padding(horizontal=4.dp),style=MaterialTheme.typography.titleSmall,color=MaterialTheme.colorScheme.primary)
   SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()){
    listOf("system" to "Система","light" to "Светлая","dark" to "Тёмная").forEachIndexed{i,(key,label)->
     SegmentedButton(selected=store.theme==key,onClick={store.text("theme",key)},shape=SegmentedButtonDefaults.itemShape(i,3)){LocalizedText(label,style=MaterialTheme.typography.labelLarge,maxLines=1)}
    }
   }
  }
  MaterialSettingsGroup("Интерфейс"){
   MaterialEditorRow("Стиль Material 3","Общий вид и панель навигации",Icons.Outlined.Tune,{open("material-elements")})
   MaterialEditorDivider()
   MaterialEditorRow("Шрифт",if(LocalMaterialUi.current.typography=="standard")"Системный"else appFontLabel(store),Icons.Outlined.TextFields,{open("fonts")})
   MaterialEditorDivider()
   MaterialEditorRow("Главный экран",icon=Icons.Outlined.Home,onClick={open("home-style")})
  }
  MaterialSettingsGroup("Акцентный цвет"){
   MaterialEditorRow("Цвет системы","Из обоев устройства",Icons.Outlined.Palette,trailing={Switch(store.accent=="system",{store.text("accent",if(it)"system"else"#6750A4")})})
   Row(Modifier.fillMaxWidth().padding(horizontal=12.dp,vertical=8.dp),horizontalArrangement=Arrangement.SpaceEvenly){
    listOf("#6750A4","#0061A4","#386A20","#984061","#8C5000").forEach{value->
     Box(Modifier.size(48.dp).selectable(selected=store.accent.equals(value,true),role=Role.RadioButton,onClick={store.text("accent",value)}),contentAlignment=Alignment.Center){
      Box(Modifier.size(32.dp).background(Color(android.graphics.Color.parseColor(value)),CircleShape),contentAlignment=Alignment.Center){if(store.accent.equals(value,true))Icon(Icons.Outlined.Check,null,Modifier.size(20.dp),tint=Color.White)}
     }
    }
   }
   MaterialEditorDivider()
   MaterialEditorRow("Свой цвет",store.accent.takeIf{it!="system"}?:"HEX · #RRGGBB",onClick={hex=store.accent.takeIf{it!="system"}?:"#6750A4";colorPrompt=true})
  }
  MaterialSettingsGroup("Доступность"){
   MaterialEditorRow("Меньше движения","Отключает перемещения и пружинные эффекты",trailing={Switch(store.reduceMotion,{store.toggle("motion",it)})})
  }
 }
 if(colorPrompt)AlertDialog(
  onDismissRequest={colorPrompt=false},
  title={LocalizedText("Свой цвет")},
  text={OutlinedTextField(hex,{hex=it},Modifier.fillMaxWidth(),label={LocalizedText("HEX")},placeholder={LocalizedText("#6750A4")},singleLine=true,isError=hex.isNotBlank()&&!Regex("#[0-9A-Fa-f]{6}").matches(hex))},
  confirmButton={TextButton(onClick={store.text("accent",hex);colorPrompt=false},enabled=Regex("#[0-9A-Fa-f]{6}").matches(hex)){LocalizedText("Применить")}},
  dismissButton={TextButton(onClick={colorPrompt=false}){LocalizedText("Отмена")}}
 )
}
