package dev.ewnry.svc

import kotlinx.coroutines.launch
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.interaction.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.*
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.focus.onFocusChanged

@Composable fun RpcTopBar(store:UiStore,tab:Int,sources:()->Unit,add:()->Unit){
 if(tab==0||(tab==2&&store.product!="SDP"))return
 Row(Modifier.fillMaxWidth().padding(horizontal=20.dp).heightIn(min=if(LocalLook.current.glass)64.dp else 54.dp),verticalAlignment=Alignment.CenterVertically){
  Txt(if(tab==0)"SVC" else listOf("",if(store.product=="SDP")"Стратегии"else"Серверы","Настройки")[tab],Modifier.weight(1f),size=if(LocalLook.current.glass)34 else 22,bold=true)
  if(tab==0)Box(Modifier.clip(CircleShape).clickable(onClick=sources).padding(10.dp)){Txt(store.mode,size=13,color=MaterialTheme.colorScheme.primary)}
  if(tab==1&&store.product!="SDP")SubscriptionAddButton{value,scan,manual->ImportIntent.manual=manual;ImportIntent.value=value;ImportIntent.scan=scan;add()}
 }
}

@Composable fun LegacyConnectionScreen(store:UiStore,tunnel:()->Unit,connect:()->Unit){
 val available by NetworkAccess.available.collectAsState();val blocked by NetworkAccess.blocked.collectAsState()
 val mock=LocalVpnRuntime.current;val preview=LocalHomePreview.current;val state=if(preview)LocalHomePreviewState.current else mock.state;val busy=state in listOf("connecting","stopping");val connected=state=="connected"
 val stage=if(state=="stopping")"Отключение…"else if(preview)"Запускаем VPN"else mock.stage
 val elapsed=if(preview)"00:12:48"else mock.elapsed
 val caption=if(state=="stopping")"Отключение…"else if(busy)stage else if(connected)"Отключиться" else "Подключиться"
 val look=LocalLook.current;val c=MaterialTheme.colorScheme;val interaction=remember{MutableInteractionSource()};val pressed by interaction.collectIsPressedAsState();val scale by animateFloatAsState(if(pressed).95f else 1f,spring(.83f,500f),label="power")
 if(look.glass){
  Column(Modifier.fillMaxSize().padding(horizontal=24.dp)){
   ProductSwitcher(store,Modifier.padding(top=20.dp),size=34)
   Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical=28.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){
    AnimatedContent(if(state=="stopping")"Отключение…"else if(connected&&!available&&!preview)"Ожидание сети…"else if(connected&&blocked&&!preview)"Нет доступа к сети"else if(connected)"Подключено"else if(busy)"Подключение…"else"Не подключено",label="connection status"){Txt(it,size=26,bold=true)}
    Txt(if(connected)elapsed else if(busy)stage else if(store.tgws)"Для Telegram"else if(store.product=="SDP")"Simple DPI Bypass"else "Simple VPN Client",Modifier.padding(top=8.dp),size=15,secondary=true)
    Spacer(Modifier.height(32.dp))
    Box((if(homeShape(store)=="wide")Modifier.fillMaxWidth().height(100.dp)else Modifier.size(176.dp)).graphicsLayer{scaleX=scale;scaleY=scale}.chrome(homeButtonShape(homeShape(store),true)).glassClip(homeButtonShape(homeShape(store),true)).clickable(interaction,null,onClick=connect).semantics{contentDescription=caption},contentAlignment=Alignment.Center){
     if(busy)AppActivityIndicator(Modifier.size(52.dp),color=c.primary,strokeWidth=3.dp)
     if(!busy)VIcon(if(connected)Icons.Outlined.Check else Icons.Outlined.PowerSettingsNew,null,Modifier.size(62.dp),if(connected)c.primary else c.onSurface)
    }
    AnimatedContent(if(state=="stopping")caption else if(busy)"Отменить"else caption,label="connection action"){Txt(it,Modifier.padding(top=22.dp).glassClip(CircleShape).clickable(onClick=connect).padding(horizontal=16.dp,vertical=8.dp),size=17,bold=true,color=c.primary)}
    Spacer(Modifier.height(24.dp))
    Row(Modifier.chrome(CircleShape).glassClip(CircleShape).clickable(onClick=tunnel).padding(horizontal=18.dp,vertical=12.dp),verticalAlignment=Alignment.CenterVertically){Txt(if(store.product=="SDP")if(store.tgws)"Telegram"else if(store.rootedTransport)"Root"else"Локальный режим"else store.mode,size=14);VIcon(Icons.Outlined.ExpandMore,null,Modifier.padding(start=8.dp).size(16.dp))}
   }
  }
 }else{
  Column(Modifier.fillMaxSize().padding(horizontal=24.dp).verticalScroll(rememberScrollState())){
   ProductSwitcher(store,Modifier.padding(top=20.dp),size=32)
   Row(Modifier.padding(top=12.dp).glassClip(CircleShape).glassBackground(c.surfaceContainerHigh).padding(horizontal=12.dp,vertical=7.dp),verticalAlignment=Alignment.CenterVertically){Box(Modifier.size(6.dp).glassBackground(c.outline,CircleShape));Txt(if(connected)elapsed else if(busy)stage else "Отключено",Modifier.padding(start=8.dp),size=12,secondary=true)}
   Spacer(Modifier.height(52.dp))
   Box((if(homeShape(store) in listOf("circle","square"))Modifier.size(222.dp).align(Alignment.CenterHorizontally)else Modifier.fillMaxWidth().height(if(homeShape(store)=="wide")120.dp else 222.dp)).graphicsLayer{scaleX=scale;scaleY=scale}.glassBackground(c.primaryContainer,homeButtonShape(homeShape(store),false)).glassClip(homeButtonShape(homeShape(store),false)).clickable(interaction,null,onClick=connect),contentAlignment=Alignment.Center){Column(horizontalAlignment=Alignment.CenterHorizontally){if(busy)AppActivityIndicator(Modifier.size(68.dp),color=c.onPrimaryContainer)else VIcon(if(connected)Icons.Outlined.Check else Icons.Outlined.PowerSettingsNew,null,Modifier.size(if(homeShape(store)=="wide")38.dp else 68.dp),c.onPrimaryContainer);Txt(caption,Modifier.padding(top=if(homeShape(store)=="wide")8.dp else 18.dp),size=if(homeShape(store)=="wide")18 else 22,bold=true,color=c.onPrimaryContainer)}}
   Spacer(Modifier.height(30.dp));Txt(if(store.product=="SDP")"Подключение"else"Ваш маршрут",size=13,secondary=true)
   Row(Modifier.fillMaxWidth().padding(top=8.dp).glassClip(RoundedCornerShape(18.dp)).clickable(onClick=tunnel).padding(vertical=10.dp),verticalAlignment=Alignment.CenterVertically){Txt(if(store.product=="SDP")if(store.tgws)"Telegram"else if(store.rootedTransport)"Root"else"Локальный режим"else store.mode,Modifier.weight(1f),size=20,bold=true);VIcon(Icons.Outlined.AltRoute,null,Modifier.size(24.dp),c.primary)}
  }
 }
}

