package dev.ewnry.svc

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@Composable private fun MaterialCountryMark(flag:String,modifier:Modifier=Modifier){
 val code=remember(flag){if(flag.length==2&&flag.all{it.isLetter()})flag.lowercase()else{val points=flag.codePoints().toArray();if(points.size==2&&points.all{it in 0x1F1E6..0x1F1FF})points.map{('a'.code+it-0x1F1E6).toChar()}.joinToString("")else null}}
 val context=LocalContext.current
 val resource=remember(code,context){code?.let{context.resources.getIdentifier("flag_$it","drawable",context.packageName)}?:0}
 Box(modifier.size(40.dp).clip(RoundedCornerShape(8.dp)).background(MaterialTheme.colorScheme.surfaceContainerHighest),contentAlignment=Alignment.Center){
  if(resource!=0)Image(painterResource(resource),null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
  else Icon(Icons.Outlined.Public,null,Modifier.size(24.dp),tint=MaterialTheme.colorScheme.onSurfaceVariant)
 }
}

@Composable internal fun MaterialServerListItem(
 server:Server,selected:Boolean,modifier:Modifier=Modifier,leadingModifier:Modifier=Modifier,
 onSelect:()->Unit,checking:Boolean,ping:@Composable ()->Unit,onPing:()->Unit,onMore:()->Unit,
 reorder:Boolean=false,onUp:()->Unit={},onDown:()->Unit={}
){
 val colors=MaterialTheme.colorScheme
 ListItem(
  modifier=modifier.fillMaxWidth().clickable(role=Role.RadioButton,onClick=onSelect).semantics{this.selected=selected},
  colors=ListItemDefaults.colors(containerColor=if(selected)colors.secondaryContainer else colors.surface),
  leadingContent={MaterialCountryMark(server.flag,leadingModifier)},
  headlineContent={LocalizedText(server.name,style=MaterialTheme.typography.bodyLarge,fontWeight=if(selected)FontWeight.Medium else FontWeight.Normal,maxLines=2,overflow=TextOverflow.Ellipsis)},
  supportingContent={LocalizedText(server.protocol,style=MaterialTheme.typography.bodyMedium,color=colors.onSurfaceVariant,maxLines=1,overflow=TextOverflow.Ellipsis)},
  trailingContent={
   Row(verticalAlignment=Alignment.CenterVertically){
    if(reorder){
     IconButton(onUp){Icon(Icons.Outlined.ArrowUpward,L10n.text("Выше ${server.name}"))}
     IconButton(onDown){Icon(Icons.Outlined.ArrowDownward,L10n.text("Ниже ${server.name}"))}
    }else{
     TextButton(onClick=onPing,contentPadding=PaddingValues(horizontal=8.dp),modifier=Modifier.widthIn(min=48.dp).semantics{contentDescription=L10n.text("Проверить ${server.name}")}){
      if(checking)AppActivityIndicator(Modifier.size(18.dp),strokeWidth=2.dp)else ping()
     }
     IconButton(onMore){Icon(Icons.Outlined.MoreVert,L10n.text("Действия ${server.name}"))}
    }
   }
  }
 )
}

@Composable internal fun MaterialHomeServerCard(server:Server,onChoose:()->Unit,onPing:()->Unit,checking:Boolean,label:String="Выбранный сервер",leading:(@Composable ()->Unit)?=null,ping:@Composable ()->Unit){
 Card(onClick=onChoose,modifier=Modifier.fillMaxWidth().padding(horizontal=16.dp).padding(top=8.dp,bottom=8.dp),shape=MaterialTheme.shapes.medium,colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surfaceContainer)){
  LocalizedText(label,Modifier.padding(start=16.dp,end=16.dp,top=12.dp),style=MaterialTheme.typography.labelMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)
  ListItem(
   colors=ListItemDefaults.colors(containerColor=Color.Transparent),
   leadingContent={if(leading!=null)leading()else MaterialCountryMark(server.flag)},
   headlineContent={LocalizedText(server.name,style=MaterialTheme.typography.bodyLarge,fontWeight=FontWeight.Medium,maxLines=2,overflow=TextOverflow.Ellipsis)},
   supportingContent={LocalizedText(server.source,style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onSurfaceVariant,maxLines=1,overflow=TextOverflow.Ellipsis)},
   trailingContent={Row(verticalAlignment=Alignment.CenterVertically){
    TextButton(onPing,contentPadding=PaddingValues(horizontal=8.dp),modifier=Modifier.widthIn(min=48.dp).semantics{contentDescription=L10n.text("Проверить выбранный сервер")}){if(checking)AppActivityIndicator(Modifier.size(18.dp),strokeWidth=2.dp)else ping()}
    Icon(Icons.Outlined.ChevronRight,null,Modifier.size(20.dp))
   }}
  )
 }
}

