package dev.ewnry.svc

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.graphics.graphicsLayer
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.drawPlainBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.vibrancy
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.selection.toggleable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

internal fun hyperColors(dark:Boolean):ColorScheme {
 val bg=if(dark)Color.Black else Color(0xfff6f6f6)
 val tile=if(dark)Color(0xff1c1c1e)else Color.White
 val ink=if(dark)Color.White else Color(0xff161618)
 val soft=if(dark)Color(0xff29292c)else Color(0xffeceef2)
 val blue=if(dark)Color(0xff83b4ff)else Color(0xff135fc9)
 val base=if(dark)darkColorScheme()else lightColorScheme()
 return base.copy(primary=blue,onPrimary=if(dark)Color(0xff082247)else Color.White,primaryContainer=if(dark)Color(0xff203b63)else Color(0xffdceaff),onPrimaryContainer=ink,background=bg,onBackground=ink,surface=tile,onSurface=ink,onSurfaceVariant=if(dark)Color(0xffb6b6bd)else Color(0xff555960),surfaceContainerLowest=bg,surfaceContainerLow=tile,surfaceContainer=tile,surfaceContainerHigh=soft,surfaceContainerHighest=soft,secondaryContainer=soft,onSecondaryContainer=ink,outlineVariant=soft)
}

@Composable internal fun HyperHome(store:UiStore,connect:()->Unit,servers:()->Unit,open:(String)->Unit={},add:((String)->Unit)?=null){
 val runtime=LocalVpnRuntime.current
 val c=MaterialTheme.colorScheme
 val active=runtime.state=="connected"
 val busy=runtime.state in listOf("connecting","stopping")
 val server=demoServers.firstOrNull{it.id==store.selected}
 val ping=server?.let{runtime.pings[it.id]?:it.ping}?.takeIf{it>=0}
 val measuring=server?.id in runtime.checking
 val rates by VpnStatus.rates.collectAsState()
 val tile=RoundedCornerShape(26.dp)
 val power by animateColorAsState(when{busy->Color(0xffffa452);active->Color(0xff246bd8);else->c.surface},if(LocalLook.current.reduced)snap()else tween(220),label="HyperOS power")
 val ink=when{busy->Color.Black;active->Color.White;else->c.onSurface}
 Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal=16.dp).padding(top=12.dp,bottom=16.dp+LocalFloatingDockInset.current),verticalArrangement=Arrangement.spacedBy(12.dp)){
  Box(Modifier.fillMaxWidth().height(44.dp)){
   Txt("SVC",Modifier.align(Alignment.Center),size=17,bold=true)
   if(add!=null)Box(Modifier.align(Alignment.CenterEnd)){HyperAddMenu(add)}
  }
  Row(Modifier.fillMaxWidth().height(258.dp),horizontalArrangement=Arrangement.spacedBy(10.dp)){
   val brush=Brush.verticalGradient(when{busy->listOf(Color(0xffffb15c),power);active->listOf(Color(0xff5b9bff),power);else->listOf(power,power)})
   Column(Modifier.weight(1f).fillMaxHeight().clip(tile).background(brush).clickable(enabled=!busy,role=Role.Button,onClick=connect).padding(18.dp),verticalArrangement=Arrangement.SpaceBetween){
    Box(Modifier.size(64.dp).background(if(active||busy)Color.White.copy(alpha=.24f)else c.primaryContainer,CircleShape),contentAlignment=Alignment.Center){
     if(busy)CircularProgressIndicator(Modifier.size(26.dp),color=ink,strokeWidth=2.dp)else PhIcon(Ph.PowerSettingsNew,null,Modifier.size(30.dp),if(active)ink else c.primary)
    }
    Column{Txt(when(runtime.state){"connected"->"Подключено";"connecting"->"Подключение";"stopping"->"Отключение";else->"Выключено"},size=22,color=ink,maxLines=2);Text(if(active)runtime.elapsed.removePrefix("00:") else "00:00",color=ink,fontSize=36.sp,fontWeight=FontWeight.Light,fontFamily=LocalAppFont.current,style=androidx.compose.ui.text.TextStyle(fontFeatureSettings="tnum",letterSpacing=(-.72).sp),maxLines=1);Txt(if(active)"Нажмите, чтобы отключиться" else if(busy)runtime.stage else "Нажмите, чтобы подключиться",size=12,color=ink.copy(alpha=.8f),maxLines=3)}
   }
   Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(10.dp)){
    Column(Modifier.fillMaxWidth().weight(1f).clip(tile).background(c.surface).clickable(role=Role.Button,onClick=servers).padding(14.dp),verticalArrangement=Arrangement.SpaceBetween){
     Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){if(server!=null)Flag(server.flag,38.dp)else Flag("",38.dp);PhIcon(Ph.ChevronRight,null,tint=c.onSurfaceVariant)}
     Column{Txt(server?.let(::hyperServerName)?:"Выбрать сервер",size=16,bold=true,maxLines=2);server?.let{Txt(it.protocol,size=12,secondary=true,maxLines=1)}}
    }
    val pingTouch=remember{MutableInteractionSource()}
    Column(Modifier.fillMaxWidth().weight(1f).hyperPress(pingTouch).clip(tile).background(c.surface).clickable(interactionSource=pingTouch,indication=null,enabled=server!=null&&!measuring,role=Role.Button,onClickLabel=L10n.text("Проверить пинг")){server?.let{runtime.ping(it.id)}}.padding(14.dp),verticalArrangement=Arrangement.SpaceBetween){
     Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){Txt(if(measuring)"Замер…"else"Пинг",size=13,secondary=true);if(server!=null)PhIcon(Ph.Refresh,null,Modifier.size(16.dp),c.primary)}
     if(measuring)CircularProgressIndicator(Modifier.size(24.dp),strokeWidth=2.dp)
     else if(server?.id?.let{runtime.failures.containsKey(it)}==true)Txt("Нет ответа",size=16,secondary=true)
     else Row(verticalAlignment=Alignment.Bottom){Text(ping?.toString()?:"—",fontSize=42.sp,fontWeight=FontWeight.Light,fontFamily=LocalAppFont.current,maxLines=1);Txt("мс",Modifier.padding(start=4.dp,bottom=6.dp),size=13,secondary=true)}
    }
   }
  }
  HyperTraffic(if(active)rates else 0L to 0L,runtime.seconds)
  Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
   HyperQuick("Kill Switch",Ph.Shield,Modifier.weight(1f),store.killSwitch){val enable=!store.killSwitch;store.toggle("killSwitch",enable);if(enable){store.text("backend","Обычный");if(store.proxyOnly)store.text("connectionOutput","tun")}}
   HyperQuick("Раздельно",Ph.AltRoute,Modifier.weight(1f),store.splitApps!="all"){if(store.splitApps!="all")store.text("splitApps","all")else if(store.splitPackages.isEmpty())open("split")else store.text("splitApps","exclude")}
   HyperQuick("DNS",Ph.Language,Modifier.weight(1f),store.dns=="quad9"){store.text("dns",if(store.dns=="quad9")store.preference("hyper:previousDns","Автоматически")else "quad9".also{store.text("hyper:previousDns",store.dns)})}
   HyperQuick("Обход РФ",Ph.Layers,Modifier.weight(1f),store.mode=="Обход РФ"){store.text("mode",if(store.mode=="Обход РФ")store.preference("hyper:previousRoute","Авто")else "Обход РФ".also{store.text("hyper:previousRoute",store.mode)})}
  }
  Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(c.surface).padding(16.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
   PhIcon(Ph.Language,null,tint=c.primary);Txt(if(active)"VPN подключён"else"VPN выключен",size=15)
  }

  HomeProxyConnections(store)
 }
}

