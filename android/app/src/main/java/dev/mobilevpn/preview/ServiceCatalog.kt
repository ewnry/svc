package dev.mobilevpn.preview

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.animation.core.*
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import org.json.JSONArray

private data class ServiceEntry(val name:String,val domain:String,val icon:String)
@Composable fun ServiceCatalog(store:UiStore,dismiss:()->Unit){
 val context=LocalContext.current
 val services=remember{val a=JSONArray(context.assets.open("services.json").bufferedReader().use{it.readText()});List(a.length()){val o=a.getJSONObject(it);ServiceEntry(o.getString("name"),o.getString("domain"),o.getString("icon"))}}
 var query by remember{mutableStateOf("")};var selected by remember{mutableStateOf(setOf<String>())};var action by remember{mutableStateOf("Напрямую")}
 val matches=remember(query,services){services.filter{it.name.contains(query,true)||it.domain.contains(query,true)}}
 Column(Modifier.fillMaxSize().imePadding()){
    Row(Modifier.fillMaxWidth().height(60.dp).padding(horizontal=16.dp),verticalAlignment=Alignment.CenterVertically){SmallButton(Icons.Outlined.ChevronLeft,"Назад",dismiss);Txt("Сервисы",Modifier.weight(1f).padding(start=8.dp),size=22,bold=true);Txt("${services.size}",size=13,secondary=true)}
    Column(Modifier.padding(horizontal=20.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
     SearchInput(query,{query=it},"Название или домен")
     if(LocalLook.current.glass)GSegment(listOf("Напрямую","Заблокировать"),if(action=="Напрямую")0 else 1){action=if(it==0)"Напрямую"else "Заблокировать"}
     else Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){listOf("Напрямую","Заблокировать").forEach{option->CollectionChip(option,action==option){action=option}}}
     Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween){Txt("Выбрано: ${selected.size}",size=13,secondary=true);Box(Modifier.clip(CircleShape).clickable{selected=if(matches.all{it.domain in selected})selected-matches.map{it.domain}.toSet()else selected+matches.map{it.domain}}.padding(horizontal=8.dp,vertical=12.dp)){Txt("Выбрать найденные",size=13,color=MaterialTheme.colorScheme.primary)}}
    }
    LazyColumn(Modifier.weight(1f).padding(horizontal=20.dp)){
     items(matches,key={it.domain}){service->
      Row(Modifier.fillMaxWidth().height(64.dp).glassClip(RoundedCornerShape(14.dp)).clickable{selected=if(service.domain in selected)selected-service.domain else selected+service.domain}.padding(horizontal=8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
       val id=remember(service.icon){context.resources.getIdentifier(service.icon,"drawable",context.packageName)}
       if(id!=0)Image(androidx.compose.ui.res.painterResource(id),null,Modifier.size(36.dp).clip(RoundedCornerShape(9.dp)))else VIcon(Icons.Outlined.Public,null,Modifier.size(36.dp))
       Column(Modifier.weight(1f)){Txt(service.name,size=15,maxLines=1);Txt(service.domain,size=12,secondary=true,maxLines=1)}
       val chosen=service.domain in selected;val color=MaterialTheme.colorScheme.primary
       if(LocalLook.current.glass){
        val scale by animateFloatAsState(if(chosen)1f else .88f,if(LocalLook.current.reduced)snap()else spring(.65f,650f),label="service choice")
        Box(Modifier.size(28.dp).graphicsLayer{scaleX=scale;scaleY=scale}.semantics{role=Role.Checkbox;this.selected=chosen}.then(if(chosen)Modifier.rpcChrome(CircleShape,clear=true)else Modifier).glassBorder(.8.dp,if(chosen)color.copy(alpha=.65f)else MaterialTheme.colorScheme.onSurface.copy(alpha=.28f),CircleShape),contentAlignment=Alignment.Center){
         if(chosen)GSymbol(Icons.Outlined.Check,"Выбран",Modifier.size(18.dp),tint=color)
        }
       }else Box(Modifier.size(24.dp).border(if(chosen)0.dp else 1.dp,MaterialTheme.colorScheme.outline,CircleShape).background(if(chosen)color else androidx.compose.ui.graphics.Color.Transparent,CircleShape),contentAlignment=Alignment.Center){if(chosen)Icon(Icons.Outlined.Check,"Выбран",Modifier.size(17.dp),tint=MaterialTheme.colorScheme.onPrimary)}
      }
     }
    }
    Box(Modifier.padding(horizontal=20.dp,vertical=12.dp)){
     val submit={selected.forEach{domain->store.rules.filter{it.target==domain}.forEach{store.deleteRule(it.id)};store.addRule(domain,action)};dismiss()}
     if(LocalLook.current.glass)GButton(if(selected.isEmpty())"Выберите сервисы"else "Добавить · ${selected.size}",submit,Modifier.fillMaxWidth(),filled=selected.isNotEmpty(),enabled=selected.isNotEmpty())
     else Button(onClick=submit,enabled=selected.isNotEmpty(),modifier=Modifier.fillMaxWidth().height(48.dp)){LocalizedText(if(selected.isEmpty())"Выберите сервисы"else "Добавить · ${selected.size}")}
    }
 }
 BackHandler{dismiss()}
}
