package dev.ewnry.svc

import com.kyant.backdrop.backdrops.layerBackdrop

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.*
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.*
import kotlinx.coroutines.launch
import kotlin.math.*

class MainActivity:ComponentActivity(){
 override fun onNewIntent(intent:android.content.Intent){super.onNewIntent(intent);setIntent(intent);if(intent.action==VpnControl.CONNECT_UI)VpnLaunchRequest.connect()}
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);L10n.refresh(this);if(intent.action==VpnControl.CONNECT_UI)VpnLaunchRequest.connect();enableEdgeToEdge();setContent{val context=LocalContext.current;val store=remember{UiStore(context)};AppDesign(store){MainApp(store)}}}
}

@Composable fun MainApp(store:UiStore){
 val scope=rememberCoroutineScope();val appContext=LocalContext.current;val mock=remember{VpnRuntime(scope,appContext,store)}
 val notificationPermission=rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()){granted->if(granted)VpnControl.showNotification(appContext,VpnStatus.state.value)}
 val permission=rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()){if(it.resultCode==android.app.Activity.RESULT_OK)mock.toggle(store.selected)}
 LaunchedEffect(mock.state){if(mock.state=="connected"&&androidx.core.content.ContextCompat.checkSelfPermission(appContext,android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED)notificationPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS)}
 var profilesReady by remember{mutableStateOf(false)}
 LaunchedEffect(store){store.loadProfiles();profilesReady=true}
 fun toggleConnection(){
  if(!profilesReady||mock.state in listOf("connecting","stopping"))return
  val request=if(store.needsVpnPermission&&mock.state!="connected")android.net.VpnService.prepare(appContext)else null
  if(request!=null)permission.launch(request)else mock.toggle(store.selected)
 }
 val externalConnect by VpnLaunchRequest.requests.collectAsState()
 LaunchedEffect(externalConnect,profilesReady){if(externalConnect>0&&profilesReady){VpnLaunchRequest.requests.value=0;val request=android.net.VpnService.prepare(appContext);if(store.needsVpnPermission&&request!=null)permission.launch(request)else mock.toggle(store.selected)}}
 AppUpdateUi()
 PackageMigrationUi()
 CompositionLocalProvider(LocalVpnRuntime provides mock){
 var tab by rememberSaveable{mutableIntStateOf(0)};var page by rememberSaveable{mutableStateOf("")};var dialog by rememberSaveable{mutableStateOf<String?>(null)}
 var detailedReturn by rememberSaveable{mutableStateOf<String?>(null)}
 val networkBack=remember{mutableStateListOf<String>()}
 fun goBack(){if(page in listOf("split","apps","rules","kill")&&networkBack.isNotEmpty()){page=networkBack.removeAt(networkBack.lastIndex);return};if(detailedReturn!=null&&!page.startsWith("advanced")){page=detailedReturn!!;detailedReturn=null;return};if(page.startsWith("advanced/")){page="advanced";return};if(page=="services"){page="rules";return};if(page.startsWith("appearance/"))page="appearance"else if(page.isNotEmpty())page=""else tab=0}
 BackHandler(page.isNotEmpty()||tab!=0){goBack()}
 var hyperInput by remember{mutableStateOf<Pair<String,Boolean>?>(null)}
 fun hyperTab(next:Int){hyperInput=null;tab=next}
 fun hyperImport(action:String,owner:Int){
  if(tab!=owner||page.isNotEmpty()||action !in setOf("paste","qr","manual"))return
  val clipboard=appContext.getSystemService(android.content.ClipboardManager::class.java)
  val initial=if(action=="paste")clipboard?.primaryClip?.getItemAt(0)?.text?.toString().orEmpty() else ""
  hyperInput=initial to (action=="qr")
 }
 val look=LocalLook.current;val context=LocalContext.current
 LaunchedEffect(look.glass){if(!look.glass&&page.startsWith("appearance/"))page="appearance"}
 DisposableEffect(look.dark){val a=context as? ComponentActivity;a?.let{androidx.core.view.WindowCompat.getInsetsController(it.window,it.window.decorView).apply{isAppearanceLightStatusBars=!look.dark;isAppearanceLightNavigationBars=!look.dark}};onDispose{}}
 val dockContent=com.kyant.backdrop.backdrops.rememberLayerBackdrop()
 val floatingDock=look.glass&&page.isEmpty()&&tab in 1..2
 val hyperFloating=look.hyper&&page.isEmpty()&&store.product=="SVC"
 val dockInset=if(hyperFloating)90.dp+WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()else if(floatingDock)110.dp+WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()else 0.dp
 Column(Modifier.fillMaxSize().statusBarsPadding()){
  if(look.glass&&page.isEmpty())RpcTopBar(store,tab,{page="tunnel"},{dialog="addSubscription"})
  Box(Modifier.weight(1f)){
   Box(Modifier.fillMaxSize().padding(bottom=if(look.glass&&page.isEmpty()&&!floatingDock)94.dp+WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() else 0.dp).then(if(floatingDock)Modifier.layerBackdrop(dockContent,when(LocalRpcLook.current.optimization){2->33L;3->50L;else->0L})else if(hyperFloating)Modifier.layerBackdrop(dockContent) else Modifier)){
   CompositionLocalProvider(LocalFloatingDockInset provides dockInset){
   AnimatedContent(store.product to (if(page.isNotEmpty())page else "tab$tab"),transitionSpec={if(look.reduced)fadeIn(tween(0)) togetherWith fadeOut(tween(0))else if(look.hyper)(fadeIn(tween(350))+slideInVertically(tween(350)){it/70}) togetherWith fadeOut(tween(120)) else if(look.nothing)(fadeIn(tween(220))+slideInVertically(tween(260)){it/28}) togetherWith fadeOut(tween(135)) else (fadeIn(tween(180))+slideInHorizontally(tween(300)){it/12}) togetherWith (fadeOut(tween(120))+slideOutHorizontally(tween(220)){-it/16})},label="page transition"){(product,route)->
    when(route){
     "tab0"->if(look.hyper&&product=="SVC")HyperHome(store,{toggleConnection()},{hyperTab(1)},open={page=it},add={hyperImport(it,0)})else if(product=="SDP")DpiHome(store,{val request=android.net.VpnService.prepare(appContext);if(store.needsVpnPermission&&!VpnControl.active()&&request!=null)permission.launch(request)else mock.toggle(store.selected)},{tab=1},{tab=2})else ConnectionScreen(store,{page="tunnel"},{val request=android.net.VpnService.prepare(appContext);if(store.needsVpnPermission&&mock.state!="connected"&&mock.state!="connecting"&&request!=null)permission.launch(request)else mock.toggle(store.selected)},servers={tab=1},add={dialog="addSubscription"})
     "tab1"->if(look.hyper&&product=="SVC")HyperServers(store){hyperImport(it,1)}else if(product=="SDP")DpiStrategies(store)else ServerHub(store,{action->when{action=="connectFastest"->{tab=0;if(mock.state !in listOf("connected","connecting","stopping"))VpnLaunchRequest.connect()};action=="probeSettings"->page="probe";action=="ping"->mock.pingAll(store.visible(""));action=="refresh"->mock.refresh(store.source);action.startsWith("ping:")->mock.ping(action.substringAfter(":"));else->dialog=action}})
     "services"->ServiceCatalog(store){page="rules"}
     "tab2"->if(look.hyper&&product=="SVC")HyperSettings(store){page=it}else if(product=="SDP")DpiSettings(store,{page=it})else RpcSettings(store,{page=it})
     else->{if(look.glass&&route.startsWith("appearance")){Column(Modifier.fillMaxSize()){Row(Modifier.fillMaxWidth().height(54.dp).padding(horizontal=20.dp),verticalAlignment=Alignment.CenterVertically){GIconButton(Icons.Outlined.ChevronLeft,"Назад",{goBack()});Spacer(Modifier.weight(1f))};when(val sub=route.substringAfter("/","")){"Акцент"->GlassAccentSettings(LocalVpnRemote.current!!);"Главный экран"->Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)){GText("Главный экран",Modifier.padding(bottom=18.dp),size=34,weight=androidx.compose.ui.text.font.FontWeight.Bold);HomeStyleSettings(store)};"Обои"->GlassWallpaperSettings(LocalVpnRemote.current!!);else->GlassAppearance(LocalVpnRemote.current!!,sub){page="appearance/$it"}}}}else VpnDetails(if(route.startsWith("appearance/"))"appearance"else route,store,{goBack()},{if(it=="services")page="services"else if(it.startsWith("open:")){val next=it.removePrefix("open:");if(page in listOf("tunnel","split")&&next in listOf("split","apps","rules","kill"))networkBack.add(page);if(page.startsWith("advanced")&&!next.startsWith("advanced"))detailedReturn=page;page=next}else dialog=it})}
    }
   }
   }
   }
   if(hyperFloating)Box(Modifier.align(Alignment.BottomCenter)){HyperDock(tab,dockContent){hyperTab(it)}}
   if(look.glass&&page.isEmpty())Box(Modifier.align(Alignment.BottomCenter)){CompositionLocalProvider(LocalDockContent provides if(floatingDock)dockContent else null){LiquidNavigation(tab){tab=it}}}
  }
  if(page.isEmpty()&&!look.glass&&!hyperFloating){
   if(look.nothing)NothingDock(tab,{tab=it},store.nothingDock,store.product=="SDP",mock.state,if(profilesReady)({toggleConnection()})else null)
   else LiquidNavigation(tab){tab=it}
  }else if(page.isNotEmpty())Spacer(Modifier.navigationBarsPadding())
 }
 if(mock.error.isNotEmpty())RpcAlert(title=connectionErrorTitle(mock.error)?:"Не удалось выполнить действие",message=if(connectionErrorTitle(mock.error)!=null)mock.error.substringAfter(10.toChar())else mock.error,confirmLabel="Понятно",onDismiss={mock.clearError()},onConfirm={mock.clearError()},alternativeLabel=if(mock.error.contains("сети")||mock.error.contains("DNS")||mock.error.contains("сервер"))"Настройки доступа к сети"else null,onAlternative={mock.clearError();runCatching{context.startActivity(android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,android.net.Uri.parse("package:${context.packageName}")))}})
 hyperInput?.let{(initial,scan)->AddSubscription(store,{hyperInput=null},initial,scan,onAdded={hyperTab(1)})}
 when(dialog){
  "prototype"->RpcAlert(title="Подключение пока недоступно",message="Вы можете выбрать сервер и настроить подключение.",confirmLabel="Понятно",onDismiss={dialog=null},onConfirm={dialog=null})
  "addSubscription"->if(ImportIntent.manual)ManualServerForm(store,{dialog=null;ImportIntent.manual=false},"")else AddSubscription(store,{dialog=null;ImportIntent.value="";ImportIntent.scan=false},ImportIntent.value,ImportIntent.scan)
  "sourcePicker"->SubscriptionPicker(store,{dialog=null},{dialog="addSubscription"})
  "appMenu"->AppDialog("Меню",{dialog=null}){ChoiceRow("Оформление",false,{dialog=null;tab=2;page="appearance"});ChoiceRow("Подключение",false,{dialog=null;tab=2;page="connection"})}
  "ping"->RpcAlert(title="Проверка пока недоступна",message="Задержка появится после проверки соединения.",confirmLabel="Понятно",onDismiss={dialog=null},onConfirm={dialog=null})
  "refresh"->RpcAlert(title="Обновление пока недоступно",message="Текущий список сохранён.",confirmLabel="Понятно",onDismiss={dialog=null},onConfirm={dialog=null})
  "diagnostics"->RpcAlert(title="Пока нет данных",message="Диагностика станет доступна после подключения.",confirmLabel="Понятно",onDismiss={dialog=null},onConfirm={dialog=null})
  else->if(dialog?.startsWith("ping:")==true){val s=demoServers.find{it.id==dialog?.substringAfter(":")};RpcAlert(title=s?.name?:"Проверка сервера",message="Проверка соединения пока недоступна.",confirmLabel="Понятно",onDismiss={dialog=null},onConfirm={dialog=null})}
 }
}

}