@Composable internal fun HyperDock(tab:Int,backdrop:Backdrop?=null,onChoose:(Int)->Unit){
 val c=MaterialTheme.colorScheme
 val shape=RoundedCornerShape(33.dp)
 val reduced=LocalLook.current.reduced
 val optical=if(backdrop==null)Modifier.background(c.surface,shape)else Modifier.drawBackdrop(backdrop,{shape},effects={vibrancy();blur(26.dp.toPx())},highlight=null,innerShadow=null,onDrawSurface={drawRect(c.surface.copy(alpha=.76f))})
 Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal=16.dp).padding(bottom=14.dp).shadow(10.dp,shape).then(optical).border(.5.dp,if(LocalLook.current.dark)Color(0xff444448).copy(alpha=.72f)else Color(0xff8a8a90).copy(alpha=.32f),shape).selectableGroup().padding(6.dp),horizontalArrangement=Arrangement.spacedBy(4.dp)){
  val title=listOf("Связь",if(LocalVpnRemote.current?.storeProduct()=="SDP")"Стратегии"else"Серверы","Настройки")
  listOf(Ph.Home,Ph.Dns,Ph.Settings).forEachIndexed{i,icon->
   val active=i==tab;val interaction=remember{MutableInteractionSource()}
   val ink by animateColorAsState(if(active)c.primary else c.onSurfaceVariant,if(reduced)snap()else tween(240),label="Tab ink")
   val fill by animateColorAsState(if(active)c.primary.copy(alpha=.14f)else Color.Transparent,if(reduced)snap()else tween(260),label="Tab fill")
   Column(Modifier.weight(1f).height(54.dp).hyperPress(interaction,.92f).clip(RoundedCornerShape(27.dp)).background(fill).selectable(active,interactionSource=interaction,indication=null,role=Role.Tab,onClick={onChoose(i)}),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){
    Crossfade(active,animationSpec=if(reduced)snap()else tween(160),label="Filled tab"){filled->PhIcon(icon,null,Modifier.size(24.dp),ink,filled)}
    Text(L10n.text(title[i]),fontSize=11.sp,fontWeight=FontWeight.Medium,fontFamily=LocalAppFont.current,color=ink,maxLines=1)
   }
  }
 }

}