@Composable fun SelectedServer(store:UiStore,onClick:()->Unit){
 val runtime=LocalVpnRuntime.current
 val server=if(LocalHomePreview.current)Server("preview","Нидерланды · Амстердам","🇳🇱","Моя подписка","VLESS · REALITY",42)else demoServers.find{it.id==store.selected}?:return;val c=MaterialTheme.colorScheme;val glass=LocalLook.current.glass
 if(LocalLook.current.nothing){NothingHomeServer(server,onClick);return}
 if(!glass&&LocalMaterialUi.current.navigation!="pill"){
  MaterialHomeServerCard(server,onClick,{runtime.ping(server.id)},server.id in runtime.checking){ProbeBadge(server.id,store,runtime)}
  return
 }
 Row(Modifier.fillMaxWidth().padding(horizontal=24.dp).padding(top=8.dp,bottom=0.dp).chrome(if(glass)CircleShape else RoundedCornerShape(24.dp)).glassClip(CircleShape).clickable(onClick=onClick).padding(horizontal=16.dp,vertical=if(glass)6.dp else 12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
  Flag(server.flag);ServerIdentity(server,Modifier.weight(1f),selected=true,showSource=true,compact=glass,onSelect=onClick);Box(Modifier.size(48.dp).glassClip(CircleShape).clickable{runtime.ping(server.id)}.semantics{contentDescription=L10n.text("Проверить выбранный сервер")},contentAlignment=Alignment.Center){if(server.id in runtime.checking)AppActivityIndicator(Modifier.size(20.dp),strokeWidth=2.dp)else if(runtime.pings[server.id]!=null||runtime.failures[server.id]!=null)ProbeBadge(server.id,store,runtime)else VIcon(Icons.Outlined.Refresh,null,Modifier.size(22.dp))};VIcon(Icons.Outlined.ChevronRight,"Выбрать сервер",Modifier.size(18.dp),c.onSurfaceVariant)
 }
}

@Composable fun SubscriptionPicker(store:UiStore,dismiss:()->Unit,add:()->Unit){
 var remove by remember{mutableStateOf<String?>(null)}
 var editing by remember{mutableStateOf<String?>(null)}
 var removing by remember{mutableStateOf(setOf<String>())};val scope=rememberCoroutineScope();val reduced=LocalLook.current.reduced
 AppDialog("Подписки",dismiss){
  store.subscriptions.forEach{sub->key(sub.name){AnimatedVisibility(sub.name !in removing,enter=fadeIn()+expandVertically(),exit=fadeOut(tween(if(reduced)0 else 160))+shrinkVertically(tween(if(reduced)0 else 220))){
   SettingRow(sub.name,"${demoServers.count{it.source==sub.name}} серверов",onClick={store.text("source",sub.name);store.text("collection","all");dismiss()},trailing={Row(verticalAlignment=Alignment.CenterVertically){if(sub.name==store.source)VIcon(Icons.Outlined.Check,null,Modifier.size(18.dp));IconButton(onClick={editing=sub.name}){VIcon(Icons.Outlined.Edit,"Изменить подписку")};IconButton(onClick={remove=sub.name}){VIcon(Icons.Outlined.DeleteOutline,"Удалить подписку ${sub.name}",tint=MaterialTheme.colorScheme.error)}}})
  }}}

  Action("Добавить подписку",Modifier.fillMaxWidth(),onClick=add)
 }
 editing?.let{name->EditSubscriptionForm(store,name){editing=null}}
 remove?.let{name->RpcAlert(title="Удалить подписку?",message="Будут удалены её серверы и сохранённая ссылка. Папки сохранятся.",confirmLabel="Удалить",destructive=true,onDismiss={remove=null},onConfirm={remove=null;removing=removing+name;scope.launch{if(!reduced)kotlinx.coroutines.delay(240);store.deleteSubscription(name);removing=removing-name}})}
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun AddSubscription(store:UiStore,dismiss:()->Unit,initial:String="",scanInitially:Boolean=false,onAdded:()->Unit={}){
 var url by rememberSaveable{mutableStateOf(initial)};var name by rememberSaveable{mutableStateOf("")};var error by rememberSaveable{mutableStateOf("")};val clipboard=LocalClipboardManager.current;val context=LocalContext.current
 val runtime=LocalVpnRuntime.current
 val filePicker=rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()){uri->if(uri!=null){runtime.importFile(name.trim().ifEmpty{"Импорт"},uri);dismiss()}}
 val scanner=rememberLauncherForActivityResult(ScanContract()){result->result.contents?.let{value->if(validSubscriptionCode(value)){url=value.trim();error=""}else error="В QR-коде нет ссылки подписки"}}
 LaunchedEffect(Unit){if(scanInitially)scanner.launch(ScanOptions().setDesiredBarcodeFormats(ScanOptions.QR_CODE).setBeepEnabled(false).setCaptureActivity(PortraitScanner::class.java).setOrientationLocked(true))}
 var menu by remember{mutableStateOf(false)}
 val hyper=LocalLook.current.hyper
 if(!hyper&&(isServerKey(initial)||(scanInitially&&isServerKey(url)))){ManualServerForm(store,dismiss,url);return}
 val nothing=LocalLook.current.nothing
 val body:@Composable ColumnScope.()->Unit={
  if(LocalLook.current.glass)Txt("Добавить подписку",size=17,bold=true,maxLines=2)
  if(hyper){
   Box(Modifier.fillMaxWidth(),contentAlignment=Alignment.Center){Txt("Подписка или ключ",size=20,bold=true)}
   OutlinedTextField(url,{url=it;error=""},Modifier.fillMaxWidth().height(120.dp),placeholder={Txt("https://…, vless://, vmess://, trojan://…",size=14)},shape=RoundedCornerShape(20.dp))
  }else if(nothing){
   NothingImportInput(url,{url=it;error=""})
   Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
    NothingImportButton("Из буфера",Modifier.weight(1f)){url=clipboard.getText()?.text.orEmpty();error=""}
    NothingImportButton("QR-код",Modifier.weight(1f)){scanner.launch(ScanOptions().setDesiredBarcodeFormats(ScanOptions.QR_CODE).setBeepEnabled(false).setCaptureActivity(PortraitScanner::class.java).setOrientationLocked(true))}
   }
  }else{AppField(url,{url=it;error=""},"Ссылка на подписку","https://…");AppField(name,{name=it;error=""},"Название","Моя подписка")}
  if(error.isNotEmpty())Txt(error,size=12,color=MaterialTheme.colorScheme.error)
  fun submit(){
   val parsed=runCatching{java.net.URI(url.trim())}.getOrNull()
   if(isServerKey(url)){
    val config=runCatching{serverKey(url)}.getOrElse{error="Проверьте ссылку на сервер";return}
    runtime.addManualServer(config,name);onAdded();dismiss();return
   }
   if(url.trim().startsWith("{")||url.trim().startsWith("[")){runtime.importText(name.trim().ifEmpty{"Импорт"},url.trim());onAdded();dismiss();return}
   if(parsed?.scheme!="https"||parsed.host.isNullOrBlank())error="Проверьте ссылку: нужен адрес https://…"else{
    val title=name.trim().ifEmpty{parsed.host};runCatching{SecureLinks.save(context,title,url.trim());store.addSubscription(title)}.onSuccess{runtime.refresh(title);onAdded();dismiss()}.onFailure{error="Не удалось сохранить подписку"}
   }
  }
  if(hyper){
   Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(12.dp)){
    FilledTonalButton(onClick=dismiss,modifier=Modifier.weight(1f).height(52.dp)){Txt("Отмена",size=16)}
    Button(onClick={if(url.isBlank())error="Вставьте ссылку или ключ" else submit()},modifier=Modifier.weight(1f).height(52.dp)){Txt("Добавить",size=16,color=MaterialTheme.colorScheme.onPrimary)}
   }
  }else if(nothing){NothingImportButton("Добавить",Modifier.fillMaxWidth(),primary=true){if(url.isBlank())error="Вставьте ссылку или ключ" else submit()};NothingImportButton("Отмена",Modifier.fillMaxWidth(),onClick=dismiss)}
  else SubscriptionFormActions(url.isNotBlank(),dismiss,{submit()})
 }
 if(hyper)ModalBottomSheet(onDismissRequest=dismiss,shape=RoundedCornerShape(topStart=34.dp,topEnd=34.dp),containerColor=MaterialTheme.colorScheme.surface,dragHandle=null){Column(Modifier.fillMaxWidth().imePadding().padding(18.dp),verticalArrangement=Arrangement.spacedBy(12.dp),content=body)}
 else if(nothing)NothingImportSheet(dismiss,body)else SubscriptionFormDialog(dismiss,body)
}