@Composable fun PageHeader(title:String,subtitle:String?=null,back:(()->Unit)?=null,actions:@Composable RowScope.()->Unit={}){
 if(LocalLook.current.nothing){NothingHeader(title,subtitle,back,actions);return}
 if(!LocalLook.current.glass&&LocalMaterialUi.current.header=="standard"){MaterialPageHeader(title,subtitle,back,actions);return}
 if(LocalLook.current.glass){
  Column(Modifier.fillMaxWidth().padding(horizontal=20.dp)){
   if(back!=null)Row(Modifier.fillMaxWidth().heightIn(min=54.dp),verticalAlignment=Alignment.CenterVertically){GIconButton(Icons.Outlined.ChevronLeft,"Назад",back);Spacer(Modifier.weight(1f));actions()}
   Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){GText(title,Modifier.weight(1f).padding(top=8.dp,bottom=14.dp),size=34,weight=androidx.compose.ui.text.font.FontWeight.Bold,maxLines=2);if(back==null)actions()}
   if(subtitle!=null)GText(subtitle,Modifier.padding(bottom=12.dp),size=15,secondary=true,maxLines=3)
  };return
 }
 Column(Modifier.fillMaxWidth().padding(horizontal=20.dp)){
  Row(Modifier.fillMaxWidth().height(64.dp),verticalAlignment=Alignment.CenterVertically){if(back!=null)SmallButton(Icons.Outlined.ArrowBack,"Назад",back);Txt(title,Modifier.weight(1f),size=if(LocalLook.current.glass)32 else 30,bold=true);actions()}
  if(subtitle!=null)Txt(subtitle,Modifier.padding(bottom=12.dp),size=13,secondary=true,maxLines=3)
 }
}