@Composable internal fun HyperPreview(){
 val c=hyperColors(LocalLook.current.dark)
 Column(Modifier.fillMaxSize().background(c.background).padding(9.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
  Row(Modifier.weight(2f),horizontalArrangement=Arrangement.spacedBy(5.dp)){
   Box(Modifier.weight(1f).fillMaxHeight().background(Color(0xff246bd8),RoundedCornerShape(14.dp)),contentAlignment=Alignment.Center){PhIcon(Ph.PowerSettingsNew,null,Modifier.size(24.dp),Color.White)}
   Column(Modifier.weight(1f).fillMaxHeight(),verticalArrangement=Arrangement.spacedBy(5.dp)){
    Box(Modifier.weight(1f).fillMaxWidth().background(c.surface,RoundedCornerShape(10.dp)))
    Box(Modifier.weight(1f).fillMaxWidth().background(c.surface,RoundedCornerShape(10.dp)))
   }
  }
  Box(Modifier.weight(1f).fillMaxWidth().background(c.surface,RoundedCornerShape(12.dp)))
 }
}

@Composable internal fun HyperHeader(title:String,add:((String)->Unit)?=null,ping:(()->Unit)?=null,progress:Float=1f,backdrop:Backdrop?=null,back:(()->Unit)?=null,tools:(@Composable ()->Unit)?=null){
 val bg=MaterialTheme.colorScheme.background
 val inset=if(tools!=null)16.dp else 0.dp
 val top=if(tools!=null)12.dp else 0.dp
 Box(Modifier.fillMaxWidth().height(if(tools!=null)56.dp else 52.dp)){
  if(progress>0f)Box(Modifier.matchParentSize().alpha(progress).then(
   if(backdrop==null)Modifier.background(bg.copy(alpha=.80f))
   else Modifier.drawPlainBackdrop(backdrop,{androidx.compose.ui.graphics.RectangleShape},effects={blur(24.dp.toPx())},onDrawSurface={drawRect(bg.copy(alpha=.80f))})
  ))
  if(back!=null)IconButton(onClick=back,modifier=Modifier.align(Alignment.CenterStart).size(44.dp)){PhIcon(Ph.Back,"Назад")}

  if(progress>0f)Txt(title,if(tools!=null)Modifier.align(Alignment.CenterStart).padding(start=16.dp,end=148.dp,top=top).alpha(progress)else Modifier.align(Alignment.Center).padding(horizontal=56.dp).alpha(progress),size=17,bold=true,maxLines=1)
  Row(Modifier.align(if(tools!=null)Alignment.TopEnd else Alignment.CenterEnd).padding(top=top,end=inset).width(44.dp*listOf(ping!=null,add!=null,tools!=null).count{it}).height(44.dp)){
   tools?.invoke()
   if(ping!=null)IconButton(onClick=ping,modifier=Modifier.size(44.dp)){PhIcon(Ph.Speed,"Проверить серверы")}
   if(add!=null)HyperAddMenu(add)
  }
 }
}
@Composable private fun HyperAddMenu(onAction:(String)->Unit){
 var expanded by remember{mutableStateOf(false)}
 val c=MaterialTheme.colorScheme
 Box(Modifier.size(44.dp)){
  IconButton(onClick={expanded=!expanded},modifier=Modifier.size(44.dp).semantics{contentDescription="Добавить"}){PhIcon(Ph.Add,null)}
  if(expanded)HyperPopup({expanded=false},224){active->
   listOf(Triple("paste","Из буфера",Ph.Clipboard),Triple("qr","Сканировать QR",Ph.Qr),Triple("manual","Ввести вручную",Ph.Pencil)).forEach{(id,label,icon)->
    Row(Modifier.fillMaxWidth().height(50.dp).clip(RoundedCornerShape(18.dp)).clickable(enabled=active){if(expanded){expanded=false;onAction(id)}}.padding(horizontal=16.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)){PhIcon(icon,null,Modifier.size(22.dp),c.primary);Txt(label,size=16,maxLines=1)}
   }
  }
 }
}

@Composable private fun HyperPopup(dismiss:()->Unit,width:Int,content:@Composable ColumnScope.(Boolean)->Unit){
 val c=MaterialTheme.colorScheme;val reduced=LocalLook.current.reduced;val gap=with(LocalDensity.current){6.dp.roundToPx()}
 val position=remember(gap){object:androidx.compose.ui.window.PopupPositionProvider{
  override fun calculatePosition(anchorBounds:androidx.compose.ui.unit.IntRect,windowSize:androidx.compose.ui.unit.IntSize,layoutDirection:androidx.compose.ui.unit.LayoutDirection,popupContentSize:androidx.compose.ui.unit.IntSize):androidx.compose.ui.unit.IntOffset{
   val x=(anchorBounds.right-popupContentSize.width).coerceIn(gap,(windowSize.width-popupContentSize.width-gap).coerceAtLeast(gap))
   val y=if(anchorBounds.bottom+gap+popupContentSize.height<=windowSize.height)anchorBounds.bottom+gap else (anchorBounds.top-gap-popupContentSize.height).coerceAtLeast(gap)
   return androidx.compose.ui.unit.IntOffset(x,y)
  }
 }}
 androidx.compose.ui.window.Popup(position,onDismissRequest=dismiss,properties=androidx.compose.ui.window.PopupProperties(focusable=true,dismissOnClickOutside=true)){
  val scale=remember{androidx.compose.animation.core.Animatable(if(reduced)1f else .5f)}
  var active by remember{mutableStateOf(reduced)}
  LaunchedEffect(Unit){if(!reduced){scale.animateTo(1f,spring(.73f,510f));active=true}}
  val shape=RoundedCornerShape(24.dp)
  Column(Modifier.width(width.dp).heightIn(max=320.dp).graphicsLayer{scaleX=scale.value;scaleY=scale.value;alpha=((scale.value-.5f)*2).coerceIn(0f,1f);transformOrigin=androidx.compose.ui.graphics.TransformOrigin(1f,0f)}.shadow(12.dp,shape).clip(shape).background(c.surface).verticalScroll(rememberScrollState()).padding(6.dp)){content(active)}
 }
}

@Composable internal fun HyperDropdownChoice(title:String,value:String,options:List<Pair<String,String>>,selected:String,showGlyph:Boolean,onChoose:(String)->Unit){
 var open by remember{mutableStateOf(false)}
 val c=MaterialTheme.colorScheme
 Box(Modifier.fillMaxWidth()){
  HyperDetailRow(title,null,value,showGlyph,{open=!open},null)
  if(open)HyperPopup({open=false},254){active->
   options.forEach{(key,label)->val picked=key==selected
    Row(Modifier.fillMaxWidth().heightIn(min=48.dp).clip(RoundedCornerShape(18.dp)).background(if(picked)c.primaryContainer else Color.Transparent).selectable(picked,enabled=active,role=Role.RadioButton,onClick={open=false;onChoose(key)}).padding(horizontal=14.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically){
     Txt(label,Modifier.weight(1f),size=14,maxLines=3);if(picked)PhIcon(Ph.Check,null,Modifier.size(18.dp),c.primary)
    }
   }
  }
 }
}

@Composable private fun HyperQuick(label:String,icon:Ph,modifier:Modifier,active:Boolean=false,onClick:()->Unit){
 val c=MaterialTheme.colorScheme
 val touch=remember{MutableInteractionSource()}
 val fill by animateColorAsState(if(active)c.primary else c.surface,if(LocalLook.current.reduced)snap()else tween(260),label="Shortcut fill")
 Column(modifier.hyperPress(touch,.9f).clickable(interactionSource=touch,indication=null,role=Role.Button,onClick=onClick),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(6.dp)){
  Box(Modifier.sizeIn(maxWidth=72.dp).fillMaxWidth().aspectRatio(1f).background(fill,CircleShape),contentAlignment=Alignment.Center){PhIcon(icon,null,Modifier.size(27.dp),if(active)c.onPrimary else c.onSurface)}
  Txt(label,size=11,maxLines=1)
 }
}
@Composable private fun HyperTraffic(rates:Pair<Long,Long>?,tick:Long){
 val c=MaterialTheme.colorScheme
 val samples=remember{mutableStateListOf<Pair<Long,Long>>()}
 LaunchedEffect(rates,tick){samples.add(rates?:0L to 0L);if(samples.size>30)samples.removeAt(0)}
 Row(Modifier.fillMaxWidth().height(128.dp).clip(RoundedCornerShape(28.dp)).background(c.surface).padding(horizontal=18.dp,vertical=12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)){
  Column(Modifier.widthIn(min=74.dp)){
   listOf("↓" to rates?.first,"↑" to rates?.second).forEach{(arrow,rate)->Txt("$arrow Мбит/с",size=12,secondary=true);Txt(rate?.let{String.format(java.util.Locale.getDefault(),"%.1f",it*8/1_000_000.0)}?:"—",size=24)}
  }
  Canvas(Modifier.weight(1f).height(84.dp)){
   val data=List((30-samples.size).coerceAtLeast(0)){0L to 0L}+samples.toList()
   val peak=(data.maxOfOrNull{maxOf(it.first,it.second)}?:0L).coerceAtLeast(1)
   fun point(i:Int,n:Long)=Offset(size.width*i/29f,size.height*(.93f-.82f*n/peak))
   val area=androidx.compose.ui.graphics.Path().apply{
    moveTo(0f,size.height);data.forEachIndexed{i,rate->val p=point(i,rate.first);lineTo(p.x,p.y)};lineTo(size.width,size.height);close()
   }
   drawPath(area,Brush.verticalGradient(listOf(c.primary.copy(alpha=.32f),Color.Transparent)))
   for(i in 1 until data.size){drawLine(c.primary,point(i-1,data[i-1].first),point(i,data[i].first),2.5.dp.toPx());drawLine(Color(0xffff8a1f),point(i-1,data[i-1].second),point(i,data[i].second),1.5.dp.toPx())}
  }
 }
}

@Composable internal fun HyperServers(store:UiStore,add:(String)->Unit){
 val runtime=LocalVpnRuntime.current;val c=MaterialTheme.colorScheme
 val animateRows=!LocalLook.current.reduced
 var query by rememberSaveable{mutableStateOf("")};var filter by rememberSaveable{mutableStateOf<String?>(null)}
 var menu by remember{mutableStateOf<Server?>(null)}
 var subscriptionMenu by remember{mutableStateOf<String?>(null)}
 var folderId by rememberSaveable{mutableStateOf<String?>(null)}
 var editingFolder by remember{mutableStateOf<Folder?>(null)}
 var folderEditor by remember{mutableStateOf(false)}
 val folder=store.folders.firstOrNull{it.id==folderId}
 val members=folder?.servers?.toHashSet()

 val all=demoServers.toList();val names=(store.subscriptions.map{it.name}+all.map{it.source}).distinct()
 val pool=all.filter{if(members!=null)it.id in members else filter==null||it.source==filter}
 val sortOptions=listOf("original" to "Как в подписке","ping" to "По пингу","name" to "По названию","protocol" to "По протоколу")
 val filterOptions=listOf("all" to "Все серверы","measured" to "С замером","unmeasured" to "Без замера","favorites" to "Избранные")
 var sort by rememberSaveable{mutableStateOf(store.preference("hyper:servers:sort","original"))}
 var visible by rememberSaveable{mutableStateOf("all")}
 fun latency(s:Server)=(runtime.pings[s.id]?:s.ping)?.takeIf{it>=0}
 val results=pool.filter{s->(query.isBlank()||"${s.name} ${s.protocol}".contains(query,true))&&when(visible){
  "measured"->latency(s)!=null;"unmeasured"->latency(s)==null;"favorites"->s.id in store.favorites;else->true
 }}
 fun ordered(rows:List<Server>):List<Server> = when(sort){
  "ping"->rows.sortedBy{latency(it)?:Int.MAX_VALUE}
  "name"->rows.sortedBy{hyperServerName(it).lowercase()}
  "protocol"->rows.sortedWith(compareBy<Server>{it.protocol.lowercase()}.thenBy{hyperServerName(it).lowercase()})
  else->rows
 }
 val scroll=rememberLazyListState()
 val headerLayer=rememberLayerBackdrop()
 val threshold=with(LocalDensity.current){36.dp.toPx()}
 Box(Modifier.fillMaxSize()){
 androidx.compose.foundation.lazy.LazyColumn(Modifier.fillMaxSize().layerBackdrop(headerLayer).background(c.background),state=scroll,contentPadding=PaddingValues(start=16.dp,end=16.dp,top=56.dp,bottom=16.dp+LocalFloatingDockInset.current),verticalArrangement=Arrangement.Top){
  item{Text("Серверы",fontSize=34.sp,fontWeight=FontWeight.Light,fontFamily=LocalAppFont.current);HyperSearch(query,{query=it},"Сервер или протокол")}
  item{
   Txt("Подписки",Modifier.padding(start=6.dp,top=16.dp,bottom=8.dp),size=13,secondary=true)
   val cards=rememberLazyListState()
   LazyRow(state=cards,flingBehavior=rememberSnapFlingBehavior(cards,SnapPosition.Start),contentPadding=PaddingValues(bottom=4.dp),horizontalArrangement=Arrangement.spacedBy(10.dp)){
    items(names.size+1){i->val name=names.getOrNull(i-1)
     val sub=store.subscriptions.firstOrNull{it.name==name};val selected=folder==null&&filter==name
     val touch=remember{MutableInteractionSource()}
     val reduced=LocalLook.current.reduced
     val opacity by animateFloatAsState(if(selected)1f else .5f,if(reduced)snap()else tween(300),label="Subscription opacity")
     val cardScale by animateFloatAsState(if(selected)1f else .96f,if(reduced)snap()else spring(.78f,520f),label="Subscription scale")
     val color=listOf(0xff316add,0xff694bd0,0xff087e75,0xffbe5d17)[i%4]
     val used=sub?.usedBytes;val limit=sub?.limitBytes?.takeIf{it>0}
     Column(Modifier.size(252.dp,132.dp).hyperPress(touch,.96f).graphicsLayer{alpha=opacity;scaleX=cardScale;scaleY=cardScale}.shadow(if(selected)8.dp else 0.dp,RoundedCornerShape(26.dp)).clip(RoundedCornerShape(26.dp)).background(Brush.linearGradient(listOf(Color(color),Color(color).copy(alpha=.86f)))).selectable(selected,interactionSource=touch,indication=null,role=Role.RadioButton,onClick={filter=name;folderId=null}).padding(16.dp),verticalArrangement=Arrangement.SpaceBetween){
      Row(verticalAlignment=Alignment.CenterVertically){
       Txt(name?:"Все серверы",Modifier.weight(1f),size=16,bold=true,color=Color.White,maxLines=2)
       if(used!=null&&limit!=null){
        val ratio=(used.toDouble()/limit).toFloat().coerceIn(0f,1f)
        Box(Modifier.size(44.dp),contentAlignment=Alignment.Center){CircularProgressIndicator(progress={ratio},modifier=Modifier.fillMaxSize(),color=Color.White,trackColor=Color.White.copy(alpha=.27f),strokeWidth=4.dp);Txt("${(ratio*100).toInt()}%",size=11,color=Color.White)}
       }else if(sub!=null&&SecureLinks.load(store.appContext,sub.name)!=null)IconButton(onClick={runtime.refresh(sub.name)},enabled=runtime.refreshing!=sub.name,modifier=Modifier.size(36.dp).background(Color.White.copy(alpha=.18f),CircleShape)){
        if(runtime.refreshing==sub.name)CircularProgressIndicator(Modifier.size(17.dp),color=Color.White,strokeWidth=2.dp)else PhIcon(Ph.Refresh,"Обновить подписку",Modifier.size(18.dp),Color.White)
       }
       if(sub!=null)IconButton(onClick={subscriptionMenu=sub.name},modifier=Modifier.size(36.dp)){PhIcon(Ph.MoreHoriz,"Управление подпиской",Modifier.size(18.dp),Color.White)}
      }
      Column{
       Txt(if(used!=null&&limit!=null)"${formatTraffic(used)} / ${formatTraffic(limit)}"else "${all.count{name==null||it.source==name}} серверов",size=13,color=Color.White)
       sub?.expiresAt?.let{Txt("До ${java.text.DateFormat.getDateInstance().format(java.util.Date(it))}",size=12,color=Color.White.copy(alpha=.84f))}
      }
     }
    }
   }
  }
  item{
   Txt("Папки",Modifier.padding(start=6.dp,top=14.dp,bottom=6.dp),size=13,secondary=true)
   LazyRow(horizontalArrangement=Arrangement.spacedBy(8.dp)){
    items(store.folders.size,key={store.folders[it].id}){index->
     val entry=store.folders[index];val picked=folder?.id==entry.id
     Row(Modifier.height(42.dp).clip(CircleShape).background(if(picked)c.primaryContainer else c.surface),verticalAlignment=Alignment.CenterVertically){
      Row(Modifier.fillMaxHeight().selectable(picked,role=Role.RadioButton,onClick={folderId=if(picked)null else entry.id;filter=null}).padding(horizontal=10.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)){
       PhIcon(Ph.Folder,null,Modifier.size(18.dp),c.primary);Txt(entry.name,Modifier.widthIn(max=140.dp),size=13,maxLines=1);Txt(entry.servers.size.toString(),size=11,secondary=true)
      }
      IconButton(onClick={editingFolder=entry;folderEditor=true},modifier=Modifier.size(40.dp)){PhIcon(Ph.MoreHoriz,"Изменить папку ${entry.name}",Modifier.size(18.dp))}
     }
    }
    item{Row(Modifier.height(42.dp).clip(CircleShape).background(c.surface).clickable(role=Role.Button){editingFolder=null;folderEditor=true}.padding(horizontal=12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)){
     PhIcon(Ph.Add,null,Modifier.size(18.dp),c.primary);Txt("Новая папка",size=13,maxLines=1)
    }}
   }
  }
  if(results.isEmpty())item{Txt(if(pool.isEmpty())if(folder!=null)"В этой папке пока нет серверов"else "В этой подписке пока нет серверов"else"Нет серверов по выбранным условиям",Modifier.padding(vertical=14.dp),size=14,secondary=true)}
  names.filter{folder!=null||filter==null||it==filter}.forEach{name->
   val rows=ordered(results.filter{it.source==name});val sub=store.subscriptions.firstOrNull{it.name==name}
   if(rows.isNotEmpty()){
    item(key="header:$name"){
     Column(Modifier.then(if(animateRows)Modifier.animateItem(tween(140),spring(.87f,500f),tween(100))else Modifier).fillMaxWidth().padding(start=6.dp,end=6.dp,top=16.dp,bottom=8.dp)){
      Txt(name,size=15,bold=true)
      val used=sub?.usedBytes;val limit=sub?.limitBytes
      Txt(buildList<String>{add("${rows.size} шт.");if(used!=null&&limit!=null&&limit>0)add("${formatTraffic(used)} / ${formatTraffic(limit)}");sub?.expiresAt?.let{add(java.text.DateFormat.getDateInstance().format(java.util.Date(it)))}}.joinToString(" · "),size=12,secondary=true)
     }
    }
    items(rows.size,key={"server:${rows[it].id}"}){index->
     val s=rows[index];val selected=s.id==store.selected;val ping=runtime.pings[s.id]?:s.ping
     val shape=RoundedCornerShape(topStart=if(index==0)24.dp else 0.dp,topEnd=if(index==0)24.dp else 0.dp,bottomStart=if(index==rows.lastIndex)24.dp else 0.dp,bottomEnd=if(index==rows.lastIndex)24.dp else 0.dp)
     Box(Modifier.then(if(animateRows)Modifier.animateItem(tween(140),spring(.87f,500f),tween(100))else Modifier).fillMaxWidth().clip(shape).background(c.surface)){
     Row(Modifier.fillMaxWidth().selectable(selected,role=Role.RadioButton,onClick={runtime.selectServer(s.id)}).heightIn(min=64.dp).padding(start=14.dp,end=6.dp,top=5.dp,bottom=5.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
      Flag(s.flag,38.dp)
      Column(Modifier.weight(1f)){Text(hyperServerName(s),fontFamily=LocalAppFont.current,fontSize=15.sp,lineHeight=19.sp,maxLines=2);Text(s.protocol,fontFamily=LocalAppFont.current,fontSize=12.sp,lineHeight=16.sp,color=c.onSurfaceVariant,maxLines=1)}
      val ink=when{ping==null||ping<0->c.onSurfaceVariant;ping<60->if(LocalLook.current.dark)Color(0xff55d68a)else Color(0xff08743e);ping<120->if(LocalLook.current.dark)Color(0xffffb66f)else Color(0xff9a4d00);else->c.error}
      val checking=s.id in runtime.checking
      Box(Modifier.widthIn(min=48.dp).heightIn(min=48.dp).clip(RoundedCornerShape(12.dp)).clickable(enabled=!checking,role=Role.Button,onClickLabel=L10n.text("Проверить пинг")){runtime.ping(s.id)}.padding(horizontal=5.dp),contentAlignment=Alignment.Center){
       if(checking)CircularProgressIndicator(Modifier.size(16.dp),strokeWidth=2.dp)
       else Text(if(runtime.failures.containsKey(s.id))"—" else ping?.takeIf{it>=0}?.let{"$it мс"}?:"—",fontFamily=LocalAppFont.current,fontSize=14.sp,style=androidx.compose.ui.text.TextStyle(fontFeatureSettings="tnum"),color=ink,maxLines=1)
      }
      Box(Modifier.size(22.dp).background(if(selected)c.primary else Color.Transparent,CircleShape).border(1.dp,if(selected)c.primary else c.outline,CircleShape),contentAlignment=Alignment.Center){androidx.compose.animation.AnimatedVisibility(selected,enter=if(LocalLook.current.reduced)androidx.compose.animation.EnterTransition.None else androidx.compose.animation.scaleIn(),exit=if(LocalLook.current.reduced)androidx.compose.animation.ExitTransition.None else androidx.compose.animation.scaleOut()){PhIcon(Ph.Check,null,Modifier.size(15.dp),c.onPrimary)}}
      IconButton(onClick={menu=s},modifier=Modifier.size(40.dp)){PhIcon(Ph.MoreHoriz,"Действия сервера",Modifier.size(18.dp))}
     }
     if(index>0)HorizontalDivider(Modifier.align(Alignment.TopCenter).padding(horizontal=18.dp),color=c.outlineVariant)
     }
    }
   }
  }
 }

  HyperHeader("Серверы",add,{runtime.pingAll(pool)},if(scroll.firstVisibleItemIndex>0)1f else (scroll.firstVisibleItemScrollOffset/threshold).coerceIn(0f,1f),backdrop=headerLayer,tools={
   HyperServerTools(sortOptions,sort,{sort=it;store.text("hyper:servers:sort",it)},filterOptions,visible,{visible=it})
  })
 }
 if(folderEditor)FolderEditor(store,editingFolder){folderEditor=false;editingFolder=null}
 SubscriptionActions(store,subscriptionMenu,{subscriptionMenu=null}){if(filter==it)filter=null}
 menu?.let{s->AppDialog(hyperServerName(s),{menu=null}){
  Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
   Flag(s.flag,38.dp);Column{Txt(s.protocol,size=15,bold=true);Txt(s.source,size=12,secondary=true)}
  }
  val ping=runtime.pings[s.id]?:s.ping
  Txt(if(ping!=null&&ping>=0)"Задержка: $ping мс" else "Задержка не измерена",size=13,secondary=true)
  (runtime.failures[s.id]?:runtime.reports[s.id])?.let{Txt(it,size=12,maxLines=8,secondary=true)}
  SettingRow("Проверить сервер",onClick={runtime.ping(s.id);menu=null});ChoiceRow("Избранное",s.id in store.favorites,{store.favorite(s.id);menu=null})
  store.folders.forEach{entry->ChoiceRow(entry.name,s.id in entry.servers,{
   store.saveFolder(entry.id,entry.name,if(s.id in entry.servers)entry.servers-s.id else entry.servers+s.id)
  })}
  SettingRow("Новая папка",onClick={menu=null;editingFolder=Folder("","",listOf(s.id));folderEditor=true})
 }}
}
@Composable private fun HyperServerTools(sortOptions:List<Pair<String,String>>,sort:String,onSort:(String)->Unit,filterOptions:List<Pair<String,String>>,filter:String,onFilter:(String)->Unit){
 val c=MaterialTheme.colorScheme;var open by remember{mutableStateOf(false)}
 Box(Modifier.size(44.dp)){
  IconButton(onClick={open=!open},modifier=Modifier.size(44.dp).semantics{contentDescription="Фильтр и сортировка"}){
   PhIcon(Ph.Sliders,null,tint=if(sort!="original"||filter!="all")c.primary else c.onSurface)
  }
  if(open)HyperPopup({open=false},224){active->
   val groups=listOf(Triple("Сортировка",sortOptions,sort),Triple("Фильтр",filterOptions,filter))
   groups.forEachIndexed{i,(title,options,current)->
    if(i>0)HorizontalDivider(Modifier.padding(vertical=4.dp),color=c.outlineVariant)
    Txt(title,Modifier.padding(start=12.dp,top=4.dp,bottom=2.dp),size=12,secondary=true)
    options.forEach{(id,label)->val checked=id==current
     Row(Modifier.fillMaxWidth().heightIn(min=34.dp).clip(RoundedCornerShape(12.dp)).background(if(checked)c.primaryContainer else Color.Transparent).selectable(checked,enabled=active,role=Role.RadioButton,onClick={open=false;if(i==0)onSort(id)else onFilter(id)}).padding(horizontal=12.dp),verticalAlignment=Alignment.CenterVertically){
      Txt(label,Modifier.weight(1f),size=14);if(checked)PhIcon(Ph.Check,null,Modifier.size(17.dp),c.primary)
     }
    }
   }
  }
 }
}

@Composable private fun HyperSearch(value:String,onChange:(String)->Unit,hint:String){
 val c=MaterialTheme.colorScheme
 Row(Modifier.fillMaxWidth().padding(top=10.dp).height(44.dp).background(c.surfaceContainerHigh,RoundedCornerShape(22.dp)).padding(horizontal=16.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
  PhIcon(Ph.Search,null,tint=c.onSurfaceVariant)
  Box(Modifier.weight(1f)){if(value.isEmpty())Txt(hint,size=15,secondary=true);androidx.compose.foundation.text.BasicTextField(value,onChange,Modifier.fillMaxWidth(),singleLine=true,textStyle=MaterialTheme.typography.bodyLarge.copy(color=c.onSurface,fontFamily=LocalAppFont.current,fontSize=16.sp))}
 }
}
@Composable private fun HyperGlyph(icon:Ph,color:Long){Box(Modifier.size(36.dp).background(Color(color),CircleShape),contentAlignment=Alignment.Center){PhIcon(icon,null,Modifier.size(20.dp),Color.White)}}
@Composable internal fun HyperSettings(store:UiStore,open:(String)->Unit){
 val c=MaterialTheme.colorScheme;var query by rememberSaveable{mutableStateOf("")}
 val labels=listOf("Режим","Маршрутизация","DNS","Ядро")
 val values=listOf(when(store.connectionOutput){"proxy"->"SOCKS";"both"->"TUN + SOCKS";else->"TUN"},store.mode,DnsProfiles.label(store),"Xray")
 val routes=listOf("connection","tunnel","dns","advanced")
 val icons=listOf(Ph.Tune,Ph.AltRoute,Ph.Language,Ph.Memory)
 val headerLayer=rememberLayerBackdrop()
 val scroll=rememberScrollState();val threshold=with(LocalDensity.current){36.dp.toPx()}
 Box(Modifier.fillMaxSize()){
 Column(Modifier.fillMaxSize().layerBackdrop(headerLayer).background(c.background).verticalScroll(scroll).padding(horizontal=16.dp).padding(top=52.dp,bottom=16.dp+LocalFloatingDockInset.current),verticalArrangement=Arrangement.spacedBy(10.dp)){
  Text("Настройки",fontSize=34.sp,fontWeight=FontWeight.Light,fontFamily=LocalAppFont.current);HyperSearch(query,{query=it},"Поиск настроек")
  if(query.isBlank()){
   repeat(2){row->Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)){
    repeat(2){col->val i=row*2+col;Column(Modifier.weight(1f).heightIn(min=108.dp).clip(RoundedCornerShape(24.dp)).background(c.surface).clickable{open(routes[i])}.padding(14.dp),verticalArrangement=Arrangement.spacedBy(5.dp)){
     HyperGlyph(icons[i],listOf(0xff3482ff,0xff7c6cf2,0xff12b560,0xffff8a1f)[i]);Txt(labels[i],size=13,secondary=true);Txt(values[i],size=16,maxLines=2)
    }}
   }}
  }
  listOf("Соединение" to listOf("Kill Switch" to "kill","Раздельный туннель" to "split","DNS" to "dns","Маршрутизация" to "tunnel","Раздача VPN" to "lan-sharing","Подробные настройки" to "advanced"),"Приложение" to listOf("Оформление" to "appearance","Язык" to "language","Диагностика" to "diagnostics","Обновления" to "updates","О приложении" to "about")).forEach{(group,items)->
   val shown=items.filter{it.first.contains(query,true)};if(shown.isNotEmpty()){
    Txt(group,size=13,secondary=true);Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(c.surface)){
     shown.forEachIndexed{i,(name,route)->
      if(i>0)HorizontalDivider(Modifier.padding(horizontal=18.dp),color=c.outlineVariant)
      val (icon,color)=hyperSettingGlyph(route)
      Row(Modifier.fillMaxWidth().clickable{open(route)}.heightIn(min=60.dp).padding(horizontal=18.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)){
       HyperGlyph(icon,color);Column(Modifier.weight(1f)){Txt(name,size=16);if(route=="kill")Txt("Нет VPN — нет сети",size=12,secondary=true)}
       when(route){
        "kill"->HyperSwitch(store.killSwitch,name){enabled->store.toggle("killSwitch",enabled);if(enabled){store.text("backend","Обычный");if(store.proxyOnly)store.text("connectionOutput","tun")}}
        "split"->HyperSwitch(store.splitApps!="all",name){enabled->if(!enabled)store.text("splitApps","all")else if(store.splitPackages.isEmpty())open("split")else store.text("splitApps","exclude")}
        else->PhIcon(Ph.ChevronRight,null,Modifier.size(16.dp),c.onSurfaceVariant)
       }
      }
     }
    }
   }
  }
 }
 HyperHeader("Настройки",progress=(scroll.value/threshold).coerceIn(0f,1f),backdrop=headerLayer)
 }
}