@Composable internal fun MaterialServersHeader(
 store:UiStore,title:String,folder:Folder?,query:String,onQuery:(String)->Unit,serverCount:Int,
 onSource:()->Unit,onEdit:()->Unit,onNewFolder:()->Unit,reorder:Boolean,sortPicker:Boolean,
 onSort:()->Unit,onSortDismiss:()->Unit,onSortChoose:(String)->Unit,onReorder:()->Unit,
 onProbeSettings:()->Unit,onRefresh:()->Unit,onPing:()->Unit,content:ServerListContent?=null
){
 val runtime=LocalVpnRuntime.current
 Column(Modifier.fillMaxWidth().padding(horizontal=16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
  Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
   TextButton(onClick=onSource,modifier=Modifier.weight(1f),contentPadding=PaddingValues(horizontal=8.dp)){
    LocalizedText(title,Modifier.weight(1f),style=MaterialTheme.typography.titleMedium,maxLines=1,overflow=TextOverflow.Ellipsis)
    Spacer(Modifier.width(4.dp));Icon(Icons.Outlined.ExpandMore,null,Modifier.size(20.dp))
   }
   if(folder!=null)IconButton(onEdit){Icon(Icons.Outlined.Edit,L10n.text("Изменить папку"))}
   Box{
    IconButton(onSort){Icon(if(reorder)Icons.Outlined.Done else Icons.Outlined.Sort,L10n.text(if(reorder)"Завершить порядок"else"Сортировка"))}
    DropdownMenu(sortPicker,onSortDismiss){
     (content?.sortOptions?:listOf("Мой порядок","По пингу","По названию")).forEach{option->DropdownMenuItem(text={LocalizedText(option)},onClick={onSortChoose(option)},trailingIcon=if((content?.sort?:store.sort)==option){{Icon(Icons.Outlined.Check,null)}}else null)}
     HorizontalDivider()
     if(content==null)DropdownMenuItem(text={LocalizedText("Изменить порядок")},onClick=onReorder,leadingIcon={Icon(Icons.Outlined.SwapVert,null)})
     DropdownMenuItem(text={LocalizedText("Настройки проверки")},onClick=onProbeSettings,leadingIcon={Icon(Icons.Outlined.NetworkCheck,null)})
    }
   }
  }
  Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically){
   (content?.folders?:(listOf("all" to "Подписка","favorites" to "Избранное")+store.folders.map{it.id to it.name})).forEach{(id,name)->
    FilterChip(selected=(content?.collection?:store.collection)==id,onClick={content?.choose?.invoke(id)?:store.text("collection",id)},label={LocalizedText(name)},leadingIcon=if((content?.collection?:store.collection)==id){{Icon(Icons.Outlined.Check,null,Modifier.size(18.dp))}}else null)
   }
   IconButton(onNewFolder){Icon(Icons.Outlined.CreateNewFolder,L10n.text("Создать папку"))}
  }
  if(content==null&&store.collection=="all"&&query.isBlank()){
   Card(colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surfaceContainerLow)){
    Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){SubscriptionAllowance(store.subscriptions.find{it.name==store.source},serverCount)}
   }
  }
  Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically){
   OutlinedTextField(query,onQuery,Modifier.weight(1f),placeholder={LocalizedText(content?.searchHint?:"Найти сервер")},singleLine=true,shape=CircleShape,
    leadingIcon={Icon(Icons.Outlined.Search,null)},
    trailingIcon=if(query.isNotBlank()){{IconButton({onQuery("")}){Icon(Icons.Outlined.Close,L10n.text("Очистить"))}}}else null)
   IconButton(onRefresh){if(content==null&&runtime.refreshing==store.source)AppActivityIndicator(Modifier.size(20.dp),strokeWidth=2.dp)else Icon(content?.actionIcon?:Icons.Outlined.Refresh,L10n.text(content?.actionLabel?:"Обновить подписку"))}
   IconButton(onPing){Icon(if((content?.running?:runtime.batchRunning))Icons.Outlined.Stop else Icons.Outlined.NetworkCheck,L10n.text(if((content?.running?:runtime.batchRunning))"Остановить проверку"else content?.checkLabel?:"Проверить все серверы"))}
  }
  if((content?.running?:runtime.batchRunning)||(content?.done?:runtime.batchDone)>0){
   Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
    LocalizedText("Проверено ${(content?.done?:runtime.batchDone)} из ${(content?.total?:runtime.batchTotal)}",Modifier.weight(1f),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
    TextButton(onProbeSettings){LocalizedText("Настроить")}
   }
  }
  Spacer(Modifier.height(0.dp))
 }
}