@Composable fun Home(store:UiStore,onServers:()->Unit,onTunnel:()->Unit,onConnect:()->Unit){
 val glass=LocalLook.current.glass;val selected=demoServers.find{it.id==store.selected}?:demoServers.first();val c=MaterialTheme.colorScheme
 var preview by rememberSaveable{mutableStateOf("Отключено")};var chooseState by remember{mutableStateOf(false)}
 val busy=preview in listOf("Подключение","Восстановление")
 Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal=24.dp),horizontalAlignment=Alignment.CenterHorizontally){
  Row(Modifier.fillMaxWidth().height(64.dp),verticalAlignment=Alignment.CenterVertically){Txt("VPN",size=28,bold=true);Spacer(Modifier.weight(1f));Txt("Дизайн",Modifier.clip(CircleShape).background(c.primary.copy(alpha=.10f)).padding(horizontal=12.dp,vertical=5.dp),size=12,color=c.primary)}
  Spacer(Modifier.height(32.dp))
  Txt(preview,size=if(glass)28 else 26,bold=true)
  Txt(if(preview=="Подключено")"Пример активного состояния"else if(busy)"Пример процесса подключения"else "Ваше подключение под контролем",Modifier.padding(top=6.dp),size=14,secondary=true)
  Spacer(Modifier.height(32.dp))
  val interactions=remember{androidx.compose.foundation.interaction.MutableInteractionSource()};val pressed by interactions.collectIsPressedAsState();val scale by animateFloatAsState(if(pressed).94f else 1f,spring(.75f,450f),label="power press")
  val shape=if(glass)CircleShape else RoundedCornerShape(58.dp)
  Box(Modifier.size(if(glass)174.dp else 184.dp).graphicsLayer{scaleX=scale;scaleY=scale}.then(if(glass)Modifier.chrome(shape,true)else Modifier.background(if(preview=="Подключено")c.primary else c.primaryContainer,shape)).clip(shape).clickable(interactions,null,onClick=onConnect).semantics{contentDescription=L10n.text("Подключиться")},contentAlignment=Alignment.Center){
   VIcon(Icons.Outlined.PowerSettingsNew,null,Modifier.size(68.dp),if(glass)c.primary else if(preview=="Подключено")c.onPrimary else c.onPrimaryContainer)
  }
  Txt(if(busy)"Отменить"else if(preview=="Подключено")"Отключиться"else "Подключиться",Modifier.padding(top=18.dp),size=18,bold=true)
  Box(Modifier.height(42.dp).width(160.dp),contentAlignment=Alignment.Center){if(busy)WaveProgress()else Box(Modifier.width(32.dp).height(3.dp).background(c.outlineVariant,CircleShape))}
  Row(Modifier.fillMaxWidth().chrome(CircleShape,true).clip(CircleShape).clickable(onClick=onServers).padding(horizontal=16.dp,vertical=15.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
   Flag(selected.flag)
   Column(Modifier.weight(1f)){Txt(selected.name,bold=true);Txt(selected.protocol,size=12,secondary=true)}
   VIcon(Icons.Outlined.ChevronRight,"Выбрать сервер",Modifier.size(20.dp))
  }
  TextButton(onTunnel,Modifier.padding(top=10.dp)){LocalizedText("${store.mode}  ·  ${store.backend}",color=c.onSurfaceVariant);Spacer(Modifier.width(6.dp));VIcon(Icons.Outlined.ExpandMore,null,Modifier.size(16.dp),c.onSurfaceVariant)}
  Spacer(Modifier.height(20.dp))
  TextButton({chooseState=true}){LocalizedText("Посмотреть состояния",fontSize=12.sp,color=c.onSurfaceVariant)}
  Txt("Предпросмотр интерфейса. VPN не включается.",Modifier.padding(bottom=12.dp),size=11,secondary=true,maxLines=2)
 }
 if(chooseState)AppDialog("Состояние для предпросмотра",{chooseState=false}){listOf("Отключено","Подключение","Подключено","Восстановление","Нет сети").forEach{state->ChoiceRow(state,preview==state,{preview=state;chooseState=false})}}
}

