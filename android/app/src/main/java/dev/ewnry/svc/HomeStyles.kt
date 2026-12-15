package dev.ewnry.svc

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.unit.*

data class HomePresentation(val style:String,val shape:String,val position:String)
val LocalHomePresentation=staticCompositionLocalOf<HomePresentation?>{null}
val LocalHomePreview=staticCompositionLocalOf{false}
val LocalHomePreviewState=staticCompositionLocalOf{"connected"}
fun homeStyles(glass:Boolean)=if(glass)listOf("classic" to "Классический","compact" to "Плавающий")else listOf("expressive" to "Expressive","classic" to "Классический","orbit" to "Орбита","compact" to "Компактный")
fun homeDefaults(style:String,glass:Boolean)=when(style){
 "compact"->HomePresentation(style,if(glass)"circle"else"square","bottom")
 "orbit"->HomePresentation(style,"circle","bottom")
 else->HomePresentation("classic","default","bottom")
}
fun homeKey(store:UiStore,key:String)="home:${store.design}:$key"
@Composable fun homeStyle(store:UiStore):String{
 store.homeRevision
 val saved=LocalHomePresentation.current?.style?:store.preference(homeKey(store,"style"),if(LocalLook.current.glass)"classic"else"expressive")
 return saved.takeIf{key->homeStyles(LocalLook.current.glass).any{it.first==key}}?:"classic"
}
@Composable fun homeShape(store:UiStore):String=homeDefaults(homeStyle(store),LocalLook.current.glass).shape
fun homeButtonShape(value:String,glass:Boolean):Shape=when(value){
 "circle"->CircleShape
 "square"->RoundedCornerShape(38.dp)
 else->if(glass)CircleShape else RoundedCornerShape(topStart=68.dp,topEnd=68.dp,bottomEnd=24.dp,bottomStart=68.dp)
}

@Composable fun ConnectionScreen(store:UiStore,tunnel:()->Unit,connect:()->Unit,servers:()->Unit={},add:(()->Unit)?=null){
 if(LocalLook.current.hyper){HyperHome(store,connect,servers);return}
 if(LocalLook.current.nothing){NothingHome(store,tunnel,connect,servers,add);return}
 val style=homeStyle(store)
 if(!LocalLook.current.glass&&style=="expressive"){ExpressiveHome(store,tunnel,connect,servers,add);return}
 Column(Modifier.fillMaxSize()){
  Box(Modifier.weight(1f)){
   BoxWithConstraints(Modifier.fillMaxSize()){
   if(style=="classic"&&maxWidth<=maxHeight)LegacyConnectionScreen(store,tunnel,connect)
   else StyledConnectionScreen(store,style,tunnel,connect,servers)
   }
  }
  if(store.product=="SDP")DpiSelectedStrategy(store,servers)else{SelectedServer(store,servers);HomeProxyConnections(store)}
 }
}

