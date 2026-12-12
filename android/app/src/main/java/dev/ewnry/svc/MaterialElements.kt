package dev.ewnry.svc

import androidx.compose.foundation.*
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

internal data class MaterialUi(
 val navigation:String="pill",val rows:String="grouped",val cards:String="rounded",
 val fields:String="outlined",val buttons:String="filled",val choices:String="dialog",
 val header:String="large",val typography:String="custom"
){
 companion object{
  fun read(store:UiStore):MaterialUi{
   fun read(key:String,default:String,values:List<String>)=store.preference("md3:$key",default).takeIf{it in values}?:default
   return MaterialUi(read("navigation","pill",listOf("standard","compact","pill")),read("rows","grouped",listOf("standard","grouped")),
    read("cards","rounded",listOf("filled","outlined","elevated","rounded")),read("fields","outlined",listOf("outlined","filled")),
    read("buttons","filled",listOf("filled","tonal","outlined")),read("choices","dialog",listOf("dropdown","dialog")),
    read("header","large",listOf("standard","large")),read("typography","custom",listOf("standard","custom")))
  }
 }
}
internal val LocalMaterialUi=staticCompositionLocalOf{MaterialUi()}

@Composable internal fun StandardMaterialNavigation(selected:Int,onSelect:(Int)->Unit,preview:Boolean=false){
 val sdp=LocalVpnRemote.current?.storeProduct()=="SDP"
 val names=listOf("Подключение",if(sdp)"Стратегии"else"Серверы","Настройки")
 val icons=listOf(Icons.Outlined.PowerSettingsNew,Icons.Outlined.Dns,Icons.Outlined.Settings)
 if(LocalMaterialUi.current.navigation=="compact"){
  ShortNavigationBar(windowInsets=if(preview)WindowInsets(0,0,0,0)else ShortNavigationBarDefaults.windowInsets){
   names.forEachIndexed{i,name->ShortNavigationBarItem(selected=selected==i,onClick={onSelect(i)},icon={Icon(icons[i],null)},label={LocalizedText(name,maxLines=1,overflow=TextOverflow.Ellipsis)})}
  }
 }else NavigationBar(windowInsets=if(preview)WindowInsets(0,0,0,0)else NavigationBarDefaults.windowInsets){names.forEachIndexed{i,name->NavigationBarItem(selected=selected==i,onClick={onSelect(i)},icon={Icon(icons[i],null)},label={LocalizedText(name,maxLines=1,overflow=TextOverflow.Ellipsis)},alwaysShowLabel=true)}}
}

@Composable internal fun MaterialPanel(modifier:Modifier=Modifier,content:@Composable ColumnScope.()->Unit){
 when(LocalMaterialUi.current.cards){
  "outlined"->OutlinedCard(modifier.fillMaxWidth(),content=content)
  "elevated"->ElevatedCard(modifier.fillMaxWidth(),content=content)
  "filled"->Card(modifier.fillMaxWidth(),content=content)
  else->Card(modifier.fillMaxWidth(),shape=RoundedCornerShape(28.dp),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surfaceContainerLow),content=content)
 }
}

@Composable internal fun MaterialSettingRow(title:String,subtitle:String?,icon:ImageVector?,value:String?,onClick:(()->Unit)?,trailing:(@Composable ()->Unit)?){
 ListItem(
  headlineContent={LocalizedText(title,maxLines=3,overflow=TextOverflow.Ellipsis)},
  supportingContent=subtitle?.let{{LocalizedText(it,maxLines=4,overflow=TextOverflow.Ellipsis)}},
  leadingContent=icon?.let{{Icon(it,null)}},
  trailingContent=if(trailing!=null)trailing else if(value!=null||onClick!=null){{Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
   if(value!=null)LocalizedText(value,Modifier.widthIn(max=140.dp),style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onSurfaceVariant,maxLines=2,overflow=TextOverflow.Ellipsis)
   if(onClick!=null)Icon(Icons.Outlined.ChevronRight,null,Modifier.size(24.dp))
  }}}else null,
  modifier=Modifier.fillMaxWidth().then(if(onClick!=null)Modifier.clickable(role=Role.Button,onClick=onClick)else Modifier),
  colors=ListItemDefaults.colors(containerColor=Color.Transparent)
 )
}