@Composable fun WaveProgress(){
 val transition=rememberInfiniteTransition(label="connection progress");val phase by transition.animateFloat(0f,(2*PI).toFloat(),infiniteRepeatable(tween(1500,easing=LinearEasing)),label="wave phase");val c=MaterialTheme.colorScheme
 Canvas(Modifier.fillMaxWidth().height(12.dp).semantics{contentDescription=L10n.text("Подключение")}){val path=Path();for(x in 0..size.width.toInt() step 2){val y=size.height/2+sin(x/size.width*PI.toFloat()*6+phase)*3.dp.toPx();if(x==0)path.moveTo(0f,y)else path.lineTo(x.toFloat(),y)};drawPath(path,c.primary,style=androidx.compose.ui.graphics.drawscope.Stroke(3.dp.toPx(),cap=StrokeCap.Round))}
}

@Composable fun Flag(flag:String,size:androidx.compose.ui.unit.Dp=32.dp){val code=remember(flag){if(flag.length==2&&flag.all{it.isLetter()})flag.lowercase()else{val points=flag.codePoints().toArray();if(points.size==2&&points.all{it in 0x1F1E6..0x1F1FF})points.map{('a'.code+it-0x1F1E6).toChar()}.joinToString("")else null}};val context=LocalContext.current;Box(Modifier.size(size).clip(CircleShape).background(MaterialTheme.colorScheme.onSurface.copy(alpha=.06f)),contentAlignment=Alignment.Center){if(code!=null){val res=remember(code){context.resources.getIdentifier("flag_$code","drawable",context.packageName)};if(res!=0)Image(androidx.compose.ui.res.painterResource(res),null,Modifier.fillMaxSize(),contentScale=androidx.compose.ui.layout.ContentScale.Crop)}else VIcon(Icons.Outlined.Public,null,Modifier.size(20.dp))}}

