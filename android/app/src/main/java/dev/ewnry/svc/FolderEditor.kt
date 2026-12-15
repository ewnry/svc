package dev.ewnry.svc

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@Composable fun FolderEditor(store:UiStore,folder:Folder?,dismiss:()->Unit){
 val c=MaterialTheme.colorScheme
 val existing=folder?.id?.takeIf{it.isNotEmpty()}
 var name by rememberSaveable(folder?.id){mutableStateOf(folder?.name.orEmpty())}
 var selected by rememberSaveable(folder?.id){mutableStateOf(ArrayList(folder?.servers.orEmpty()))}
 var query by rememberSaveable{mutableStateOf("")}
 var source by rememberSaveable{mutableStateOf<String?>(null)}
 var onlySelected by rememberSaveable{mutableStateOf(false)}
 var deleting by remember{mutableStateOf(false)}
 val all=demoServers.toList()
 val sources=remember(all){all.map{it.source}.distinct()}
 val ids=remember(selected){selected.toHashSet()}
 val matches=remember(all,source,query,onlySelected,ids){
  val terms=query.map { if (it.isWhitespace()) ' ' else it }.joinToString("").split(' ').filter { it.isNotEmpty() }
  all.filter{s->(source==null||source==s.source)&&(!onlySelected||s.id in ids)&&terms.all{term->"${s.name} ${s.protocol} ${s.source}".contains(term,ignoreCase=true)}}
 }
 val list=rememberLazyListState()
 LaunchedEffect(source,query,onlySelected){if(matches.isNotEmpty())list.scrollToItem(0)}
 Dialog(onDismissRequest=dismiss,properties=DialogProperties(usePlatformDefaultWidth=false)){
  Column(Modifier.padding(12.dp).widthIn(max=580.dp).fillMaxWidth().fillMaxHeight(.94f).clip(RoundedCornerShape(28.dp)).background(c.background).imePadding().padding(horizontal=14.dp,vertical=10.dp)){
   Row(verticalAlignment=Alignment.CenterVertically){
    Txt(if(existing==null)"Новая папка"else"Изменить папку",Modifier.weight(1f),size=22,bold=true)
    IconButton(onClick=dismiss){Icon(Icons.Outlined.Close,L10n.text("Закрыть"))}
   }
   OutlinedTextField(name,{name=it},Modifier.fillMaxWidth(),singleLine=true,label={LocalizedText("Название папки")},shape=RoundedCornerShape(16.dp))
   OutlinedTextField(query,{query=it},Modifier.fillMaxWidth().padding(top=4.dp),singleLine=true,label={LocalizedText("Поиск сервера")},placeholder={LocalizedText("Имя или протокол")},shape=RoundedCornerShape(16.dp),trailingIcon={if(query.isNotEmpty())IconButton(onClick={query=""}){Icon(Icons.Outlined.Close,L10n.text("Очистить поиск"))}})
   LazyRow(horizontalArrangement=Arrangement.spacedBy(6.dp),contentPadding=PaddingValues(vertical=2.dp)){
    item{FilterChip(source==null,{source=null},label={Txt("Все подписки",size=12,maxLines=1)})}
    items(sources,key={it}){entry->FilterChip(source==entry,{source=if(source==entry)null else entry},label={Txt(entry,Modifier.widthIn(max=180.dp),size=12,maxLines=1)})}
   }
   Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)){
    FilterChip(onlySelected,{onlySelected=!onlySelected},label={Txt("Выбранные · ${selected.size}",size=12,maxLines=1)})
    Spacer(Modifier.weight(1f));Txt("Найдено: ${matches.size}",size=12,secondary=true,maxLines=1)
   }
   if(matches.isEmpty())Box(Modifier.fillMaxWidth().weight(1f),contentAlignment=Alignment.Center){
    Txt(if(onlySelected)"Нет выбранных серверов по фильтру"else"Серверы не найдены",size=14,secondary=true)
   }else LazyColumn(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(18.dp)).background(c.surface),state=list){
    items(matches,key={it.id}){s->
     val checked=s.id in ids
     Row(Modifier.fillMaxWidth().toggleable(checked,role=Role.Checkbox){on->selected=ArrayList(if(on)selected+s.id else selected-s.id)}.padding(horizontal=10.dp,vertical=8.dp).heightIn(min=42.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
      Flag(s.flag)
      Column(Modifier.weight(1f)){Txt(s.name,size=14,maxLines=2);Txt(listOf(s.protocol,s.source).filter{it.isNotBlank()}.joinToString(" · "),size=11,secondary=true,maxLines=1)}
      Checkbox(checked,onCheckedChange=null)
     }
     HorizontalDivider(Modifier.padding(start=50.dp),color=c.outlineVariant)
    }
   }
   Row(Modifier.fillMaxWidth().padding(top=8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
    if(existing!=null)TextButton(onClick={deleting=true}){LocalizedText("Удалить",color=c.error)}
    Spacer(Modifier.weight(1f));TextButton(onClick=dismiss){LocalizedText("Отмена")}
    Button(onClick={store.saveFolder(existing,name,selected.toList());dismiss()},enabled=name.isNotBlank()){LocalizedText("Сохранить")}
   }
  }
 }
 if(deleting&&existing!=null)RpcAlert(title="Удалить папку?",message="Серверы останутся в подписках.",confirmLabel="Удалить",destructive=true,onDismiss={deleting=false},onConfirm={deleting=false;store.removeFolder(existing);dismiss()})
}