@Composable internal fun MaterialInputField(value:String,onChange:(String)->Unit,label:String,placeholder:String,secret:Boolean=false){
 if(LocalMaterialUi.current.fields=="filled")TextField(value,onChange,Modifier.fillMaxWidth(),label={LocalizedText(label)},placeholder={LocalizedText(placeholder)},singleLine=true,visualTransformation=if(secret)androidx.compose.ui.text.input.PasswordVisualTransformation()else androidx.compose.ui.text.input.VisualTransformation.None)
 else OutlinedTextField(value,onChange,Modifier.fillMaxWidth(),label={LocalizedText(label)},placeholder={LocalizedText(placeholder)},singleLine=true,visualTransformation=if(secret)androidx.compose.ui.text.input.PasswordVisualTransformation()else androidx.compose.ui.text.input.VisualTransformation.None)
}

@Composable internal fun MaterialAction(label:String,modifier:Modifier,enabled:Boolean,onClick:()->Unit){
 when(LocalMaterialUi.current.buttons){
  "tonal"->FilledTonalButton(onClick,modifier,enabled=enabled){LocalizedText(label)}
  "outlined"->OutlinedButton(onClick,modifier,enabled=enabled){LocalizedText(label)}
  else->Button(onClick,modifier,enabled=enabled){LocalizedText(label)}
 }
}