@Composable fun ServerPage(store:UiStore,message:(String)->Unit){
 var query by rememberSaveable{mutableStateOf("")};var showSort by remember{mutableStateOf(false)};var showSource by remember{mutableStateOf(false)};var editOrder by rememberSaveable{mutableStateOf(false)}
 var folderEdit by remember{mutableStateOf<Folder?>(null)};var folderOpen by remember{mutableStateOf(false)};var item by remember{mutableStateOf<Server?>(null)}
 val servers=store.visible(query);val collectionName=when(store.collection){"all"->"Все серверы";"favorites"->"Избранное";else->store.folders.find{it.id==store.collection}?.name?:"Все серверы"}
 Column(Modifier.fillMaxSize()){
  PageHeader("Серверы",actions={SmallButton(Icons.Outlined.CreateNewFolder,"Создать папку"){folderEdit=null;folderOpen=true};SmallButton(Icons.Outlined.Add,"Добавить подписку"){message("addSubscription")}})
  Column(Modifier.padding(horizontal=20.dp)){
   SearchInput(query,{query=it},"Название, страна или протокол")
   Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top=10.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)){
    CollectionChip("Все",store.collection=="all"){store.text("collection","all")};CollectionChip("Избранное",store.collection=="favorites"){store.text("collection","favorites")};store.folders.forEach{f->CollectionChip(f.name,store.collection==f.id){store.text("collection",f.id)}}
   }
   Row(Modifier.fillMaxWidth().height(48.dp),verticalAlignment=Alignment.CenterVertically){TextButton({showSource=true},contentPadding=PaddingValues(0.dp)){LocalizedText(if(store.source=="Все подписки")collectionName else store.source,fontSize=13.sp);VIcon(Icons.Outlined.ExpandMore,null,Modifier.size(16.dp))};Spacer(Modifier.weight(1f));SmallButton(if(editOrder)Icons.Outlined.Done else Icons.Outlined.Sort,if(editOrder)"Готово"else "Сортировка"){if(editOrder)editOrder=false else showSort=true};if(store.collection!in listOf("all","favorites"))SmallButton(Icons.Outlined.MoreHoriz,"Изменить папку"){folderEdit=store.folders.find{it.id==store.collection};folderOpen=true}}
   DemoNotice()
  }
  LazyColumn(Modifier.weight(1f).padding(horizontal=12.dp),contentPadding=PaddingValues(bottom=10.dp)){
   if(servers.isEmpty())item{Column(Modifier.fillMaxWidth().padding(28.dp)){Txt("Здесь пока нет серверов",size=20,bold=true);Txt(if(query.isNotBlank())"Попробуйте другой запрос или сбросьте фильтр."else "Добавьте серверы в эту папку через меню строки.",Modifier.padding(top=8.dp),size=14,secondary=true,maxLines=3)}}
   items(servers,key={it.id}){s->
    val selected=s.id==store.selected
    Row(Modifier.fillMaxWidth().padding(vertical=2.dp).clip(RoundedCornerShape(18.dp)).background(if(selected)MaterialTheme.colorScheme.primary.copy(alpha=if(LocalLook.current.glass).14f else .10f)else Color.Transparent).clickable{store.text("server",s.id)}.padding(start=12.dp,end=2.dp,top=8.dp,bottom=8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
     Flag(s.flag)
     Column(Modifier.weight(1f)){Txt(s.name,size=14,bold=selected,maxLines=1);Txt(s.protocol+" · "+if(s.source=="Личная подписка")"Личная"else "Вторая",size=11,secondary=true,maxLines=1)}
     if(editOrder){Column{Box(Modifier.size(32.dp).clickable{store.move(s.id,-1)},contentAlignment=Alignment.Center){VIcon(Icons.Outlined.ArrowUpward,"Выше",Modifier.size(18.dp))};Box(Modifier.size(32.dp).clickable{store.move(s.id,1)},contentAlignment=Alignment.Center){VIcon(Icons.Outlined.ArrowDownward,"Ниже",Modifier.size(18.dp))}}}
     else{Column(horizontalAlignment=Alignment.End){Txt(s.ping?.let{"$it мс"}?:"—",size=12,secondary=true);if(selected)VIcon(Icons.Outlined.Check,"Выбран",Modifier.size(15.dp),MaterialTheme.colorScheme.primary)};SmallButton(Icons.Outlined.MoreHoriz,"Меню ${s.name}"){item=s}}
    }
   }
  }
 }
 if(showSort)AppDialog("Порядок серверов",{showSort=false}){listOf("Мой порядок","По пингу","По названию","По подписке").forEach{option->ChoiceRow(option,store.sort==option,{store.text("sort",option);showSort=false})};TextButton({store.text("sort","Мой порядок");editOrder=true;showSort=false}){LocalizedText("Изменить вручную")};TextButton({showSort=false;message("ping")}){LocalizedText("Проверить пинг")}}
 if(showSource)AppDialog("Подписки",{showSource=false}){listOf("Все подписки","Личная подписка","Вторая подписка").forEach{option->ChoiceRow(option,store.source==option,{store.text("source",option);showSource=false})}}
 if(folderOpen)FolderEditor(store,folderEdit,{folderOpen=false})
 item?.let{s->AppDialog(s.name,{item=null}){ChoiceRow(if(s.id in store.favorites)"Убрать из избранного"else "В избранное",s.id in store.favorites,{store.favorite(s.id);item=null});store.folders.forEach{folder->ChoiceRow(folder.name,s.id in folder.servers,{store.saveFolder(folder.id,folder.name,if(s.id in folder.servers)folder.servers-s.id else folder.servers+s.id)})};TextButton({item=null;folderEdit=Folder("", "",listOf(s.id));folderOpen=true}){LocalizedText("Создать папку с сервером")};Txt("${s.protocol}\n${s.source}\nПинг: демонстрационный",size=13,secondary=true,maxLines=3)}}
}