@Composable fun ServerHub(store:UiStore,message:(String)->Unit){
 var query by rememberSaveable{mutableStateOf("")};var sourcePicker by remember{mutableStateOf(false)};var sortPicker by remember{mutableStateOf(false)};var foldersPicker by remember{mutableStateOf(false)}
 var reportServer by remember{mutableStateOf<Server?>(null)}
 var renameServer by remember{mutableStateOf<Server?>(null)};var jsonServer by remember{mutableStateOf<Server?>(null)}
 var editor by remember{mutableStateOf(false)};var edited by remember{mutableStateOf<Folder?>(null)};var menu by remember{mutableStateOf<Server?>(null)};var deleteServer by remember{mutableStateOf<Server?>(null)};var reorder by rememberSaveable{mutableStateOf(false)};var info by remember{mutableStateOf(false)}
 var subscriptionMenu by remember{mutableStateOf<String?>(null)}
 val folder=store.folders.find{it.id==store.collection};val title=folder?.name?:if(store.collection=="favorites")"Избранное"else store.source
 val runtime=LocalVpnRuntime.current
 var dragId by remember{mutableStateOf<String?>(null)};var dragY by remember{mutableFloatStateOf(0f)};val density=LocalDensity.current
 val nothingStyle=LocalLook.current.nothing
 var collapsed by rememberSaveable{mutableStateOf(arrayListOf<String>())}
 val candidates=if(nothingStyle&&store.collection=="all")demoServers.filter{query.isBlank()||"${it.name} ${it.protocol} ${it.source}".contains(query,true)}else store.visible(query)
 val list=candidates.let{if(store.sort=="По пингу")it.sortedBy{s->runtime.pings[s.id]?:Int.MAX_VALUE}else it}
 val groups=if(nothingStyle)(if(store.collection=="all")(store.subscriptions.map{it.name}+list.map{it.source}).distinct().filter{query.isBlank()||list.any{s->s.source==it}} else listOf(title))else emptyList();val glass=LocalLook.current.glass
 val expressive=!glass&&!nothingStyle
 val nativeMaterial=expressive
 val serverListState=rememberLazyListState()
 val headerMode=if(glass)serverHeaderMode(store)else"expanded"
 val header=remember(store.source,store.collection,headerMode){ServerHeaderMotion(headerMode)}
 val currentReorder by rememberUpdatedState(reorder)
 val scrollDensity=LocalDensity.current
 val focusManager=LocalFocusManager.current
 val headerConnection=remember(header,glass,scrollDensity){ServerHeaderScrollConnection(header,scrollDensity.density){glass&&!currentReorder}}
 LaunchedEffect(header.compact){if(header.compact)focusManager.clearFocus()}
 LaunchedEffect(store.source,store.collection,store.sort,header,reorder){serverListState.scrollToItem(0);if(reorder||query.isNotBlank())header.expand()else header.reset()}
 LaunchedEffect(query){serverListState.scrollToItem(0);if(query.isNotBlank())header.expand()}
 jsonServer?.let{ServerJsonEditor(it,store,{jsonServer=null});return}
 if(editor){FolderWorkspace(store,edited,{editor=false});return}
 Column(Modifier.fillMaxSize()){
  if(!glass&&!nothingStyle)PageHeader("Серверы",actions={SubscriptionAddButton{value,scan,manual->ImportIntent.manual=manual;ImportIntent.value=value;ImportIntent.scan=scan;message("addSubscription")}})
  if(glass){
   GlassServerHeader(
    title=title,store=store,folder=folder,query=query,onQuery={query=it},
    compact=header.compact,onExpand={header.expand()},reorder=reorder,
    onSource={sourcePicker=true},onEdit={edited=folder;editor=true},
    onNewFolder={edited=null;editor=true},sortPicker=sortPicker,
    onSort={if(reorder)reorder=false else sortPicker=true},onSortDismiss={sortPicker=false},
    onSortChoose={store.text("sort",it);sortPicker=false},
    onReorder={store.text("sort","Мой порядок");reorder=true;sortPicker=false;header.expand()},
    onProbeSettings={sortPicker=false;message("probeSettings")},
    onRefresh={message("refresh")},onPing={message("ping")},serverCount=list.size
   )
  }else if(LocalLook.current.nothing){
   NothingNodesHeader(list.size,query,{query=it},runtime.batchRunning,{runtime.pingAll(list)}){
    SubscriptionAddButton{value,scan,manual->ImportIntent.manual=manual;ImportIntent.value=value;ImportIntent.scan=scan;message("addSubscription")}
   }
   NothingCollections(store,{sortPicker=true})
  }else if(nativeMaterial){
   MaterialServersHeader(store,title,folder,query,{query=it},list.size,{sourcePicker=true},{edited=folder;editor=true},{edited=null;editor=true},
    reorder,sortPicker,{if(reorder)reorder=false else sortPicker=true},{sortPicker=false},
    {store.text("sort",it);sortPicker=false},{store.text("sort","Мой порядок");reorder=true;sortPicker=false},
    {sortPicker=false;message("probeSettings")},{message("refresh")},{message("ping")})
  }else{
  Column(Modifier.padding(horizontal=20.dp)){
   Row(Modifier.fillMaxWidth().height(54.dp),verticalAlignment=Alignment.CenterVertically){Row(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).clickable{sourcePicker=true}.padding(vertical=8.dp),verticalAlignment=Alignment.CenterVertically){Txt(title,Modifier.weight(1f,fill=false),size=if(glass)25 else 21,bold=true,maxLines=1);VIcon(Icons.Outlined.ExpandMore,null,Modifier.padding(start=6.dp).size(18.dp))};if(folder!=null)SmallButton(Icons.Outlined.Edit,"Изменить папку"){edited=folder;editor=true};if(!glass)SmallButton(Icons.Outlined.FolderOpen,"Папки"){foldersPicker=true};Box{SmallButton(if(reorder)Icons.Outlined.Done else Icons.Outlined.Sort,if(reorder)"Завершить порядок"else "Сортировка"){if(reorder)reorder=false else sortPicker=true};if(glass)RpcGlassMenu(sortPicker,{sortPicker=false}){listOf("Мой порядок","По пингу","По названию").forEach{option->GMenuItem(option,selected=store.sort==option){store.text("sort",option);sortPicker=false}};GMenuItem("Изменить порядок",Icons.Outlined.SwapVert){store.text("sort","Мой порядок");reorder=true;sortPicker=false};GMenuItem("Настройки проверки",Icons.Outlined.Tune){sortPicker=false;message("probeSettings")}}}}
   val mock=LocalVpnRuntime.current
   Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical=8.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)){
    (listOf("all" to "Подписка","favorites" to "Избранное")+store.folders.map{it.id to it.name}).forEach{(id,name)->Box(Modifier.chrome(CircleShape).clip(CircleShape).background(if(store.collection==id)MaterialTheme.colorScheme.primary.copy(alpha=.15f)else Color.Transparent).clickable{store.text("collection",id)}.padding(horizontal=14.dp,vertical=10.dp)){Txt(name,size=12,bold=store.collection==id)}}
    Box(Modifier.clip(CircleShape).clickable{edited=null;editor=true}.padding(10.dp)){VIcon(Icons.Outlined.CreateNewFolder,"Создать папку",Modifier.size(20.dp))}
   }
   if(store.collection=="all"&&query.isBlank())Panel(Modifier.padding(bottom=10.dp)){Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(5.dp)){
    val meta=store.subscriptions.find{it.name==store.source}
    SubscriptionAllowance(meta,list.size)
   }}
   Row(Modifier.fillMaxWidth().padding(bottom=8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)){
    Box(Modifier.weight(1f)){SearchInput(query,{query=it},"Найти сервер")}
    Box(Modifier.size(48.dp).chrome(if(glass)CircleShape else RoundedCornerShape(14.dp)).glassClip(if(glass)CircleShape else RoundedCornerShape(14.dp)).clickable{message("refresh")}.semantics{contentDescription=L10n.text("Обновить подписку")},contentAlignment=Alignment.Center){if(runtime.refreshing==store.source)AppActivityIndicator(Modifier.size(18.dp),strokeWidth=2.dp)else VIcon(Icons.Outlined.Refresh,null,Modifier.size(22.dp))}
    Box(Modifier.size(48.dp).chrome(if(glass)CircleShape else RoundedCornerShape(14.dp)).glassClip(if(glass)CircleShape else RoundedCornerShape(14.dp)).clickable{message("ping")}.semantics{contentDescription=if(runtime.batchRunning)"Остановить проверку серверов"else "Проверить все серверы"},contentAlignment=Alignment.Center){if(runtime.batchRunning)Box(Modifier.size(14.dp).background(MaterialTheme.colorScheme.onSurface,RoundedCornerShape(3.dp)))else PingSignalIcon()}
   }
   if(runtime.batchRunning||runtime.batchDone>0)Row(Modifier.fillMaxWidth().padding(bottom=6.dp),verticalAlignment=Alignment.CenterVertically){Txt("Проверено ${runtime.batchDone} из ${runtime.batchTotal}",Modifier.weight(1f),size=11,secondary=true);Box(Modifier.clip(CircleShape).clickable{message("probeSettings")}.padding(8.dp)){Txt("Настроить",size=12,color=MaterialTheme.colorScheme.primary)}}
  }
  }
  key(query,store.source,store.collection,store.sort){
  LazyColumn(Modifier.weight(1f).padding(horizontal=if(nativeMaterial)0.dp else if(nothingStyle)16.dp else 20.dp).then(if(glass)Modifier.nestedScroll(headerConnection)else Modifier),state=serverListState,contentPadding=PaddingValues(bottom=12.dp+LocalFloatingDockInset.current)){
   if(expressive&&list.isNotEmpty()&&query.isBlank())item {
    val fastest=list.mapNotNull{server->runtime.pings[server.id]?.takeIf{it>=0}?.let{server to it}}.minByOrNull{it.second}
    Box(Modifier.padding(horizontal=16.dp)){ExpressiveAuto(fastest?.first?.name,fastest?.second,runtime.batchRunning){runtime.pingAll(list,autoChoose=true)}}
   }
   if(nothingStyle&&list.isNotEmpty()&&query.isBlank())item {
    val fastest=list.mapNotNull{server->(runtime.pings[server.id]?:server.ping)?.takeIf{it>=0}?.let{server to it}}.minByOrNull{it.second}
    NothingFastest(fastest?.first,fastest?.second,runtime.batchRunning){runtime.pingAll(list,autoChoose=true,onWinner={message("connectFastest")})}
   }
   if(list.isEmpty())item{Column(Modifier.padding(vertical=32.dp)){Txt("Серверов пока нет",size=21,bold=true);Txt(if(query.isNotBlank())"Попробуйте другой запрос"else "Обновите подписку или выберите другую",Modifier.padding(top=8.dp),size=14,secondary=true)}}
   if(nothingStyle)groups.forEach{group->
    val entries=if(store.collection=="all")list.filter{it.source==group}else list
    val open=query.isNotBlank()||group !in collapsed
    item(key="subscription:$group"){
     val subscription=store.subscriptions.find{it.name==group}
     NothingSubscriptionCard(group,subscription,entries.size,open,runtime.refreshing==group,
      if(subscription!=null&&SecureLinks.load(store.appContext,group)!=null){{runtime.refresh(group)}}else null,
      {collapsed=ArrayList(if(open)collapsed+group else collapsed-group)},if(subscription!=null){{subscriptionMenu=group}}else null)
    }
    if(open)items(entries,key={it.id}){s->
     NothingServerRow(s,s.id==store.selected,Modifier.animateItem(),{runtime.selectServer(s.id)}){
      if(reorder){NothingButton(Icons.Outlined.ArrowUpward,"Выше ${s.name}"){store.move(s.id,-1)};NothingButton(Icons.Outlined.ArrowDownward,"Ниже ${s.name}"){store.move(s.id,1)}}else{
       Box(Modifier.size(44.dp).clickable{runtime.ping(s.id)}.semantics{contentDescription=L10n.text("Проверить ${s.name}")},contentAlignment=Alignment.Center){if(s.id in runtime.checking)AppActivityIndicator(Modifier.size(16.dp),strokeWidth=2.dp)else runtime.pings[s.id]?.let{NothingServerPing(it)}?:Txt("—",size=16,secondary=true)}
       NothingButton(Icons.Outlined.MoreHoriz,"Действия ${s.name}"){menu=s}
      }
     }
    }
   }else items(list,key={it.id}){s->
    if(nativeMaterial){
     val dragModifier=Modifier.pointerInput(s.id){detectDragGesturesAfterLongPress(onDragStart={dragId=s.id;dragY=0f;store.text("sort","Мой порядок")},onDragEnd={dragId=null;dragY=0f},onDragCancel={dragId=null;dragY=0f}){change,amount->change.consume();dragY+=amount.y;val threshold=with(density){80.dp.toPx()};if(kotlin.math.abs(dragY)>threshold){val delta=if(dragY>0)1 else -1;store.move(s.id,delta);dragY-=threshold*delta}}}
     MaterialServerListItem(s,s.id==store.selected,Modifier.animateItem(),dragModifier,{runtime.selectServer(s.id)},s.id in runtime.checking,{ProbeBadge(s.id,store,runtime)},{message("ping:${s.id}")},{menu=s},reorder,{store.move(s.id,-1)},{store.move(s.id,1)})
     HorizontalDivider(Modifier.padding(start=72.dp),color=MaterialTheme.colorScheme.outlineVariant.copy(alpha=.45f))
    }else{
    Row(Modifier.fillMaxWidth().animateItem().height(58.dp).clip(RoundedCornerShape(if(glass)13.dp else 18.dp)).background(if(s.id==store.selected)MaterialTheme.colorScheme.onSurface.copy(alpha=if(glass).08f else .05f)else Color.Transparent).clickable{runtime.selectServer(s.id)}.padding(start=10.dp,end=0.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
     Box(Modifier.pointerInput(s.id){detectDragGesturesAfterLongPress(onDragStart={dragId=s.id;dragY=0f;store.text("sort","Мой порядок")},onDragEnd={dragId=null;dragY=0f},onDragCancel={dragId=null;dragY=0f}){change,amount->change.consume();dragY+=amount.y;val threshold=with(density){58.dp.toPx()};if(kotlin.math.abs(dragY)>threshold){val delta=if(dragY>0)1 else -1;store.move(s.id,delta);dragY-=threshold*delta}}}){Flag(s.flag)};ServerIdentity(s,Modifier.weight(1f),selected=s.id==store.selected,onSelect={runtime.selectServer(s.id)})
     if(reorder){SmallButton(Icons.Outlined.ArrowUpward,"Выше ${s.name}"){store.move(s.id,-1)};SmallButton(Icons.Outlined.ArrowDownward,"Ниже ${s.name}"){store.move(s.id,1)}}else{if(s.id==store.selected)VIcon(Icons.Outlined.Check,"Выбран",Modifier.size(16.dp),MaterialTheme.colorScheme.primary);Box(Modifier.size(48.dp).clip(CircleShape).clickable{message("ping:${s.id}")}.semantics{contentDescription=L10n.text("Проверить ${s.name}")},contentAlignment=Alignment.Center){if(s.id in runtime.checking)AppActivityIndicator(Modifier.size(14.dp),strokeWidth=1.5.dp)else ProbeBadge(s.id,store,runtime)};Box{if(glass)GIconButton(Icons.Outlined.MoreHoriz,"Действия ${s.name}",{menu=s},chrome=false)else SmallButton(Icons.Outlined.MoreHoriz,"Действия ${s.name}"){menu=s};if(glass)RpcGlassMenu(menu?.id==s.id,{menu=null}){
 GMenuItem("Проверить сервер",Icons.Outlined.NetworkCheck){runtime.ping(s.id);menu=null}
 if(runtime.reports[s.id]!=null||runtime.failures[s.id]!=null)GMenuItem("Результат проверки",Icons.Outlined.Info){reportServer=s;menu=null}
 GMenuItem("Переименовать",Icons.Outlined.Edit){renameServer=s;menu=null}
 GMenuItem("Редактировать JSON",Icons.Outlined.Code){jsonServer=s;menu=null}
 GMenuItem(if(s.id in store.favorites)"Убрать из избранного"else "В избранное",Icons.Outlined.StarOutline){store.favorite(s.id);menu=null}
 store.folders.forEach{f->GMenuItem(f.name,Icons.Outlined.FolderOpen,selected=s.id in f.servers){store.saveFolder(f.id,f.name,if(s.id in f.servers)f.servers-s.id else f.servers+s.id);menu=null}}
 GMenuItem("Новая папка",Icons.Outlined.CreateNewFolder){edited=Folder("","",listOf(s.id));editor=true;menu=null}
 GMenuItem("Удалить сервер",Icons.Outlined.DeleteOutline,destructive=true){deleteServer=s;menu=null}
}}}
    }
    }
    if(glass)HorizontalDivider(Modifier.padding(start=52.dp),thickness=.5.dp,color=MaterialTheme.colorScheme.onSurface.copy(alpha=.09f))
   }
  }
  }
 }
 if(sourcePicker)SubscriptionPicker(store,{sourcePicker=false},{sourcePicker=false;message("addSubscription")})
 if(info){val subscription=store.subscriptions.find{it.name==store.source};AppDialog(store.source,{info=false}){
  SettingRow("Срок действия",value=subscription?.expiresAt?.let{java.text.DateFormat.getDateInstance().format(java.util.Date(it))}?:"Не указан")
  SettingRow("Осталось дней",value=subscription?.expiresAt?.let{daysRemaining(it).toString()}?:"Не указано")
  SettingRow("Трафик",value=subscription?.limitBytes?.let{"${formatTraffic(subscription.usedBytes?:0)} / ${formatTraffic(it)}"}?:"Не указан")
  subscription?.providerMessage?.let{Txt(it,size=13,maxLines=8)}
 }}
 if(sortPicker&&!glass)AppDialog("Сортировка",{sortPicker=false}){SettingRow("Настройки проверки",onClick={sortPicker=false;message("probeSettings")});listOf("Мой порядок","По пингу","По названию").forEach{option->ChoiceRow(option,store.sort==option,{store.text("sort",option);sortPicker=false})};Action("Изменить порядок",Modifier.fillMaxWidth()){store.text("sort","Мой порядок");reorder=true;sortPicker=false}}
 if(foldersPicker&&!glass)AppDialog("Мои папки",{foldersPicker=false}){
  ChoiceRow("${store.source}",store.collection=="all",{store.text("collection","all");foldersPicker=false})
  ChoiceRow("Избранное",store.collection=="favorites",{store.text("collection","favorites");foldersPicker=false})
  store.folders.forEach{f->SettingRow(f.name,"${f.servers.size} серверов",onClick={store.text("collection",f.id);foldersPicker=false},trailing={SmallButton(Icons.Outlined.MoreHoriz,"Редактировать ${f.name}"){edited=f;editor=true;foldersPicker=false}})}
  Action("Создать папку",Modifier.fillMaxWidth()){edited=null;editor=true;foldersPicker=false}
 }
 SubscriptionActions(store,subscriptionMenu,{subscriptionMenu=null})
 menu?.takeIf{nothingStyle}?.let{s->
  NothingDialog(nothingDisplayName(s.name),{menu=null}){
   val c=MaterialTheme.colorScheme
   val shape=RoundedCornerShape(18.dp)
   Txt(listOf(s.protocol,s.source).filter{it.isNotBlank()}.joinToString(" · "),Modifier.padding(horizontal=8.dp),size=12,secondary=true,maxLines=2)
   Column(Modifier.clip(shape).background(c.surfaceContainerLow)){
    NothingRow("Проверить сервер",icon=Icons.Outlined.NetworkCheck,onClick={runtime.ping(s.id);menu=null})
    NothingRow("Переименовать",icon=Icons.Outlined.Edit,onClick={renameServer=s;menu=null})
    NothingRow("Редактировать JSON",icon=Icons.Outlined.Code,onClick={jsonServer=s;menu=null})
    NothingRow(if(s.id in store.favorites)"Убрать из избранного"else"В избранное",icon=Icons.Outlined.StarOutline,onClick={store.favorite(s.id);menu=null})
   }
   val report=runtime.failures[s.id]?:runtime.reports[s.id]
   if(!report.isNullOrBlank())Txt(report,Modifier.padding(horizontal=8.dp),size=12,maxLines=8,color=if(s.id in runtime.failures)c.error else c.onSurfaceVariant)
   Txt("Папки",Modifier.padding(start=8.dp,top=4.dp),size=12,bold=true)
   Column(Modifier.clip(shape).background(c.surfaceContainerLow)){
    store.folders.forEach{f->ChoiceRow(f.name,s.id in f.servers,{store.saveFolder(f.id,f.name,if(s.id in f.servers)f.servers-s.id else f.servers+s.id)})}
    NothingRow("Новая папка",icon=Icons.Outlined.Add,onClick={edited=Folder("","",listOf(s.id));editor=true;menu=null})
   }
   Row(Modifier.fillMaxWidth().clip(shape).clickable{deleteServer=s;menu=null}.heightIn(min=52.dp).padding(horizontal=14.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
    Icon(Icons.Outlined.DeleteOutline,null,tint=c.error);Txt("Удалить сервер",size=15,color=c.error)
   }
  }
 }
 menu?.takeIf{!glass&&!nothingStyle}?.let{s->AppDialog(if(nothingStyle)nothingDisplayName(s.name)else s.name,{menu=null}){runtime.reports[s.id]?.let{Txt(it,size=13,maxLines=12)};runtime.failures[s.id]?.let{Txt(it,size=13,color=MaterialTheme.colorScheme.error)};SettingRow("Проверить сервер",onClick={runtime.ping(s.id);menu=null});SettingRow("Переименовать",onClick={renameServer=s;menu=null});SettingRow("Редактировать JSON",onClick={jsonServer=s;menu=null});SettingRow("Удалить сервер",onClick={deleteServer=s;menu=null},trailing={VIcon(Icons.Outlined.DeleteOutline,null,tint=MaterialTheme.colorScheme.error)});ChoiceRow(if(s.id in store.favorites)"Убрать из избранного"else "В избранное",s.id in store.favorites,{store.favorite(s.id);menu=null});store.folders.forEach{f->ChoiceRow(f.name,s.id in f.servers,{store.saveFolder(f.id,f.name,if(s.id in f.servers)f.servers-s.id else f.servers+s.id)})};Action("Новая папка",Modifier.fillMaxWidth()){edited=Folder("","",listOf(s.id));editor=true;menu=null}}}
 reportServer?.let{s->AppDialog("Результат проверки",{reportServer=null}){runtime.reports[s.id]?.let{Txt(it,size=13,maxLines=20)};runtime.failures[s.id]?.let{Txt(it,size=13,color=MaterialTheme.colorScheme.error)}}}
 renameServer?.let{server->ServerRenameDialog(server,store){renameServer=null}}
 deleteServer?.let{server->RpcAlert(title="Удалить сервер?",message=server.name,confirmLabel="Удалить",destructive=true,onDismiss={deleteServer=null},onConfirm={store.deleteServer(server.id);deleteServer=null})}
}