@Composable internal fun MaterialDropdownChoice(title:String,options:List<Pair<String,String>>,selected:String,onChoose:(String)->Unit,icon:androidx.compose.ui.graphics.vector.ImageVector?=null){
 var expanded by remember{mutableStateOf(false)}
 Box{
  SettingRow(title,icon=icon,value=options.firstOrNull{it.first==selected}?.second?:selected,onClick={expanded=true})
  DropdownMenu(expanded,onDismissRequest={expanded=false},modifier=Modifier.heightIn(max=400.dp)){
   options.forEach{(key,label)->DropdownMenuItem(text={OptionTitle(label)},onClick={onChoose(key);expanded=false},leadingIcon=if(key==selected){{Icon(Icons.Outlined.Check,null)}}else null)}
  }
 }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable internal fun MaterialPageHeader(title:String,subtitle:String?,back:(()->Unit)?,actions:@Composable RowScope.()->Unit){
 Column{
  TopAppBar(title={LocalizedText(title,maxLines=1,overflow=TextOverflow.Ellipsis)},navigationIcon={if(back!=null)IconButton(back){Icon(Icons.AutoMirrored.Outlined.ArrowBack,L10n.text("Назад"))}},actions=actions,windowInsets=WindowInsets(0,0,0,0))
  if(subtitle!=null)LocalizedText(subtitle,Modifier.padding(horizontal=16.dp).padding(bottom=12.dp),style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)
 }
}

@Composable internal fun MaterialElementSettings(store:UiStore,open:(String)->Unit={}){
 val ui=LocalMaterialUi.current
 fun set(key:String,value:String){store.text("md3:$key",value)}
 fun preset(standard:Boolean){
  val values=if(standard)mapOf("navigation" to "compact","rows" to "standard","cards" to "filled","fields" to "outlined","buttons" to "filled","choices" to "dropdown","header" to "standard","typography" to "standard")
   else mapOf("navigation" to "pill","rows" to "grouped","cards" to "rounded","fields" to "filled","buttons" to "tonal","choices" to "dropdown","header" to "large","typography" to "custom")
  values.forEach{(key,value)->set(key,value)}
 }
 Column(verticalArrangement=Arrangement.spacedBy(16.dp)){
  LocalizedText("Выберите общий стиль. Панель навигации и шрифт можно изменить отдельно.",style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)
  SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()){
   listOf("Стандартный","Современный").forEachIndexed{i,label->
    val base=ui.copy(navigation="compact",typography="standard")
    val isStandard=base==MaterialUi("compact","standard","filled","outlined","filled","dropdown","standard","standard")
    val isModern=base==MaterialUi("compact","grouped","rounded","filled","tonal","dropdown","large","standard")
    SegmentedButton(selected=if(i==0)isStandard else isModern,onClick={preset(i==0)},shape=SegmentedButtonDefaults.itemShape(i,2)){LocalizedText(label,style=MaterialTheme.typography.labelLarge,maxLines=1)}
   }
  }
  MaterialSettingsGroup("Основное"){
   MaterialEditorChoice("Панель навигации",listOf("compact" to "Компактная","standard" to "Классическая","pill" to "Плавающая пилюля"),ui.navigation){set("navigation",it)}
   MaterialEditorDivider()
   MaterialEditorRow("Шрифт",if(ui.typography=="standard")"Системный"else appFontLabel(store),onClick={open("fonts")})
  }
  var details by remember{mutableStateOf(false)}
  Column(Modifier.fillMaxWidth()){
   MaterialEditorRow("Дополнительно","Форма элементов и поведение меню",onClick={details=!details},trailing={Icon(if(details)Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,null)})
   AnimatedVisibility(details,enter=if(LocalLook.current.reduced)fadeIn(tween(0))else expandVertically(tween(220))+fadeIn(tween(160)),exit=if(LocalLook.current.reduced)fadeOut(tween(0))else shrinkVertically(tween(180))+fadeOut(tween(100))){
    Column(verticalArrangement=Arrangement.spacedBy(16.dp)){
     MaterialSettingsGroup("Списки и карточки"){
      MaterialEditorChoice("Строки настроек",listOf("standard" to "Стандартные","grouped" to "Сгруппированные"),ui.rows){set("rows",it)}
      MaterialEditorDivider()
      MaterialEditorChoice("Карточки",listOf("filled" to "Заполненные","outlined" to "С обводкой","elevated" to "Приподнятые","rounded" to "Крупное скругление"),ui.cards){set("cards",it)}
     }
     MaterialSettingsGroup("Элементы управления"){
      MaterialEditorChoice("Поля ввода",listOf("outlined" to "С обводкой","filled" to "С заливкой"),ui.fields){set("fields",it)}
      MaterialEditorDivider()
      MaterialEditorChoice("Основные кнопки",listOf("filled" to "Заполненные","tonal" to "Тональные","outlined" to "С обводкой"),ui.buttons){set("buttons",it)}
      MaterialEditorDivider()
      MaterialEditorChoice("Выбор значения",listOf("dropdown" to "Выпадающее меню","dialog" to "Диалог"),ui.choices){set("choices",it)}
     }
     MaterialSettingsGroup("Текст"){
      MaterialEditorChoice("Заголовки страниц",listOf("standard" to "Компактные","large" to "Крупные заголовки"),ui.header){set("header",it)}
      MaterialEditorDivider()
      MaterialEditorChoice("Шрифт интерфейса",listOf("standard" to "Системный","custom" to "Выбранный шрифт"),ui.typography){set("typography",it)}
     }
    }
   }
  }
  LocalizedText("Предпросмотр",style=MaterialTheme.typography.titleMedium)
  var sample by remember{mutableStateOf("SVC")};var enabled by remember{mutableStateOf(true)}
  Panel{
   SettingRow("Подключение",subtitle="Пример строки настройки",icon=Icons.Outlined.Wifi,trailing={Switch(enabled,{enabled=it})})
   Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
    MaterialInputField(sample,{sample=it},"Название","SVC")
    MaterialAction("Пример кнопки",Modifier.fillMaxWidth(),true,{})
   }
  }
  // Inset-free preview: changing its selected item never navigates the real app.
  var selected by remember{mutableIntStateOf(0)}
  Surface(shape=MaterialTheme.shapes.large,color=MaterialTheme.colorScheme.surfaceContainer){
   CompositionLocalProvider(LocalRpcLook provides LocalRpcLook.current.copy(reduceMotion=true)){
    if(ui.navigation!="pill")StandardMaterialNavigation(selected,{selected=it},preview=true)else SvcMaterialDock(selected){selected=it}
   }
  }
 }
}