private enum class Ph(val glyph:String){
 Folder("\ue24a"),
 Back("\ue138"), Palette("\ue6c8"), Translate("\ue4a2"), Activity("\ue000"), Info("\ue2ce"), Wifi("\ue4ea"), Path("\ue39c"), Globe("\ue28c"), Sliders("\ue432"), Moon("\ue330"), Terminal("\ueae8"),
 Clipboard("\ue198"), Qr("\ue3e6"), Pencil("\ue3b4"),
 Add("\ue3d4"), 
AltRoute("\ued3c"), 
Check("\ue182"), 
ChevronRight("\ue13a"), 
Dns("\ue28a"), 
FlashOn("\ue2de"), 
Home("\ue40c"), 
Language("\ue28e"), 
Layers("\ue466"), 
Memory("\ue610"), 
MoreHoriz("\ue1fe"), 
PowerSettingsNew("\ue3da"), 
Refresh("\ue094"), 
Search("\ue30c"), 
Settings("\ue272"), 
Shield("\ue410"), 
Shuffle("\ue422"), 
Speed("\uee74"), 
Tune("\ue434")
}
private val PhFont=androidx.compose.ui.text.font.FontFamily(androidx.compose.ui.text.font.Font(R.font.phosphor))
@Composable private fun PhIcon(icon:Ph,description:String?,modifier:Modifier=Modifier.size(24.dp),tint:Color=LocalContentColor.current,filled:Boolean=false){
 Box(modifier.then(if(description!=null)Modifier.semantics{contentDescription=L10n.text(description)}else Modifier),contentAlignment=Alignment.Center){
  BoxWithConstraints(Modifier.fillMaxSize(),contentAlignment=Alignment.Center){Text(icon.glyph,fontFamily=if(filled)PhFillFont else PhFont,fontSize=minOf(maxWidth,maxHeight).value.sp,lineHeight=minOf(maxWidth,maxHeight).value.sp,maxLines=1,color=tint)}
 }
}