@Composable private fun StyledConnectionScreen(store:UiStore,style:String,tunnel:()->Unit,connect:()->Unit,servers:()->Unit){
 val runtime=LocalVpnRuntime.current;val preview=LocalHomePreview.current
 val state=if(preview)LocalHomePreviewState.current else runtime.state
 val connected=state=="connected";val busy=state in listOf("connecting","stopping")
 val available by NetworkAccess.available.collectAsState();val latency by VpnStatus.latency.collectAsState()
 val glass=LocalLook.current.glass;val colors=MaterialTheme.colorScheme
 val status=when{state=="stopping"->"Отключение…";connected&&!available&&!preview->"Ожидание сети…";connected->"Подключено";busy->"Подключение…";else->"Не подключено"}
 val detail=if(state=="stopping")""else if(connected){if(preview)"00:12:48"else runtime.elapsed}else if(busy){if(preview)"Запускаем VPN"else runtime.stage}else if(store.tgws)"Для Telegram"else if(store.product=="SDP")"Simple DPI Bypass"else"Simple VPN Client"
 @Composable fun route(){
  Row(Modifier.glassClip(CircleShape).then(if(glass)Modifier.rpcChrome(CircleShape)else Modifier.glassBackground(colors.surfaceContainerHigh,CircleShape)).clickable(onClick=tunnel).padding(horizontal=16.dp,vertical=11.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){Txt(if(store.product=="SDP")if(store.tgws)"Telegram"else if(store.rootedTransport)"Root"else"Локальный режим"else store.mode,size=14);VIcon(Icons.Outlined.ExpandMore,null,Modifier.size(18.dp))}
 }
 @Composable fun stats(){
  Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly){
   Column(horizontalAlignment=Alignment.CenterHorizontally){Txt("Время",size=12,secondary=true);Txt(detail,Modifier.padding(top=5.dp),size=18,bold=true)}
   Column(horizontalAlignment=Alignment.CenterHorizontally){Txt("Задержка",size=12,secondary=true);Txt(if(preview)"42 ms"else latency?.let{if(it<0)"—"else"$it ms"}?:"—",Modifier.padding(top=5.dp),size=18,bold=true)}
  }
 }
 BoxWithConstraints(Modifier.fillMaxSize()){
  val landscape=maxWidth>maxHeight
  val short=maxHeight<480.dp
  if(landscape){
   Row(Modifier.fillMaxSize().padding(horizontal=24.dp,vertical=8.dp),horizontalArrangement=Arrangement.spacedBy(24.dp),verticalAlignment=Alignment.CenterVertically){
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)){
     ProductSwitcher(store,size=20);Txt(status,size=22,bold=true);Txt(detail,size=13,secondary=true)
     route()
    }
    Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally){HomePower(store,connected,busy,connect,small=true,landscape=true);Spacer(Modifier.height(8.dp));Txt(if(state=="stopping")"Отключение…"else if(busy)"Отменить"else if(connected)"Отключиться"else"Подключиться",size=15,bold=true)}
   }
  }else if(style=="compact"){
   Column(Modifier.fillMaxSize().padding(horizontal=24.dp),horizontalAlignment=Alignment.CenterHorizontally){
    Row(Modifier.fillMaxWidth().padding(top=20.dp,bottom=18.dp),verticalAlignment=Alignment.CenterVertically){ProductSwitcher(store,Modifier.weight(1f));route()}
    Spacer(Modifier.weight(1f))
    HomeStatus(status,if(connected)""else detail)
    Spacer(Modifier.height(24.dp))
    HomePower(store,connected,busy,connect,small=true)
    Txt(if(state=="stopping")"Отключение…"else if(busy)"Отменить"else if(connected)"Отключиться"else"Подключиться",Modifier.padding(top=16.dp).glassClip(CircleShape).clickable(onClick=connect).padding(10.dp),size=17,bold=true,color=colors.primary)
    Spacer(Modifier.height(if(short)16.dp else 24.dp))
    if(connected)stats()
    Spacer(Modifier.height(if(short)16.dp else 28.dp))
   }
  }else{
   Column(Modifier.fillMaxSize().padding(horizontal=24.dp),horizontalAlignment=Alignment.CenterHorizontally){
    Row(Modifier.fillMaxWidth().padding(top=20.dp)){ProductSwitcher(store)}
    Spacer(Modifier.weight(1f))
    HomeStatus(status,detail);Spacer(Modifier.height(if(short)18.dp else 30.dp))
    Box(contentAlignment=Alignment.Center){
     val angle=if(busy&&!LocalLook.current.reduced)rememberInfiniteTransition(label="connection orbit").animateFloat(0f,360f,infiniteRepeatable(tween(1600,easing=LinearEasing)),label="orbit").value else 0f
     Canvas(Modifier.size(if(short)190.dp else 228.dp).graphicsLayer{rotationZ=angle}){
      drawCircle(colors.primary.copy(alpha=.12f),style=androidx.compose.ui.graphics.drawscope.Stroke(3.dp.toPx()))
      if(glass||busy)drawArc(colors.primary,startAngle=-90f,sweepAngle=if(connected)360f else if(busy)100f else 42f,useCenter=false,style=androidx.compose.ui.graphics.drawscope.Stroke(3.dp.toPx(),cap=StrokeCap.Round))
     }
     HomePower(store,connected,busy,connect,small=short)
    }
    Txt(if(state=="stopping")"Отключение…"else if(busy)"Отменить"else if(connected)"Отключиться"else"Подключиться",Modifier.padding(top=16.dp).glassClip(CircleShape).clickable(onClick=connect).padding(10.dp),size=17,bold=true,color=colors.primary)
    Spacer(Modifier.height(16.dp));route();Spacer(Modifier.weight(1f))
   }
  }
 }
}
@Composable private fun HomeStatus(status:String,detail:String){
 AnimatedContent(status,label="home status"){Txt(it,size=26,bold=true)}
 if(detail.isNotBlank())Txt(detail,Modifier.padding(top=8.dp),size=14,secondary=true)
}
@Composable internal fun HomePower(store:UiStore,connected:Boolean,busy:Boolean,connect:()->Unit,small:Boolean,landscape:Boolean=false){
 val choice=homeShape(store);val glass=LocalLook.current.glass;val shape=homeButtonShape(choice,glass)
 val size=if(landscape)88.dp else if(small)132.dp else 184.dp;val colors=MaterialTheme.colorScheme
 val interaction=remember{MutableInteractionSource()};val pressed by interaction.collectIsPressedAsState()
 val scale by animateFloatAsState(if(pressed).95f else 1f,if(LocalLook.current.reduced)snap()else spring(.8f,550f),label="power press")
 Box(Modifier.size(size).graphicsLayer{scaleX=scale;scaleY=scale}.then(if(glass)Modifier.rpcChrome(shape)else Modifier.glassBackground(if(connected)colors.primary else colors.primaryContainer,shape)).glassClip(shape).clickable(interaction,null,onClick=connect),contentAlignment=Alignment.Center){
  if(busy)AppActivityIndicator(Modifier.size(44.dp),color=if(glass)colors.primary else if(connected)colors.onPrimary else colors.onPrimaryContainer)
  else VIcon(if(connected)Icons.Outlined.Check else Icons.Outlined.PowerSettingsNew,if(connected)"Отключиться"else"Подключиться",Modifier.size(if(small)44.dp else 60.dp),if(glass)colors.primary else if(connected)colors.onPrimary else colors.onPrimaryContainer)
 }
}

