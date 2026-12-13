package dev.ewnry.svc

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import kotlinx.coroutines.launch

@Composable fun ProductSwitcher(store:UiStore,modifier:Modifier=Modifier,size:Int=32){
 var open by remember{mutableStateOf(false)};val context=androidx.compose.ui.platform.LocalContext.current
 fun select(product:String){if(store.product!=product){DpiChecks.stop();if(VpnControl.active())VpnControl.stop(context);store.text("product",product)};open=false}
 Box(modifier){
  Row(Modifier.clickable(enabled=!LocalHomePreview.current){open=true}.padding(vertical=6.dp),verticalAlignment=Alignment.CenterVertically){if(LocalLook.current.nothing)NothingTitle(if(store.product=="SDP")"sdp(1)"else"link(1)")else Txt(store.product,size=size,bold=true);VIcon(Icons.Outlined.ExpandMore,null,Modifier.padding(start=5.dp).size(20.dp))}
  if(LocalLook.current.glass)RpcGlassMenu(open,{open=false}){GMenuItem("SVC · VPN",Icons.Outlined.VpnKey,selected=store.product=="SVC"){select("SVC")};GMenuItem("SDP · DPI",Icons.Outlined.Public,selected=store.product=="SDP"){select("SDP")}}
  else if(open)AppDialog("Режим приложения",{open=false}){ChoiceRow("SVC · VPN",store.product=="SVC",{select("SVC")});ChoiceRow("SDP · DPI",store.product=="SDP",{select("SDP")})}
 }
}
@Composable fun DpiTestButton(label:String,onClick:()->Unit){
 Box(Modifier.size(48.dp).clip(CircleShape).clickable(onClick=onClick).semantics{contentDescription=L10n.text(label)},contentAlignment=Alignment.Center){PingSignalIcon()}
}
@Composable fun DpiHome(store:UiStore,connect:()->Unit,strategies:()->Unit,settings:()->Unit){ConnectionScreen(store,settings,connect,strategies)}
@Composable fun DpiSelectedStrategy(store:UiStore,onClick:()->Unit){
 val strategy=DpiCatalog.selected(store);val collections=remember(store){DpiCollections(store)};val results by DpiChecks.results.collectAsState();val checking by DpiChecks.current.collectAsState();val preview=LocalHomePreview.current
 val value=Server(strategy.id,collections.name(strategy),"",strategy.origin,if(strategy.engine=="tgws")"MTProto"else if(strategy.engine=="zapret2")"Root · ${strategy.traffic.uppercase()}"else"ByeDPI",null)
 val glass=LocalLook.current.glass
 if(LocalLook.current.nothing){NothingHomeServer(value,onClick,"Выбранная стратегия");return}
 Column{
 if(!glass&&LocalMaterialUi.current.navigation!="pill"){
  MaterialHomeServerCard(value,onClick,{if(!preview)DpiChecks.run(store,listOf(strategy))},checking==strategy.id&&!preview,label="Выбранная стратегия",leading={DpiEngineBadge(strategy)}){Txt(results[strategy.id]?.let{"${it.passed}/${it.total}"}?:"—",size=12)}
 }else{
 Row(Modifier.fillMaxWidth().padding(horizontal=24.dp).padding(top=8.dp).chrome(if(glass)CircleShape else androidx.compose.foundation.shape.RoundedCornerShape(24.dp)).clip(CircleShape).clickable(onClick=onClick).padding(horizontal=16.dp,vertical=if(glass)6.dp else 12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
  DpiEngineBadge(strategy);ServerIdentity(value,Modifier.weight(1f),selected=true,showSource=true,compact=glass,onSelect=onClick)
  Box(Modifier.size(48.dp).clip(CircleShape).clickable(enabled=!preview){DpiChecks.run(store,listOf(strategy))},contentAlignment=Alignment.Center){if(checking==strategy.id&&!preview)AppActivityIndicator(Modifier.size(20.dp))else if(results[strategy.id]!=null)Txt("${results[strategy.id]!!.passed}/${results[strategy.id]!!.total}",size=12)else VIcon(Icons.Outlined.Refresh,null,Modifier.size(22.dp))}
  VIcon(Icons.Outlined.ChevronRight,"Выбрать стратегию",Modifier.size(18.dp),MaterialTheme.colorScheme.onSurfaceVariant)
 }
 }
 if(strategy.engine=="tgws")TgWsActions()
 }
}
@Composable fun DpiStrategies(store:UiStore){
 val collections=remember(store){DpiCollections(store)}
 LaunchedEffect(store.dpiBackend){if(store.dpiBackend=="Root"&&!DpiRootAccess.verify())store.text("dpiBackend","Обычный")}
 var checkSettings by remember{mutableStateOf(false)};var report by remember{mutableStateOf<DpiStrategy?>(null)}
 var query by remember{mutableStateOf("")};var sourcePicker by remember{mutableStateOf(false)};var folderPicker by remember{mutableStateOf(false)};var sortPicker by remember{mutableStateOf(false)}
 var editor by remember{mutableStateOf(false)};var edited by remember{mutableStateOf<Folder?>(null)};var detail by remember{mutableStateOf<DpiStrategy?>(null)};var menu by remember{mutableStateOf<DpiStrategy?>(null)};var rename by remember{mutableStateOf<DpiStrategy?>(null)}
 val results by DpiChecks.results.collectAsState();val checking by DpiChecks.current.collectAsState();val done by DpiChecks.done.collectAsState();val total by DpiChecks.total.collectAsState()
 val list=collections.visible(query,results);val glass=LocalLook.current.glass;val selected=DpiCatalog.selected(store).id
 val folder=collections.folders.firstOrNull{it.id==collections.collection};val title=folder?.name?:if(collections.collection=="favorites")"Избранное"else if(collections.origin=="Все")"Все стратегии"else collections.origin
 val headerMode=serverHeaderMode(store)
 val header=remember(collections.collection,collections.origin,headerMode){ServerHeaderMotion(headerMode)}
 val density=LocalDensity.current.density
 val connection=remember(header,density){ServerHeaderScrollConnection(header,density){glass}}
 val listState=rememberLazyListState()
 LaunchedEffect(query){listState.scrollToItem(0);if(query.isNotBlank())header.expand()}
 val presentation=ServerListContent(listOf("all" to "Все","favorites" to "Избранное")+collections.folders.map{it.id to it.name},collections.collection,collections::choose,collections.sort,listOf("Мой порядок","По результату","По названию"),"Найти стратегию",Icons.Outlined.Tune,"Автоподбор","Проверить все стратегии",checking!=null,done,total)

 @Composable fun folders(){
  DpiMenuItem("Все стратегии",Icons.Outlined.List,collections.collection=="all"){collections.choose("all");folderPicker=false}
  DpiMenuItem("Избранное",Icons.Outlined.StarOutline,collections.collection=="favorites"){collections.choose("favorites");folderPicker=false}
  collections.folders.forEach{f->DpiMenuItem(f.name,Icons.Outlined.FolderOpen,collections.collection==f.id){collections.choose(f.id);folderPicker=false}}
  DpiMenuItem("Создать группу",Icons.Outlined.CreateNewFolder){edited=null;editor=true;folderPicker=false}
 }
 @Composable fun sorting(){DpiMenuItem("Проверка стратегий",Icons.Outlined.Tune){checkSettings=true;sortPicker=false};listOf("Мой порядок","По результату","По названию").forEach{option->DpiMenuItem(option,selected=collections.sort==option){collections.sort(option);sortPicker=false}}}
 @Composable fun sources(){(listOf("Все")+DpiCatalog.available(store).map{it.origin}.distinct()).forEach{origin->DpiMenuItem(if(origin=="Все")"Все стратегии"else origin,selected=collections.origin==origin){collections.source(origin);sourcePicker=false}}}
 @Composable fun actions(s:DpiStrategy){
  DpiMenuItem("Проверить стратегию",Icons.Outlined.NetworkCheck){DpiChecks.run(store,listOf(s));menu=null}
  if(results[s.id]!=null)DpiMenuItem("Результаты проверки",Icons.Outlined.Check){report=s;menu=null}
  DpiMenuItem("Переименовать",Icons.Outlined.Edit){rename=s;menu=null}
  DpiMenuItem(if(s.engine=="tgws")"Как подключить"else "Параметры",if(s.engine=="tgws")Icons.Outlined.HelpOutline else Icons.Outlined.Code){detail=s;menu=null}
  DpiMenuItem(if(s.id in collections.favorites)"Убрать из избранного"else"В избранное",Icons.Outlined.StarOutline){collections.favorite(s.id);menu=null}
  collections.folders.forEach{f->DpiMenuItem(f.name,Icons.Outlined.FolderOpen,s.id in f.servers){collections.toggleFolder(f,s.id);menu=null}}
  DpiMenuItem("Новая группа",Icons.Outlined.CreateNewFolder){edited=Folder("","",listOf(s.id));editor=true;menu=null}
 }
 if(checkSettings){DpiCheckSettings(store){checkSettings=false};return}
 if(editor){DpiGroupWorkspace(store,collections,edited){editor=false};return}
 Column(Modifier.fillMaxSize()){
  if(!glass)PageHeader("Стратегии")
  if(glass)GlassServerHeader(title,store,folder,query,{query=it},header.compact,{header.expand()},false,{sourcePicker=true},{edited=folder;editor=true},{edited=null;editor=true},sortPicker,{sortPicker=true},{sortPicker=false},{collections.sort(it);sortPicker=false},{},{checkSettings=true;sortPicker=false},{DpiChecks.run(store,list,auto=true)},{if(checking==null)DpiChecks.run(store,list)else DpiChecks.stop()},list.size,presentation)
  else if(LocalLook.current.nothing)NothingServerHeader(store,title,query,{query=it},list.size,{sourcePicker=true},{sortPicker=true},{if(folder!=null){edited=folder;editor=true}else folderPicker=true},{DpiChecks.run(store,list,auto=true)},{if(checking==null)DpiChecks.run(store,list)else DpiChecks.stop()},presentation)
  else MaterialServersHeader(store,title,folder,query,{query=it},list.size,{sourcePicker=true},{edited=folder;editor=true},{edited=null;editor=true},false,sortPicker,{sortPicker=true},{sortPicker=false},{collections.sort(it);sortPicker=false},{},{checkSettings=true;sortPicker=false},{DpiChecks.run(store,list,auto=true)},{if(checking==null)DpiChecks.run(store,list)else DpiChecks.stop()},presentation)
  key(query,collections.origin,collections.collection,collections.sort){LazyColumn(Modifier.weight(1f).then(if(glass)Modifier.nestedScroll(connection)else Modifier).padding(horizontal=if(glass||LocalLook.current.nothing)20.dp else 0.dp),state=listState,contentPadding=PaddingValues(bottom=12.dp+LocalFloatingDockInset.current)){
   if(list.isEmpty())item{Txt("Ничего не найдено",Modifier.padding(vertical=24.dp),size=16,secondary=true)}
   items(list,key={it.id}){s->
    val result=results[s.id]
    if(!glass){
     val view=Server(s.id,collections.name(s),"",s.origin,if(s.engine=="tgws")"MTProto"else if(s.engine=="zapret2")"Root · ${s.traffic.uppercase()}"else "ByeDPI",null)
     if(LocalLook.current.nothing)NothingServerRow(view,s.id==selected,Modifier.animateItem(),{store.text("dpiStrategy",s.id)}){
      Box(Modifier.size(44.dp).clickable{if(result!=null)report=s else DpiChecks.run(store,listOf(s))}.semantics{contentDescription=L10n.text("Проверить стратегию")},contentAlignment=Alignment.Center){if(checking==s.id)AppActivityIndicator(Modifier.size(15.dp))else Txt(result?.let{"${it.passed}/${it.total}"}?:"—",size=12,secondary=true)}
      NothingButton(Icons.Outlined.MoreHoriz,"Действия ${view.name}"){menu=s}
     }else MaterialServerListItem(view,s.id==selected,Modifier.animateItem(),onSelect={store.text("dpiStrategy",s.id)},checking=checking==s.id,ping={Txt(result?.let{"${it.passed}/${it.total}"}?:"—",size=12)},onPing={if(results[s.id]!=null)report=s else DpiChecks.run(store,listOf(s))},onMore={menu=s})
     if(!LocalLook.current.nothing)androidx.compose.material3.HorizontalDivider(Modifier.padding(start=72.dp))
    }else{
    Row(Modifier.fillMaxWidth().animateItem().height(58.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(if(glass)13.dp else 18.dp)).background(if(s.id==selected)MaterialTheme.colorScheme.onSurface.copy(alpha=if(glass).08f else .05f)else Color.Transparent).clickable{store.text("dpiStrategy",s.id)}.padding(start=10.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
     DpiEngineBadge(s)
     Column(Modifier.weight(1f)){Txt(collections.name(s),size=14,bold=s.id==selected,maxLines=1);Txt(if(s.engine=="tgws")"Только Telegram"else if(s.engine=="zapret2")"Root · ${s.traffic.uppercase()}"else s.origin,size=11,secondary=true,maxLines=1)}
     if(s.id==selected)VIcon(Icons.Outlined.Check,null,Modifier.size(16.dp),MaterialTheme.colorScheme.primary)
     Box(Modifier.size(48.dp).clip(CircleShape).clickable{if(results[s.id]!=null)report=s else DpiChecks.run(store,listOf(s))},contentAlignment=Alignment.Center){if(checking==s.id)AppActivityIndicator(Modifier.size(14.dp))else Txt(result?.let{if(it.error!=null)"—"else"${it.passed}/${it.total}"}?:"—",size=12,color=when{result==null->MaterialTheme.colorScheme.onSurfaceVariant;result.passed==result.total&&result.total>0->Color(0xFF34A853);result.passed>0->Color(0xFFC28B16);else->MaterialTheme.colorScheme.error})}
     Box{GIconButton(Icons.Outlined.MoreHoriz,"Действия ${collections.name(s)}",{menu=s},chrome=false);if(glass)RpcGlassMenu(menu?.id==s.id,{menu=null}){actions(s)}}
    }
    }
    if(glass)Sep()
   }
  }}
 }
 if(sourcePicker&&!glass)AppDialog("Наборы стратегий",{sourcePicker=false}){sources()}
 if(folderPicker&&!glass)AppDialog("Мои группы",{folderPicker=false}){folders()}
 if(sortPicker&&!glass)AppDialog("Сортировка",{sortPicker=false}){sorting()}
 if(!glass)menu?.let{s->AppDialog(collections.name(s),{menu=null}){actions(s)}}
 rename?.let{s->var name by remember(s.id){mutableStateOf(collections.name(s))};AppDialog("Переименовать",{rename=null}){AppField(name,{name=it},"Название");Action("Сохранить",Modifier.fillMaxWidth(),name.isNotBlank()&&name.length<=180){collections.rename(s.id,name);rename=null}}}
 report?.let{s->AppDialog(collections.name(s),{report=null}){results[s.id]?.let{DpiCheckReport(it)};Action("Проверить снова",Modifier.fillMaxWidth()){report=null;DpiChecks.run(store,listOf(s))}}}
 detail?.let{s->AppDialog(collections.name(s),{detail=null}){if(s.engine=="tgws")TgWsGuide()else Txt(s.args.joinToString(" "),size=13,maxLines=20);results[s.id]?.let{Txt(it.error?:"${it.protocol} · ${it.passed}/${it.total}",size=14,maxLines=4)}}}
}
@Composable private fun DpiMenuItem(title:String,icon:androidx.compose.ui.graphics.vector.ImageVector?=null,selected:Boolean=false,onClick:()->Unit){
 if(LocalLook.current.glass)GMenuItem(title,icon,selected,onClick=onClick)else if(selected)SettingRow(title,icon=icon,onClick=onClick,trailing={VIcon(Icons.Outlined.Check,null,Modifier.size(18.dp),MaterialTheme.colorScheme.primary)})else SettingRow(title,icon=icon,onClick=onClick)
}
@Composable internal fun DpiEngineBadge(s:DpiStrategy){
 val icon=when{ s.engine=="tgws"->"service_telegram_org";s.origin.contains("NetFix",true)->"dpi_netfix";s.engine=="byedpi"->"dpi_byebyedpi";else->null }
 if(icon!=null){ServiceArtwork(icon,Modifier.size(32.dp).clip(CircleShape));return}
 Box(Modifier.size(32.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha=.12f)),contentAlignment=Alignment.Center){VIcon(Icons.Outlined.AltRoute,null,Modifier.size(19.dp),MaterialTheme.colorScheme.primary)}
}
@Composable private fun DpiGroupWorkspace(store:UiStore,collections:DpiCollections,folder:Folder?,dismiss:()->Unit){
 var name by remember(folder){mutableStateOf(folder?.name.orEmpty())};var selected by remember(folder){mutableStateOf(folder?.servers.orEmpty().toSet())};var query by remember{mutableStateOf("")};var source by remember{mutableStateOf("Все")};var onlySelected by remember{mutableStateOf(false)}
 val all=DpiCatalog.available(store);val matches=all.filter{(source=="Все"||it.origin==source)&&(!onlySelected||it.id in selected)&&(query.isBlank()||collections.name(it).contains(query,true))};val allSelected=matches.isNotEmpty()&&matches.all{it.id in selected}
 androidx.activity.compose.BackHandler{dismiss()}
 Column(Modifier.fillMaxSize().imePadding()){
  PageHeader(if(folder?.id.isNullOrEmpty())"Новая группа"else"Изменить группу",back=dismiss)
  Column(Modifier.padding(horizontal=20.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
   AppField(name,{name=it},"Название","Например, для видео");SearchInput(query,{query=it},"Текст в названии стратегии")
   Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){CollectionChip("Все",!onlySelected){onlySelected=false};CollectionChip("Выбрано · ${selected.size}",onlySelected){onlySelected=true}}
   Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){Box(Modifier.weight(1f)){SettingChoice("Набор",(listOf("Все")+all.map{it.origin}.distinct()).map{it to it},source){source=it}};Box(Modifier.clickable{selected=if(allSelected)selected-matches.map{it.id}.toSet()else selected+matches.map{it.id}}.padding(10.dp)){Txt(if(allSelected)"Снять все"else"Выбрать все",size=13,color=MaterialTheme.colorScheme.primary)}}
  }
  key(query,source,onlySelected){LazyColumn(Modifier.weight(1f).padding(horizontal=20.dp)){
   items(matches,key={it.id}){s->Row(Modifier.fillMaxWidth().height(58.dp).clickable{selected=if(s.id in selected)selected-s.id else selected+s.id}.padding(horizontal=8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
    DpiEngineBadge(s);Column(Modifier.weight(1f)){Txt(collections.name(s),size=14,maxLines=1);Txt(s.origin,size=11,secondary=true)}
    if(s.id in selected)VIcon(Icons.Outlined.Check,null,Modifier.size(23.dp),MaterialTheme.colorScheme.primary)else Box(Modifier.size(23.dp).clip(CircleShape).background(MaterialTheme.colorScheme.onSurface.copy(alpha=.06f)))
   }}
  }}
  Column(Modifier.padding(horizontal=20.dp,vertical=12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
   Action(if(selected.isEmpty())"Сохранить группу"else"Сохранить · ${selected.size}",Modifier.fillMaxWidth(),name.isNotBlank()&&name.length<=80){val ordered=folder?.servers.orEmpty().filter{it in selected}+all.map{it.id}.filter{it in selected&&it !in folder?.servers.orEmpty()};collections.save(folder?.id?.takeIf{it.isNotEmpty()},name,ordered);dismiss()}
   if(!folder?.id.isNullOrEmpty())Box(Modifier.fillMaxWidth().clickable{collections.delete(folder!!.id);dismiss()}.padding(8.dp),contentAlignment=Alignment.Center){Txt("Удалить группу",size=14,color=MaterialTheme.colorScheme.error)}
  }
 }
}

@Composable fun DpiSettings(store:UiStore,open:(String)->Unit){
 var checkSettings by remember{mutableStateOf(false)}
 if(checkSettings){DpiCheckSettings(store){checkSettings=false};return}
 val scope=rememberCoroutineScope();var verifying by remember{mutableStateOf(false)};var rootError by remember{mutableStateOf(false)};var dns by remember{mutableStateOf(store.preference("dpiDns","https+local://1.1.1.1/dns-query"))}
 LaunchedEffect(Unit){if(store.dpiBackend=="Root"){verifying=true;if(!DpiRootAccess.verify()){store.text("dpiBackend","Обычный");rootError=true};verifying=false}}
 @Composable fun network(){
  SettingRow("Root-режим",icon=Icons.Outlined.VpnKey,trailing={AppSwitch(store.dpiBackend=="Root",{enabled->
   if(verifying)return@AppSwitch
   if(!enabled){DpiChecks.stop();store.text("dpiBackend","Обычный");if(DpiCatalog.all(store.appContext).any{it.id==store.dpiStrategy&&it.engine=="zapret2"})store.text("dpiStrategy",DpiCatalog.all(store.appContext).first{it.engine!="zapret2"}.id)}
   else if(!verifying){verifying=true;scope.launch{val granted=DpiRootAccess.verify();verifying=false;if(granted)store.text("dpiBackend","Root")else rootError=true}}
  },enabled=!verifying)});if(DpiCatalog.selected(store).engine=="byedpi"){Sep();SettingChoice("DNS",listOf("https+local://1.1.1.1/dns-query" to "Cloudflare","https+local://8.8.8.8/dns-query" to "Google"),dns){dns=it;store.text("dpiDns",it)}}
 }
 if(LocalLook.current.nothing){
  NothingSettingsPage{
   NothingSettingsSection("01","Интерфейс"){NothingRow("Оформление",value="Nothing",onClick={open("appearance")});LanguageChoiceRow()}
   NothingSettingsSection("02","Сеть"){network();NothingRow("Проверка стратегий",onClick={checkSettings=true})}
   NothingSettingsSection("03","Приложение"){NothingRow("Обновления",onClick={open("updates")});NothingRow("О приложении",onClick={open("about")})}
   Txt("DPI не меняет внешний IP. Доступность зависит от сети и выбранной стратегии.",Modifier.padding(top=16.dp),size=13,secondary=true,maxLines=4)
  }
 }else Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal=20.dp).padding(bottom=24.dp+LocalFloatingDockInset.current),verticalArrangement=Arrangement.spacedBy(16.dp)){
  PageHeader("Настройки")
  Panel{network()}
  Panel{SettingRow("Проверка стратегий",icon=Icons.Outlined.Tune,onClick={checkSettings=true})}
  Panel{SettingRow("Оформление",icon=Icons.Outlined.Palette,onClick={open("appearance")});Sep();LanguageChoiceRow();Sep();SettingRow("Обновления",icon=Icons.Outlined.Refresh,onClick={open("updates")});Sep();SettingRow("О приложении",icon=Icons.Outlined.Info,onClick={open("about")})}
  Txt("DPI не меняет внешний IP. Доступность зависит от сети и выбранной стратегии.",size=13,secondary=true,maxLines=4)
 }
  if(rootError)AppDialog("Нужен root-доступ",{rootError=false}){Txt("Разрешите SVC доступ в менеджере root и попробуйте снова.",size=15,maxLines=4)}

}