@Composable fun MiniAction(label:String,icon:androidx.compose.ui.graphics.vector.ImageVector,modifier:Modifier=Modifier,onClick:()->Unit){
 Row(modifier.height(40.dp).chrome(CircleShape).clip(CircleShape).clickable(onClick=onClick).padding(horizontal=12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.Center){VIcon(icon,null,Modifier.size(16.dp),MaterialTheme.colorScheme.primary);Txt(label,Modifier.padding(start=7.dp),size=12,color=MaterialTheme.colorScheme.primary,maxLines=1)}
}

@Composable fun FolderWorkspace(store:UiStore,folder:Folder?,dismiss:()->Unit){
 var name by remember(folder){mutableStateOf(folder?.name.orEmpty())};var selected by remember(folder){mutableStateOf(folder?.servers.orEmpty().toSet())};var query by rememberSaveable{mutableStateOf("")};var source by rememberSaveable{mutableStateOf("Все подписки")};var chooseSource by remember{mutableStateOf(false)}
 var onlySelected by rememberSaveable{mutableStateOf(false)}
 val matches=demoServers.filter{(source=="Все подписки"||it.source==source)&&(!onlySelected||it.id in selected)&&(query.isBlank()||it.name.contains(query.trim(),ignoreCase=true))};val allSelected=matches.isNotEmpty()&&matches.all{it.id in selected}
 BackHandler{dismiss()}
 Column(Modifier.fillMaxSize().imePadding()){
  PageHeader(if(folder?.id.isNullOrEmpty())"Новая папка"else "Изменить папку",back=dismiss)
  Column(Modifier.padding(horizontal=20.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
   AppField(name,{name=it},"Название","Например, для видео")
   SearchInput(query,{query=it},"Текст в названии сервера")
   Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){CollectionChip("Все",!onlySelected){onlySelected=false};CollectionChip("Выбрано · ${selected.size}",onlySelected){onlySelected=true}}
   Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){Box(Modifier.weight(1f).clickable{chooseSource=true}.padding(vertical=10.dp)){Txt(source+" ⌄",size=13,secondary=true)};Box(Modifier.clip(CircleShape).clickable{selected=if(allSelected)selected-matches.map{it.id}.toSet()else selected+matches.map{it.id}}.padding(10.dp)){Txt(if(allSelected)"Снять все"else "Выбрать все",size=13,color=MaterialTheme.colorScheme.primary)}}
  }
  LazyColumn(Modifier.weight(1f).padding(horizontal=20.dp)){
   items(matches,key={it.id}){s->Row(Modifier.fillMaxWidth().height(58.dp).clip(RoundedCornerShape(14.dp)).clickable{selected=if(s.id in selected)selected-s.id else selected+s.id}.padding(horizontal=8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
    Flag(s.flag);Column(Modifier.weight(1f)){Txt(s.name,size=14,maxLines=1);Txt(s.source,size=11,secondary=true)}
    Box(Modifier.size(25.dp).border(if(s.id in selected)0.dp else 1.dp,MaterialTheme.colorScheme.outlineVariant,CircleShape).background(if(s.id in selected)MaterialTheme.colorScheme.primary else Color.Transparent,CircleShape),contentAlignment=Alignment.Center){if(s.id in selected)VIcon(Icons.Outlined.Check,null,Modifier.size(17.dp),MaterialTheme.colorScheme.onPrimary)}
   }}
  }
  Column(Modifier.padding(horizontal=20.dp,vertical=12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
   Action(if(selected.isEmpty())"Сохранить папку"else "Сохранить · ${selected.size}",Modifier.fillMaxWidth(),name.isNotBlank()){val ordered=folder?.servers.orEmpty().filter{it in selected}+demoServers.map{it.id}.filter{it in selected&&it !in folder?.servers.orEmpty()};store.saveFolder(folder?.id?.takeIf{it.isNotEmpty()},name,ordered);dismiss()}
   if(!folder?.id.isNullOrEmpty())Box(Modifier.fillMaxWidth().clickable{store.removeFolder(folder!!.id);dismiss()}.padding(8.dp),contentAlignment=Alignment.Center){Txt("Удалить папку",size=14,color=MaterialTheme.colorScheme.error)}
  }
 }
 if(chooseSource)AppDialog("Выбрать подписку",{chooseSource=false}){(listOf("Все подписки")+store.subscriptions.map{it.name}).forEach{option->ChoiceRow(option,source==option,{source=option;chooseSource=false})}}
}

@Composable fun RpcSettings(store:UiStore,open:(String)->Unit){
 if(LocalLook.current.nothing){NothingSettings(store,open);return}
 val glass=LocalLook.current.glass
 if(glass){GlassSettings(LocalVpnRemote.current!!,"",open);return}
 Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal=20.dp).padding(bottom=24.dp),verticalArrangement=Arrangement.spacedBy(if(glass)14.dp else 20.dp)){
  Txt("Настройки",Modifier.padding(top=if(LocalLook.current.nothing)16.dp else if(glass)8.dp else 22.dp,bottom=4.dp),size=34,bold=true)
  if(glass){
   Panel{SettingRow("Оформление",icon=Icons.Outlined.Palette,value="Glassy",onClick={open("appearance")})}
   GroupCaption("Подключение")
   Panel{SettingRow("Режим подключения",icon=Icons.Outlined.PowerSettingsNew,value=store.backend,onClick={open("connection")});Sep();SettingRow("Маршрутизация",icon=Icons.Outlined.AltRoute,value=store.mode,onClick={open("tunnel")});Sep();SettingRow("DNS",icon=Icons.Outlined.Language,onClick={open("dns")})}
   GroupCaption("Правила")
   Panel{SettingRow("Исключения и блокировка",icon=Icons.Outlined.Block,onClick={open("rules")})}
   GroupCaption("Приложение")
   Panel{SettingRow("Диагностика",icon=Icons.Outlined.NetworkCheck,onClick={open("diagnostics")})}
  }else{
   ExpressiveSegment("Режим",listOf("tun" to "TUN","both" to "TUN + SOCKS","proxy" to "SOCKS"),store.connectionOutput){if(it!="proxy"||!store.killSwitch)store.text("connectionOutput",it)else open("kill")}
   ExpressiveSegment("Маршрутизация",listOf("Авто" to "Авто","Полный" to "Всё в VPN","Обход РФ" to "Обход РФ","Белый список" to "Свои"),store.mode){store.text("mode",it)}
   Panel{SettingRow("Оформление",icon=Icons.Outlined.Palette,value=if(LocalLook.current.hyper)"HyperOS"else"Material",onClick={open("appearance")})}
   Txt("Сеть",size=15,bold=true)
   Panel{SettingRow("Маршрутизация",icon=Icons.Outlined.AltRoute,value=store.mode,onClick={open("tunnel")});Sep();SettingRow("DNS",icon=Icons.Outlined.Language,value=DnsProfiles.label(store),onClick={open("dns")});Sep();SettingRow("Подключение",icon=Icons.Outlined.PowerSettingsNew,value=store.backend,onClick={open("connection")});Sep();SettingRow("Раздача VPN",icon=Icons.Outlined.WifiTethering,onClick={open("lan-sharing")})}
   Panel{ExpertModeToggle(store);if(store.expert){Sep();SettingRow("Открыть подробные настройки",icon=Icons.Outlined.Tune,onClick={open("advanced")})}}
   Txt("Ваши правила",size=15,bold=true)
   Panel{SettingRow("Исключения и блокировка",icon=Icons.Outlined.Block,value=if(store.rules.isEmpty())null else "${store.rules.size}",onClick={open("rules")})}
   Txt("Подписки",size=15,bold=true)
   Panel{SettingRow("Спуфер",icon=Icons.Outlined.PhoneAndroid,onClick={open("spoofer")});Sep();SettingRow("Проверка серверов",icon=Icons.Outlined.NetworkCheck,onClick={open("probe")})}
   Txt("Интерфейс",size=15,bold=true)
   Panel{LanguageChoiceRow()}
   Txt("Приложение",size=15,bold=true)
   Panel{SettingRow("Обновления",icon=Icons.Outlined.Refresh,onClick={open("updates")});Sep();SettingRow("Шторка и уведомления",icon=Icons.Outlined.Notifications,onClick={open("controls")});Sep();SettingRow("Диагностика",icon=Icons.Outlined.NetworkCheck,onClick={open("diagnostics")});Sep();SettingRow("О приложении",icon=Icons.Outlined.Info,onClick={open("about")})}

  }
 }
}