@Composable fun HomeStyleSettings(store:UiStore){
 val glass=LocalLook.current.glass
 val styles=homeStyles(glass);val style=homeStyle(store)
 val colors=MaterialTheme.colorScheme
 Column(verticalArrangement=Arrangement.spacedBy(20.dp)){
  styles.chunked(2).forEach{row->Row(horizontalArrangement=Arrangement.spacedBy(14.dp)){
   row.forEach{(key,label)->
    val selected=style==key
    val frame=RoundedCornerShape(24.dp)
    Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(10.dp)){
     Box(Modifier.fillMaxWidth().clip(frame).border(if(selected)2.dp else 1.dp,if(selected)colors.primary else colors.outlineVariant.copy(alpha=.45f),frame)){
      HomeLayoutPreview(store,homeDefaults(key,glass),Modifier.fillMaxWidth().aspectRatio(.53f))
     }
     Row(Modifier.fillMaxWidth().heightIn(min=48.dp).clip(CircleShape).clickable{store.text(homeKey(store,"style"),key)}.padding(horizontal=6.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
      Box(Modifier.size(22.dp).border(1.5.dp,if(selected)colors.primary else colors.onSurfaceVariant,CircleShape).background(if(selected)colors.primary else Color.Transparent,CircleShape),contentAlignment=Alignment.Center){if(selected)VIcon(Icons.Outlined.Check,null,Modifier.size(15.dp),colors.onPrimary)}
      Txt(label,size=14,bold=selected)
     }
    }
   }
   if(row.size==1)Spacer(Modifier.weight(1f))
  }}
 }
}
@Composable internal fun HomeLayoutPreview(store:UiStore,presentation:HomePresentation,modifier:Modifier,roundness:Float?=null){
 Box(modifier.padding(5.dp).clip(RoundedCornerShape(18.dp))){
  androidx.compose.ui.layout.Layout(content={
   AppDesign(store){val nativeLook=LocalRpcLook.current;CompositionLocalProvider(LocalRpcLook provides if(roundness!=null)nativeLook.copy(roundness=roundness)else nativeLook,LocalHomePresentation provides presentation,LocalHomePreview provides true){
    Column(Modifier.fillMaxSize()){
     Row(Modifier.fillMaxWidth().padding(horizontal=22.dp,vertical=12.dp)){Txt("9:41",Modifier.weight(1f),size=12,bold=true);VIcon(Icons.Outlined.Wifi,null,Modifier.size(14.dp));Spacer(Modifier.width(6.dp));VIcon(Icons.Outlined.BatteryFull,null,Modifier.size(14.dp))}
     Box(Modifier.weight(1f)){ConnectionScreen(store,{},{},{})}
     LiquidNavigation(0){}
    }
   }}
  },modifier=Modifier.fillMaxSize()) {measurables,constraints->
   val width=360.dp.roundToPx();val scale=constraints.maxWidth.toFloat()/width;val height=(constraints.maxHeight/scale).toInt()
   val child=measurables.single().measure(Constraints.fixed(width,height))
   layout(constraints.maxWidth,constraints.maxHeight){child.placeWithLayer(0,0){scaleX=scale;scaleY=scale;transformOrigin=TransformOrigin(0f,0f)}}
  }
  Box(Modifier.matchParentSize().clickable{store.text(homeKey(store,"style"),presentation.style)})
 }
}