private val PhFillFont=androidx.compose.ui.text.font.FontFamily(androidx.compose.ui.text.font.Font(R.font.phosphor_fill))
@Composable private fun Modifier.hyperPress(interaction:MutableInteractionSource,target:Float=.96f):Modifier{
 val pressed by interaction.collectIsPressedAsState()
 val reduced=LocalLook.current.reduced
 val scale by animateFloatAsState(if(pressed&&!reduced)target else 1f,if(reduced)snap()else spring(.74f,550f),label="HyperOS press")
 return graphicsLayer{scaleX=scale;scaleY=scale}
}

private val hyperFlagEmoji=Regex("["+String(Character.toChars(0x1F1E6))+"-"+String(Character.toChars(0x1F1FF))+"]{2}")
private fun hyperServerName(server:Server)=hyperFlagEmoji.replace(server.name,"").trim().ifBlank{"Сервер"}

@Composable internal fun HyperSwitch(checked:Boolean,label:String,enabled:Boolean=true,onChange:(Boolean)->Unit){
 val c=MaterialTheme.colorScheme;val reduced=LocalLook.current.reduced
 val touch=remember{MutableInteractionSource()};val pressed by touch.collectIsPressedAsState()
 val width by animateDpAsState(if(pressed&&!reduced)32.dp else 26.dp,if(reduced)snap()else tween(180),label="Switch grip")
 val x by animateDpAsState(if(checked)49.dp-width else 3.dp,if(reduced)snap()else spring(.76f,520f),label="Switch position")
 val track by animateColorAsState(if(checked)c.primary else c.onSurface.copy(alpha=.16f),if(reduced)snap()else tween(250),label="Switch track")
 Box(Modifier.size(52.dp,32.dp).clip(CircleShape).background(track).alpha(if(enabled)1f else .55f).toggleable(checked,enabled=enabled,interactionSource=touch,indication=null,role=Role.Switch,onValueChange=onChange).semantics{contentDescription=L10n.text(label)}){
  Box(Modifier.offset(x=x,y=3.dp).size(width,26.dp).shadow(2.dp,CircleShape).background(Color.White,CircleShape))
 }
}