@Composable fun GroupCaption(label:String){Txt(label,Modifier.padding(start=16.dp,top=6.dp),size=12,secondary=true)}

@Composable fun VpnDetails(page:String,store:UiStore,back:()->Unit,message:(String)->Unit){
 val clipboard=LocalClipboardManager.current
 var dnsEditor by remember{mutableStateOf(false)};var dnsInput by remember{mutableStateOf(store.dnsAddress)}
 val title=mapOf("advanced" to "Подробные настройки","advanced/routing" to "Маршрутизация","advanced/connection" to "Подключение","advanced/dns" to "DNS","advanced/packets" to "Фрагментация и шумы","split" to "Раздельное туннелирование","apps" to "Приложения","kill" to "Kill switch","tunnel" to "Маршрутизация","dns" to "DNS","connection" to "Подключение","rules" to "Исключения","appearance" to "Оформление","diagnostics" to "Диагностика","home-style" to "Главный экран","spoofer" to "Спуфер","language" to "Язык","updates" to "Обновления","probe" to "Проверка серверов","controls" to "Управление VPN","lan-sharing" to "Раздача VPN","fonts" to "Шрифт","material-elements" to "Стиль Material 3","about" to "О приложении")[page]?:"Настройки"
 val body:@Composable ColumnScope.()->Unit={
   when(page){
    "advanced/identity","advanced","advanced/routing","advanced/connection","advanced/dns","advanced/packets"->ExpertSettings(page,store){message("open:$it")}
    "lan-sharing"->LanSharingSettings(store)
    "fonts"->FontSettings(store)
    "material-elements"->MaterialElementSettings(store){message("open:$it")}
    "about"->AboutSettings()
    "home-style"->HomeStyleSettings(store)
    "spoofer"->SpooferSettings(store)
    "language"->LanguageSettings()
    "updates"->AppUpdateSettings()
    "controls"->VpnControlSettings(store)
    "probe"->ProbeSettings(store)
    "appearance"->RpcAppearance(store){message("open:$it")}
    "tunnel"->{Panel{listOf("Полный" to "Весь интернет через VPN","Авто" to "Правила выбранной подписки","Обход РФ" to "Российские сервисы напрямую","Белый список" to "Разрешённые сервисы напрямую").forEachIndexed{i,(label,detail)->if(i>0)Sep();ChoiceRow(label,store.mode==label,{store.text("mode",label)},detail)}};Panel{SettingRow("Локальная сеть",icon=Icons.Outlined.Wifi,subtitle="Напрямую, без VPN",trailing={AppSwitch(store.localNetwork){store.toggle("lan",it)}});Sep();SettingRow("Раздельное туннелирование",icon=Icons.Outlined.Apps,onClick={message("open:split")});Sep();SettingRow("Kill switch",icon=Icons.Outlined.VpnKey,onClick={message("open:kill")})};GroupCaption("Дополнительно");RoutingIpSettings(store)}
    "connection"->{Panel{SettingChoice("Выход трафика",listOf("tun" to "Туннель","both" to "Туннель + SOCKS5","proxy" to "Только SOCKS5"),store.connectionOutput){if(it=="proxy"&&store.killSwitch)message("Отключите Kill switch для режима SOCKS5")else store.text("connectionOutput",it)};if(store.localProxy){Sep();SettingRow("Локальный SOCKS5",value="127.0.0.1:10808",onClick={clipboard.setText(androidx.compose.ui.text.AnnotatedString("127.0.0.1:10808"))})}};if(!store.proxyOnly)Panel{ChoiceRow("Обычный VPN",store.backend=="Обычный",{store.text("backend","Обычный")},"Стандартное подключение Android");Sep();ChoiceRow("Скрытый · Root",store.backend=="Root",{if(store.killSwitch)message("Отключите Kill switch для root-режима")else store.text("backend","Root")},"Без системного VPN-подключения")}}
    "dns"->DnsSettings(store)
    "split"->SplitSettings(store){message("open:$it")}
    "apps"->SplitAppSettings(store)
    "kill"->KillSettings(store)

    "rules"->RulesPage(store){message("services")}
    "diagnostics"->VpnDiagnostics(store)
   }
 }
 if(LocalLook.current.hyper)HyperDetailFrame(title,back,body)else Column(Modifier.fillMaxSize()){
  PageHeader(title,back=back)
  Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal=20.dp).padding(bottom=24.dp),verticalArrangement=Arrangement.spacedBy(16.dp),content=body)
 }
 if(dnsEditor)AppDialog("Свой DNS",{dnsEditor=false}){AppField(dnsInput,{dnsInput=it},"IP или HTTPS-адрес","1.1.1.1");Action("Сохранить",Modifier.fillMaxWidth(),runCatching{DnsAddress.normalize(dnsInput)}.isSuccess){store.text("dnsAddress",DnsAddress.normalize(dnsInput));store.text("dns","Свой DNS");dnsEditor=false}}
}