@Composable fun SearchInput(value:String,onChange:(String)->Unit,hint:String){
 if(LocalLook.current.glass){Row(Modifier.fillMaxWidth().chrome(CircleShape).padding(horizontal=14.dp,vertical=13.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){VIcon(Icons.Outlined.Search,null,Modifier.size(18.dp));Box(Modifier.weight(1f)){if(value.isEmpty())Txt(hint,size=13,secondary=true,maxLines=1);androidx.compose.foundation.text.BasicTextField(value,onChange,Modifier.fillMaxWidth(),singleLine=true,textStyle=androidx.compose.ui.text.TextStyle(color=MaterialTheme.colorScheme.onSurface,fontSize=14.sp,fontFamily=Inter),cursorBrush=SolidColor(MaterialTheme.colorScheme.primary))};if(value.isNotEmpty())Box(Modifier.size(24.dp).clickable{onChange("")},contentAlignment=Alignment.Center){VIcon(Icons.Outlined.Close,"Очистить",Modifier.size(16.dp))}}}
 else OutlinedTextField(value,onChange,Modifier.fillMaxWidth(),placeholder={LocalizedText(hint,fontSize=13.sp)},leadingIcon={Icon(Icons.Outlined.Search,null)},singleLine=true,shape=CircleShape)
}

@Composable fun CollectionChip(label:String,selected:Boolean,onClick:()->Unit){
 if(!LocalLook.current.glass){FilterChip(selected,onClick,label={LocalizedText(label)});return}
 Box(Modifier.chrome(CircleShape).background(if(selected)MaterialTheme.colorScheme.primary.copy(alpha=.16f)else Color.Transparent,CircleShape).clip(CircleShape).clickable(onClick=onClick).padding(horizontal=15.dp,vertical=10.dp)){Txt(label,size=13,bold=selected,color=if(selected)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)}
}

@Composable fun SettingsPage(store:UiStore,open:(String)->Unit){
 Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom=18.dp)){
  PageHeader("Настройки","Удобное подключение. Ваши правила.")
  Column(Modifier.padding(horizontal=20.dp),verticalArrangement=Arrangement.spacedBy(18.dp)){
   Panel{SettingRow("Маршрутизация",icon=Icons.Outlined.AltRoute,value=store.mode,onClick={open("tunnel")});Sep();SettingRow("DNS",icon=Icons.Outlined.Language,value=DnsProfiles.label(store),onClick={open("dns")});Sep();SettingRow("Исключения и блокировка",icon=Icons.Outlined.Block,value=if(store.rules.isEmpty())"Нет правил"else "${store.rules.size}",onClick={open("rules")})}
   Panel{SettingRow("Подключение",icon=Icons.Outlined.PowerSettingsNew,value=store.backend,onClick={open("connection")});Sep();SettingRow("Подписки",icon=Icons.Outlined.Dns,value="2 примера",onClick={open("subscriptions")})}
   Panel{SettingRow("Оформление",icon=Icons.Outlined.Palette,value=if(store.design=="glassy")"Glassy"else "Material",onClick={open("appearance")});Sep();SettingRow("Диагностика",icon=Icons.Outlined.Tune,onClick={open("diagnostics")})}
   Txt("Предпросмотр 0.1\nНастройки сохраняются на этом устройстве. VPN-ядро ещё не подключено.",Modifier.padding(horizontal=12.dp),size=12,secondary=true,maxLines=4)
  }
 }
}