private fun hyperSettingGlyph(key:String):Pair<Ph,Long> = when(key){
 "kill","Kill switch","Kill Switch"->Ph.Shield to 0xffe35451
 "split","Раздельное туннелирование"->Ph.AltRoute to 0xff7c6cf2
 "dns","DNS"->Ph.Globe to 0xff16a874
 "tunnel","Маршрутизация"->Ph.Path to 0xff577be9
 "connection","Подключение"->Ph.PowerSettingsNew to 0xff3482ff
 "lan-sharing","Раздача VPN","Локальная сеть"->Ph.Wifi to 0xff12aebd
 "appearance","Оформление"->Ph.Palette to 0xffbd64be
 "language","Язык"->Ph.Translate to 0xff3b8adf
 "diagnostics","Диагностика"->Ph.Activity to 0xffef8a28
 "updates","Обновления"->Ph.Refresh to 0xff16a874
 "about","О приложении"->Ph.Info to 0xff73829e
 "probe","Проверка серверов"->Ph.Speed to 0xffef8a28
 else->Ph.Sliders to 0xff6b78ce
}

@Composable internal fun HyperDetailRow(title:String,subtitle:String?,value:String?,showGlyph:Boolean,onClick:(()->Unit)?,trailing:(@Composable ()->Unit)?){
 val c=MaterialTheme.colorScheme
 val (icon,color)=hyperSettingGlyph(title)
 Row(Modifier.fillMaxWidth().then(if(onClick!=null)Modifier.clickable(onClick=onClick)else Modifier).heightIn(min=60.dp).padding(horizontal=16.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
  if(showGlyph)HyperGlyph(icon,color)
  Column(Modifier.weight(1f)){Txt(title,size=15);if(subtitle!=null)Txt(subtitle,size=12,secondary=true)}
  if(trailing!=null)trailing()else{
   if(value!=null)Txt(value,Modifier.widthIn(max=104.dp),size=12,secondary=true)
   if(onClick!=null)PhIcon(Ph.ChevronRight,null,Modifier.size(16.dp),c.onSurfaceVariant)
  }
 }
}

@Composable internal fun HyperDetailFrame(title:String,back:()->Unit,content:@Composable ColumnScope.()->Unit){
 val layer=rememberLayerBackdrop();val scroll=rememberScrollState();val threshold=with(LocalDensity.current){36.dp.toPx()}
 Box(Modifier.fillMaxSize()){
  Column(Modifier.fillMaxSize().layerBackdrop(layer).background(MaterialTheme.colorScheme.background).verticalScroll(scroll).padding(horizontal=16.dp).padding(top=52.dp,bottom=24.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
   Text(L10n.text(title),fontFamily=LocalAppFont.current,fontSize=30.sp,lineHeight=38.sp,fontWeight=FontWeight.Light)
   content()
  }
  HyperHeader(title,progress=(scroll.value/threshold).coerceIn(0f,1f),backdrop=layer,back=back)
 }
}

@Composable internal fun HyperAppearanceSettings(store:UiStore,open:(String)->Unit){
 val c=MaterialTheme.colorScheme
 Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(12.dp)){
  Txt("Дизайн приложения",Modifier.padding(horizontal=6.dp),size=13,secondary=true)
  listOf(listOf("material" to "Material", "glassy" to "Glassy"),listOf("nothing" to "Nothing", "hyperos" to "HyperOS")).forEach{pair->
   Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)){
    pair.forEach{(id,label)->DesignTile(label,id=="glassy",store.design==id,Modifier.weight(1f)){store.text("design",id)}}
   }
  }
  Txt("Цветовая тема",Modifier.padding(horizontal=6.dp,vertical=2.dp),size=13,secondary=true)
  Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(c.surface).selectableGroup().padding(4.dp),horizontalArrangement=Arrangement.spacedBy(4.dp)){
   listOf("system" to "Системная","light" to "Светлая","dark" to "Тёмная").forEach{(id,label)->
    val active=store.theme==id
    Box(Modifier.weight(1f).heightIn(min=44.dp).clip(RoundedCornerShape(16.dp)).background(if(active)c.primaryContainer else Color.Transparent).selectable(active,role=Role.RadioButton,onClick={store.text("theme",id)}).padding(horizontal=4.dp,vertical=8.dp),contentAlignment=Alignment.Center){
     Txt(label,size=13,bold=active,color=if(active)c.primary else c.onSurfaceVariant,maxLines=1)
    }
   }
  }
  Txt("Интерфейс",Modifier.padding(horizontal=6.dp,vertical=2.dp),size=13,secondary=true)
  Panel{
   SettingRow("Шрифт",icon=Icons.Outlined.Settings,value=appFontLabel(store),onClick={open("fonts")})
   Sep()
   SettingRow("Меньше движения",subtitle="Без пружинных переходов и анимаций списка",trailing={HyperSwitch(store.reduceMotion,"Меньше движения"){store.toggle("motion",it)}})
  }
 }
}