@Composable fun RpcAppearance(store:UiStore,open:(String)->Unit={}){
 if(LocalLook.current.hyper){HyperAppearanceSettings(store,open);return}
 if(LocalLook.current.nothing){NothingAppearance(store,open);return}
 if(!LocalLook.current.glass){MaterialAppearanceSettings(store,open);return}

 var colorPrompt by remember{mutableStateOf(false)};var hex by remember{mutableStateOf(store.accent.takeIf{it!="system"}?:"#007AFF")}
 Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(12.dp)){DesignTile("Material",false,store.design=="material",Modifier.weight(1f)){store.text("design","material")};DesignTile("Glassy",true,store.design=="glassy",Modifier.weight(1f)){store.text("design","glassy")}}
 if(!LocalLook.current.glass){Panel{SettingRow("Шрифт",value=appFontLabel(store),onClick={open("fonts")})}}
 Panel{SettingRow("Главный экран",icon=Icons.Outlined.Home,onClick={open("home-style")})}
 GroupCaption("Цветовая тема")
 Panel{listOf("light" to "Светлая","dark" to "Тёмная","system" to "Как в системе").forEachIndexed{i,(key,label)->if(i>0)Sep();ChoiceRow(label,store.theme==key,{store.text("theme",key)})}}
 GroupCaption("Акцент")
 Panel{SettingRow("Цвет системы",trailing={RpcToggle(store.accent=="system"){store.text("accent",if(it)"system"else "#007AFF")}});Row(Modifier.fillMaxWidth().padding(16.dp),horizontalArrangement=Arrangement.SpaceEvenly){listOf("#007AFF","#30B85A","#AF52DE","#FF9500","#8E8E93").forEach{hexColor->Box(Modifier.size(38.dp).clip(CircleShape).background(Color(android.graphics.Color.parseColor(hexColor))).clickable{store.text("accent",hexColor)},contentAlignment=Alignment.Center){if(store.accent==hexColor)VIcon(Icons.Outlined.Check,"Выбран",Modifier.size(18.dp),Color.White)}}};SettingRow("Свой цвет",value=store.accent.takeIf{it!="system"},onClick={colorPrompt=true})}
 if(LocalLook.current.glass){GroupCaption("LIQUID GLASS");Panel{Row(Modifier.fillMaxWidth().padding(12.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)){listOf("Clear","Blur","Frosted").forEach{label->Box(Modifier.weight(1f)){CollectionChip(label,store.liquid==label){store.text("liquid",label)}}}};Column(Modifier.padding(horizontal=16.dp)){Txt("Размытие",size=14);AppSlider(store.blur,{store.number("blur",it)},0f..36f,"Размытие");Txt("Преломление",size=14);AppSlider(store.refraction,{store.number("refraction",it)},0f..24f,"Преломление");Spacer(Modifier.height(8.dp))}}}
 Panel{SettingRow("Меньше движения",trailing={RpcToggle(store.reduceMotion){store.toggle("motion",it)}})}
 if(colorPrompt)AppDialog("Свой цвет",{colorPrompt=false}){AppField(hex,{hex=it},"HEX","#007AFF");Action("Применить",Modifier.fillMaxWidth(),Regex("#[0-9A-Fa-f]{6}").matches(hex)){store.text("accent",hex);colorPrompt=false}}
}