@Composable fun DetailsPage(page:String,store:UiStore,back:()->Unit,message:(String)->Unit){
 val titles=mapOf("tunnel" to "Маршрутизация","dns" to "DNS","rules" to "Исключения","connection" to "Подключение","subscriptions" to "Подписки","appearance" to "Оформление","diagnostics" to "Диагностика")
 Column(Modifier.fillMaxSize()){
  PageHeader(titles[page]?:"Настройки",back=back)
  Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal=20.dp).padding(bottom=24.dp),verticalArrangement=Arrangement.spacedBy(18.dp)){
   when(page){
    "appearance"->Appearance(store)
    "tunnel"->{
     Txt("Как направлять трафик",size=14,secondary=true)
     Panel{listOf("Полный" to "Весь интернет через VPN","Авто" to "Использовать правила подписки","Обход РФ" to "Российские сервисы напрямую","Белый список" to "Разрешённые сервисы напрямую, остальное через VPN").forEachIndexed{i,(title,description)->if(i>0)Sep();ChoiceRow(title,store.mode==title,{store.text("mode",title)},description)}}
     Panel{SettingRow("Локальная сеть","Оставить доступ к устройствам рядом",trailing={AppSwitch(store.localNetwork){store.toggle("lan",it)}})}
     if(store.mode=="Белый список")Panel{SettingRow("Источник списка","Общественные списки, зависят от оператора",value="Выберем с ядром");Sep();SettingRow("Свои исключения",onClick={message("diagnostics")})}
     Txt("Сейчас вы выбираете поведение будущего клиента. Сетевые правила прототип не применяет.",size=12,secondary=true,maxLines=4)
    }
    "connection"->{Panel{ChoiceRow("Обычный VPN",store.backend=="Обычный",{store.text("backend","Обычный")},"Без root, через Android VPN");Sep();ChoiceRow("Без системного VPN",store.backend=="Root",{store.text("backend","Root")},"Требуется root-доступ")};Txt("Root-режим использует отдельный туннель. При остановке сеть восстанавливается автоматически.",size=13,secondary=true,maxLines=6)}
    "dns"->{Panel{listOf("Автоматически","Cloudflare · DoH","Google · DoH","Свой DNS").forEachIndexed{i,option->if(i>0)Sep();ChoiceRow(option,store.dns==option,{store.text("dns",option)})}};if(store.dns=="Свой DNS")OutlinedTextField(store.dnsAddress,{store.text("dnsAddress",it)},label={LocalizedText("Адрес DNS")},placeholder={LocalizedText("https://…/dns-query")},modifier=Modifier.fillMaxWidth(),singleLine=true);Txt("DNS для прямых соединений и туннеля будет применяться согласованно с выбранным режимом.",size=13,secondary=true,maxLines=4)}
    "rules"->RulesPage(store)
    "subscriptions"->{Panel{SettingRow("Личная подписка","Демонстрационный источник",value="6 серверов");Sep();SettingRow("Вторая подписка","Демонстрационный источник",value="4 сервера")};Button({message("addSubscription")},Modifier.fillMaxWidth()){LocalizedText("Добавить подписку")};Txt("В основной версии здесь будут обновление, срок действия и управление источниками. Секретные URL на этом экране не показываются.",size=13,secondary=true,maxLines=5)}
    "diagnostics"->{Panel{SettingRow("Проверить подключение",onClick={message("diagnostics")});Sep();SettingRow("Проверить маршрут",onClick={message("diagnostics")});Sep();SettingRow("Журнал событий",onClick={message("diagnostics")})};Txt("Диагностика заработает с реальными подключениями. В прототипе нет фоновых сетевых проверок.",size=13,secondary=true,maxLines=4)}
   }
  }
 }
}

@Composable fun Appearance(store:UiStore){
 var custom by remember{mutableStateOf(false)};var hex by remember{mutableStateOf("#728C58")}
 Txt("Дизайн приложения",size=14,secondary=true)
 Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(12.dp)){
  DesignTile("Material",false,store.design=="material",Modifier.weight(1f)){store.text("design","material")}
  DesignTile("Glassy",true,store.design=="glassy",Modifier.weight(1f)){store.text("design","glassy")}
 }
 Panel{SettingRow("Цветовая тема");Row(Modifier.fillMaxWidth().padding(horizontal=12.dp).padding(bottom=14.dp),horizontalArrangement=Arrangement.spacedBy(6.dp)){listOf("light" to "Светлая","dark" to "Тёмная","system" to "Система").forEach{(value,label)->Box(Modifier.weight(1f)){CollectionChip(label,store.theme==value){store.text("theme",value)}}}}}
 Txt("Акцент",size=14,secondary=true)
 Panel{SettingRow("Цвет системы",trailing={AppSwitch(store.accent=="system"){store.text("accent",if(it)"system"else "#728C58")}});Row(Modifier.fillMaxWidth().padding(14.dp),horizontalArrangement=Arrangement.SpaceEvenly){listOf("#728C58","#577CB6","#9868AE","#B86D50","#78787D").forEach{color->Box(Modifier.size(40.dp).clip(CircleShape).background(Color(android.graphics.Color.parseColor(color))).clickable{store.text("accent",color)},contentAlignment=Alignment.Center){if(store.accent==color)VIcon(Icons.Outlined.Check,"Выбран",tint=Color.White)}}};SettingRow("Свой цвет",value=store.accent.takeIf{it!="system"},onClick={custom=true})}
 if(store.design=="glassy"){
  Txt("Материал стекла",size=14,secondary=true)
  Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){listOf("Clear","Blur","Frosted").forEach{style->Box(Modifier.weight(1f)){CollectionChip(style,store.liquid==style){store.text("liquid",style)}}}}
  Panel{Column(Modifier.padding(16.dp)){Txt("Размытие",size=14);AppSlider(store.blur,{store.number("blur",it)},0f..36f,"Размытие");Txt("Преломление",size=14);AppSlider(store.refraction,{store.number("refraction",it)},0f..24f,"Преломление")}}
 }
 Panel{SettingRow("Меньше движения",trailing={AppSwitch(store.reduceMotion){store.toggle("motion",it)}})}
 if(custom)AppDialog("Свой акцент",{custom=false}){AppField(hex,{hex=it},"HEX · #RRGGBB");Action("Применить",enabled=Regex("#[0-9a-fA-F]{6}").matches(hex)){store.text("accent",hex);custom=false}}
}