@Composable internal fun PingSignalIcon(){
 val color=MaterialTheme.colorScheme.onSurface
 Canvas(Modifier.size(22.dp)){
  val w=size.width/7f
  for(i in 0..3){val h=size.height*(.25f+i*.22f);drawRoundRect(color,androidx.compose.ui.geometry.Offset(i*w*1.7f,size.height-h),androidx.compose.ui.geometry.Size(w,h),androidx.compose.ui.geometry.CornerRadius(w/2))}
 }
}

@Composable fun SubscriptionAddButton(open:(String,Boolean,Boolean)->Unit){
 var expanded by remember{mutableStateOf(false)}
 val clipboard=LocalClipboardManager.current
 Box{
  if(LocalLook.current.nothing)NothingRoundButton(Icons.Outlined.Add,"Добавить подписку"){open("",false,false)}else if(LocalLook.current.glass)GIconButton(Icons.Outlined.Add,"Добавить подписку",{expanded=true})else IconButton(onClick={expanded=true}){Icon(Icons.Outlined.Add,"Добавить подписку")}
  val choices=listOf(
   Triple("Вставить ссылку",Icons.Outlined.ContentPaste,{open(clipboard.getText()?.text.orEmpty().trim(),false,false)}),
   Triple("Сканировать QR-код",Icons.Outlined.QrCodeScanner,{open("",true,false)}),
   Triple("Ввести ссылку",Icons.Outlined.Link,{open("",false,false)}),
   Triple("Добавить сервер",Icons.Outlined.Add,{open("",false,true)})
  )
  fun choose(action:()->Unit){expanded=false;action()}
  when{
   LocalLook.current.glass->SubscriptionImportMenu(expanded,{expanded=false}){choices.forEach{(label,icon,action)->GMenuItem(label,icon){choose(action)}}}
   LocalLook.current.nothing->if(expanded)NothingDialog("Добавить",{expanded=false}){choices.forEachIndexed{i,(label,icon,action)->
    NothingRow(label,value="0${i+1}",icon=icon,onClick={choose(action)})
   }}
   else->DropdownMenu(expanded,{expanded=false}){choices.forEach{(label,icon,action)->
    DropdownMenuItem(text={LocalizedText(label)},leadingIcon={Icon(icon,null)},onClick={choose(action)})
   }}
  }
 }
}

object ImportIntent{var value="";var scan=false;var manual=false}

@Composable fun ProbeBadge(id:String,store:UiStore,runtime:VpnRuntime){
 val alive=runtime.pings[id]!=null
 val failed=runtime.failures[id]!=null
 if(runtime.reports[id]?.startsWith("Частичный")==true){Txt("Част.",size=11,color=MaterialTheme.colorScheme.tertiary);return}
 if(store.preference("probeDisplay","latency")=="alive"){
  if(alive||failed)VIcon(if(alive)Icons.Outlined.Check else Icons.Outlined.Close,if(alive)"Доступен"else"Нет ответа",Modifier.size(18.dp),tint=if(alive)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)else Txt("—",size=12,secondary=true)
 }else Txt(runtime.pings[id]?.let{"$it мс"}?:if(failed)"Нет"else"—",size=11,secondary=!failed,color=if(failed)MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
}