@Composable fun DesignTile(title:String,glass:Boolean,selected:Boolean,modifier:Modifier,onClick:()->Unit){
 val c=MaterialTheme.colorScheme
 Column(modifier.clip(RoundedCornerShape(26.dp)).clickable(onClick=onClick).border(if(selected)2.dp else 1.dp,if(selected)c.primary else c.outlineVariant,RoundedCornerShape(26.dp)).padding(12.dp)){
  val nothing=title=="Nothing";val nc=nothingColors(LocalLook.current.dark)
  Box(Modifier.fillMaxWidth().height(132.dp).clip(RoundedCornerShape(16.dp)).background(if(nothing)Brush.linearGradient(listOf(nc.background,nc.background))else if(glass)Brush.linearGradient(listOf(Color(0xFFA8B9E0),Color(0xFFE7DDEB),Color(0xFF779BDB)))else Brush.linearGradient(listOf(c.surfaceContainerHigh,c.surfaceContainerHigh))),contentAlignment=Alignment.Center){
   if(title=="HyperOS")HyperPreview() else Column(horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(10.dp)){
    if(nothing)Box(Modifier.size(52.dp).border(1.dp,nc.onSurface,CircleShape),contentAlignment=Alignment.Center){NothingIcon(Icons.Outlined.PowerSettingsNew,null,Modifier.size(26.dp),nc.onSurface)}
    else Box(Modifier.size(52.dp).background(if(glass)Color.White.copy(alpha=.4f)else c.primaryContainer,if(glass)CircleShape else RoundedCornerShape(18.dp)),contentAlignment=Alignment.Center){VIcon(Icons.Outlined.PowerSettingsNew,null,Modifier.size(26.dp),if(glass)Color(0xFF334F7A)else c.onPrimaryContainer)}
    Box(Modifier.width(86.dp).height(20.dp).background(if(nothing)nc.onSurface else if(glass)Color.White.copy(alpha=.45f)else c.surface,CircleShape))
   }
  }
  Row(Modifier.fillMaxWidth().padding(top=12.dp),verticalAlignment=Alignment.CenterVertically){Txt(title,Modifier.weight(1f),size=15,bold=true);if(selected)VIcon(Icons.Outlined.Check,null,Modifier.size(18.dp),c.primary)}
 }
}

@Composable fun RulesPage(store:UiStore,openServices:()->Unit={}){
 var add by remember{mutableStateOf(false)};var target by remember{mutableStateOf("")};var action by remember{mutableStateOf("Напрямую")}
 Txt("Ваши исключения имеют приоритет над автоматическими списками.",size=13,secondary=true,maxLines=3)
 if(store.rules.isEmpty())Panel{Column(Modifier.padding(22.dp)){Txt("Правил пока нет",size=20,bold=true);Txt("Отправьте сервис напрямую или запретите ему доступ к сети.",Modifier.padding(top=8.dp),size=14,secondary=true,maxLines=3)}}else Panel{store.rules.forEachIndexed{i,rule->if(i>0)Sep();SettingRow(rule.target,rule.action,trailing={SmallButton(Icons.Outlined.DeleteOutline,"Удалить ${rule.target}"){store.deleteRule(rule.id)}})}}
 Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){Action("Сервисы",Modifier.weight(1f)){openServices()};Action("Свой домен",Modifier.weight(1f)){add=true}}
 if(add)AppDialog("Новое правило",{add=false}){AppField(target,{target=it},"Домен или IP","example.org");listOf("Через VPN","Напрямую","Заблокировать").forEach{option->ChoiceRow(option,action==option,{action=option})};Action("Сохранить",enabled=target.isNotBlank()&&!target.contains(' ')){store.addRule(target,action);add=false;target=""}}
}
