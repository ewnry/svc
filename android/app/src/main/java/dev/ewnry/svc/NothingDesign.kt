package dev.ewnry.svc

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal fun nothingColors(dark:Boolean):ColorScheme {
 val canvas=if(dark)Color.Black else Color(0xFFF2F2F2)
 val ink=if(dark)Color.White else Color.Black
 val muted=if(dark)Color(0xFF8E8E93) else Color(0xFF626267)
 val panel=if(dark)Color(0xFF1B1B1D) else Color.White
 val raised=if(dark)Color(0xFF232323) else Color(0xFFDFDED9)
 val line=if(dark)Color(0xFF2C2C2E) else Color(0xFFDCDCDC)
 return (if(dark)darkColorScheme()else lightColorScheme()).copy(
  primary=ink,onPrimary=canvas,primaryContainer=raised,onPrimaryContainer=ink,inversePrimary=canvas,
  secondary=muted,onSecondary=canvas,secondaryContainer=raised,onSecondaryContainer=ink,
  tertiary=muted,onTertiary=canvas,tertiaryContainer=raised,onTertiaryContainer=ink,
  background=canvas,onBackground=ink,surface=canvas,onSurface=ink,onSurfaceVariant=muted,
  surfaceTint=Color.Transparent,surfaceVariant=panel,surfaceContainerLowest=canvas,surfaceContainerLow=panel,
  surfaceContainer=panel,surfaceContainerHigh=raised,surfaceContainerHighest=raised,
  surfaceDim=panel,surfaceBright=canvas,outline=muted,outlineVariant=line,inverseSurface=ink,inverseOnSurface=canvas)
}

private val numerals=listOf(
 "011110/110011/100001/100001/100001/100001/100001/110011/011110",
 "001100/011100/001100/001100/001100/001100/001100/001100/011110",
 "011110/110011/000011/000110/001100/011000/110000/110000/111111",
 "111110/000011/000011/000110/001110/000011/000011/110011/011110",
 "000110/001110/011110/110110/100110/111111/000110/000110/000110",
 "111111/110000/110000/111110/000011/000011/000011/110011/011110",
 "001110/011000/110000/111110/110011/110011/110011/110011/011110",
 "111111/000011/000110/000110/001100/001100/011000/011000/011000",
 "011110/110011/110011/110011/011110/110011/110011/110011/011110",
 "011110/110011/110011/110011/011111/000011/000011/000110/011100"
).map{it.split('/')}

@Composable internal fun NothingNumber(value:String,size:Int,modifier:Modifier=Modifier,color:Color=MaterialTheme.colorScheme.onSurface){
 if(value.any{it !in "0123456789:"}){Text(value,modifier,color=color,fontSize=size.sp);return}
 val cells=value.sumOf{if(it==':')3L else 7L}.toInt()-1
 Canvas(modifier.width((size*cells/10f).dp).height((size*.95f).dp).semantics{contentDescription=value}){
  val u=minOf(this.size.width/cells,this.size.height/9)
  var x=0
  value.forEach{digit->
   if(digit==':'){for(y in listOf(2,6))drawCircle(color,u*.40f,Offset((x+.5f)*u,(y+.5f)*u));x+=3}
   else{numerals[digit-'0'].forEachIndexed{y,row->row.forEachIndexed{i,dot->if(dot=='1')drawCircle(color,u*.45f,Offset((x+i+.5f)*u,(y+.5f)*u))}};x+=7}
  }
 }
}

@Composable internal fun NothingPreview(modifier:Modifier=Modifier,dark:Boolean=LocalLook.current.dark){
 val c=nothingColors(dark)
 BoxWithConstraints(modifier.background(c.background),contentAlignment=Alignment.Center){
  val unit=minOf(maxWidth,maxHeight)
  Column(horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(unit*.10f)){
   NothingNumber("00:00:00",(unit.value*.16f).toInt().coerceAtLeast(3),color=c.onSurface)
   Box(Modifier.size(unit*.35f).background(c.surfaceContainerLow,CircleShape),contentAlignment=Alignment.Center){NothingIcon(Icons.Outlined.PowerSettingsNew,null,Modifier.size(unit*.15f),c.onSurface)}
   Row(horizontalArrangement=Arrangement.spacedBy(unit*.05f)){repeat(3){Box(Modifier.size(unit*.14f,unit*.032f).background(if(it==0)c.primary else c.outlineVariant,CircleShape))}}
  }
 }
}

@Composable internal fun NothingAppearance(store:UiStore,open:(String)->Unit){
 Txt("Дизайн приложения",size=15,bold=true)
 Panel{
  listOf("material" to "Material","glassy" to "Glassy","nothing" to "Nothing","hyperos" to "HyperOS").forEachIndexed{i,(id,title)->
   if(i>0)Sep();ChoiceRow(title,store.design==id,{store.text("design",id)})
  }
 }
 Spacer(Modifier.height(8.dp))
 Txt("Цветовая тема",size=15,bold=true)
 Panel{
  listOf("system" to "Система","light" to "Светлая","dark" to "Тёмная").forEachIndexed{i,(id,title)->
   if(i>0)Sep();ChoiceRow(title,store.theme==id,{store.text("theme",id)})
  }
 }
 Spacer(Modifier.height(8.dp))
 Txt("Интерфейс",size=15,bold=true)
 Panel{
  NothingRow("Шрифт",value=appFontLabel(store),onClick={open("fonts")})
  NothingRow("Меньше движения",subtitle="Без перемещений и пружинных эффектов",trailing={NothingToggle(store.reduceMotion,{store.toggle("motion",it)},true)})
  var timer by remember(store){mutableStateOf(store.preference("nothing:timer","always"))}
  NothingRow("Таймер",subtitle="Показывать до подключения",trailing={NothingToggle(timer=="always",{timer=if(it)"always"else"active";store.text("nothing:timer",timer)},true)})
 }
 Spacer(Modifier.height(8.dp))
 Txt("Нижняя панель",size=15,bold=true)
 Column(Modifier.selectableGroup(),verticalArrangement=Arrangement.spacedBy(8.dp)){
  NothingDockStyle.entries.forEach{style->
   val selected=store.nothingDock==style
   val c=MaterialTheme.colorScheme
   val shape=RoundedCornerShape(20.dp)
   Column(Modifier.fillMaxWidth().clip(shape).background(c.surfaceContainerLow)
    .border(1.dp,if(selected)c.primary else c.outlineVariant,shape)
    .selectable(selected,role=Role.RadioButton,onClick={store.setNothingDock(style)})
    .padding(horizontal=12.dp,vertical=9.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
    Txt(style.title,size=14,bold=selected)
    Box(Modifier.clearAndSetSemantics{}){NothingDockContent(1,style,store.product=="SDP","disconnected",null,null)}
   }
  }
 }
}

internal enum class NothingDockStyle(val id:String,val title:String){
 Current("current","Текущий"),Drop("drop","Капля с подключением"),Expand("expand","Раскрывающаяся вкладка"),Dot("dot","Точечный индикатор")
}

@Composable internal fun NothingDock(tab:Int,onChoose:(Int)->Unit,style:NothingDockStyle=NothingDockStyle.Current,
 dpi:Boolean=LocalVpnRemote.current?.storeProduct()=="SDP",state:String="disconnected",onConnect:(()->Unit)?=null){
 val c=MaterialTheme.colorScheme
 Column(Modifier.fillMaxWidth().background(c.background).navigationBarsPadding().padding(horizontal=16.dp,vertical=8.dp)){
  NothingDockContent(tab,style,dpi,state,onChoose,onConnect)
 }
}

@Composable private fun NothingDockContent(tab:Int,style:NothingDockStyle,dpi:Boolean,state:String,
 onChoose:((Int)->Unit)?,onConnect:(()->Unit)?){
 val c=MaterialTheme.colorScheme
 val labels=listOf("Главная",if(dpi)"Стратегии"else"Серверы","Настройки")
 val icons=listOf(Icons.Outlined.Home,Icons.Outlined.Dns,Icons.Outlined.Settings)
 if(style==NothingDockStyle.Current){
  val originalLabels=listOf("Связь",labels[1],"Опции")
  NothingSlidingGroup(labels.size,tab,c.surfaceContainerHighest){
   originalLabels.forEachIndexed{i,label->
    val ink=if(i==tab)c.onSurface else c.onSurfaceVariant
    val select=if(onChoose!=null)Modifier.selectable(i==tab,role=Role.Tab,onClick={onChoose(i)})else Modifier
    Column(Modifier.weight(1f).height(54.dp).clip(CircleShape).then(select),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(3.dp,Alignment.CenterVertically)){
     NothingIcon(if(i==0)Icons.Outlined.PowerSettingsNew else icons[i],null,Modifier.size(21.dp),ink);NothingLabel(label,ink)
    }
   }
  }
  return
 }
 val shape=if(style==NothingDockStyle.Dot)RoundedCornerShape(20.dp)else CircleShape
 val reduced=LocalLook.current.reduced
 val selected=rememberUpdatedState(tab)
 val choose=rememberUpdatedState(onChoose)
 val swipe=if(onChoose!=null&&style!=NothingDockStyle.Dot)Modifier.pointerInput(style){
  var dx=0f
  detectHorizontalDragGestures(onDragStart={dx=0f},onDragEnd={
   if(kotlin.math.abs(dx)>=24.dp.toPx())choose.value?.invoke((selected.value+if(dx<0)1 else -1).coerceIn(0,2))
  }){change,delta->change.consume();dx+=delta}
 }else Modifier
 Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically){
  BoxWithConstraints(Modifier.weight(1f).height(56.dp).clip(shape).background(c.surfaceContainerHighest)
   .then(swipe).selectableGroup().padding(4.dp)){
   val weights=labels.indices.map{i->
    key(i){val weight by animateFloatAsState(if(style==NothingDockStyle.Expand&&tab==i)2.4f else 1f,if(reduced)snap()else tween(245),label="Dock width");weight}
   }
   val slot=(maxWidth-8.dp)/weights.sum()
   val x by animateDpAsState((maxWidth-8.dp)/(if(style==NothingDockStyle.Expand)4.4f else 3f)*tab+4.dp*tab,if(reduced)snap()else tween(245),label="Dock slide")
   val pillWidth=(maxWidth-8.dp)*if(style==NothingDockStyle.Expand)2.4f/4.4f else 1f/3f
   if(style!=NothingDockStyle.Dot)Box(Modifier.offset(x=x).width(pillWidth).fillMaxHeight().background(if(style==NothingDockStyle.Expand)Color(0xffbe1820)else c.inverseSurface,CircleShape))
   else Box(Modifier.offset(x=x).width(slot).fillMaxHeight().padding(bottom=4.dp),contentAlignment=Alignment.BottomCenter){Box(Modifier.size(8.dp,4.dp).background(NothingRed,CircleShape))}
   Row(Modifier.fillMaxSize(),horizontalArrangement=Arrangement.spacedBy(4.dp)){
    labels.forEachIndexed{i,label->
     val active=i==tab
     val expanded=style==NothingDockStyle.Expand&&active
     val ink by animateColorAsState(when{expanded->Color.White;active&&style==NothingDockStyle.Drop->c.inverseOnSurface;active->c.onSurface;else->c.onSurfaceVariant},if(reduced)snap()else tween(180),label="Dock ink")
     val select=if(onChoose!=null)Modifier.selectable(active,role=Role.Tab,onClick={onChoose(i)})else Modifier
     Row(Modifier.weight(weights[i]).fillMaxHeight().clip(CircleShape).then(select),
      horizontalArrangement=Arrangement.Center,verticalAlignment=Alignment.CenterVertically){
      Icon(icons[i],label,Modifier.size(21.dp),ink)
      AnimatedVisibility(expanded,enter=if(reduced)EnterTransition.None else fadeIn(tween(150,75))+expandHorizontally(tween(220)),exit=if(reduced)ExitTransition.None else fadeOut(tween(90))+shrinkHorizontally(tween(180))){
       Text(L10n.text(label),Modifier.padding(start=5.dp).clearAndSetSemantics{},color=ink,fontSize=12.sp,fontWeight=FontWeight.Bold,maxLines=1,overflow=androidx.compose.ui.text.style.TextOverflow.Ellipsis)
      }
     }
    }
   }
  }
  if(style==NothingDockStyle.Drop){
   val busy=state in listOf("connecting","stopping")
   val active=state=="connected"
   val action=if(onChoose!=null)Modifier.clickable(enabled=!busy&&onConnect!=null,role=Role.Button){onConnect?.invoke()}else Modifier
   Box(Modifier.size(56.dp).clip(CircleShape).background(c.inverseSurface).then(action),contentAlignment=Alignment.Center){
    if(busy)CircularProgressIndicator(Modifier.size(20.dp),color=NothingRed,strokeWidth=2.dp)
    else Icon(Icons.Outlined.PowerSettingsNew,if(active)"Отключиться"else"Подключиться",Modifier.size(23.dp),if(active)NothingRed else c.inverseOnSurface)
   }
  }
 }
}

@Composable internal fun NothingHome(store:UiStore,tunnel:()->Unit,connect:()->Unit,servers:()->Unit,add:(()->Unit)?=null){
 val runtime=LocalVpnRuntime.current
 val state=runtime.state;val active=state=="connected";val busy=state in listOf("connecting","stopping")
 val c=MaterialTheme.colorScheme;val red=NothingRed
 val dpi=store.product=="SDP";val server=if(dpi)null else demoServers.firstOrNull{it.id==store.selected}
 val strategy=if(dpi)DpiCatalog.selected(store)else null
 val ping=server?.let{runtime.pings[it.id]?:it.ping}?.takeIf{it>=0}
 val reduced=LocalLook.current.reduced
 val shape=RoundedCornerShape(28.dp)
 BoxWithConstraints(Modifier.fillMaxSize()){
 val globeSize=(maxHeight*.31f).coerceIn(144.dp,216.dp)
 Column(Modifier.fillMaxSize().padding(horizontal=16.dp).padding(top=10.dp,bottom=10.dp),verticalArrangement=Arrangement.spacedBy(9.dp)){
 Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)){
  Row(Modifier.fillMaxWidth().padding(horizontal=4.dp),verticalAlignment=Alignment.CenterVertically){
   Box(Modifier.weight(1f)){ProductSwitcher(store,size=32)}
   Box(Modifier.size(48.dp).clip(CircleShape).background(c.surfaceContainerLow).clickable(role=Role.Button,onClick=add?:tunnel),contentAlignment=Alignment.Center){NothingIcon(Icons.Outlined.Add,"Добавить")}
  }
  Spacer(Modifier.height(8.dp))
  NothingGlobe(server?.flag,busy,active,dpi,Modifier.align(Alignment.CenterHorizontally),globeSize)
  Column(Modifier.fillMaxWidth(),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(6.dp)){
   Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
    Box(Modifier.size(7.dp).background(if(active||busy)red else c.onSurfaceVariant,CircleShape))
    NothingLabel(when(state){"connecting"->"Подключение";"stopping"->"Отключение";"connected"->"Подключено";else->"Не подключено"})
   }
   if(active||busy||store.preference("nothing:timer","always")=="always")NothingNumber(if(active)runtime.elapsed.removePrefix("00:") else "00:00",49)
   if(busy&&runtime.stage.isNotBlank())Txt(runtime.stage,size=12,secondary=true,maxLines=2)
  }
  Spacer(Modifier.height(7.dp))
  Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)){
   Column(Modifier.weight(1f).height(108.dp).clip(shape).background(c.surfaceContainerLow).clickable(role=Role.Button,onClick=servers).padding(14.dp),verticalArrangement=Arrangement.SpaceBetween){
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){if(server!=null)NothingFlag(server.flag)else NothingIcon(Icons.Outlined.Dns,null);NothingIcon(Icons.Outlined.ArrowOutward,null,Modifier.size(19.dp))}
    Column{Txt(nothingDisplayName(server?.name?:strategy?.let{DpiCollections(store).name(it)}?:"Выбрать сервер"),size=14,bold=true,maxLines=2);NothingLabel(server?.protocol?:if(dpi)"Стратегия"else "Узел")}
   }
   Column(Modifier.weight(1f).height(108.dp).clip(CircleShape).background(c.surfaceContainerLow),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){
    NothingLabel(if(dpi)"Режим"else"Пинг")
    if(dpi)Txt(store.dpiBackend,size=17,bold=true,maxLines=1) else if(ping!=null)NothingNumber(ping.toString(),38) else Txt("—",size=30)
    if(!dpi)NothingLabel("мс")
   }
  }
  if(!dpi){NothingTraffic(active);HomeProxyConnections(store)}
  }
  NothingConnectSlider(state,connect)
 }
 }
}

private val NothingRed=Color(0xFFD71921)

@Composable private fun NothingGlobe(flag:String?,busy:Boolean,active:Boolean,dpi:Boolean,modifier:Modifier=Modifier,diameter:androidx.compose.ui.unit.Dp=190.dp){
 val c=MaterialTheme.colorScheme;val reduced=LocalLook.current.reduced
 val code=remember(flag){nothingFlagCode(flag.orEmpty())}
 val available by NetworkAccess.available.collectAsState()
 val blocked by NetworkAccess.blocked.collectAsState()
 val preview=LocalHomePreview.current
 var approximate by remember{mutableStateOf<Pair<Float,Float>?>(null)}
 LaunchedEffect(active,busy,dpi,available,blocked,preview){
  if(!active&&!busy&&!dpi&&available&&!blocked&&!preview){
   approximate=null
   approximate=nothingPublicLocation()
  }
 }
 val marker=if(active)code?.let{nothingCountryCentres[if(it=="uk")"gb"else it]}else approximate
 val heading=marker?.first?:12f
 val longitude=remember{Animatable(heading)}
 LaunchedEffect(heading,busy,reduced){
  if(busy&&!reduced){while(true){longitude.animateTo(longitude.value+360f,tween(2800,easing=CubicBezierEasing(.35f,.12f,.59f,.92f)));longitude.snapTo(longitude.value%360f)}}
  else{
   val current=longitude.value
   val distance=((heading-current+180f)%360f+360f)%360f-180f
   longitude.animateTo(current+distance,if(reduced)snap()else spring(dampingRatio=.76f,stiffness=95f))
   longitude.snapTo(heading)
  }
 }
 val lat by animateFloatAsState((marker?.second?:44f)-17f,if(reduced)snap()else spring(dampingRatio=.80f,stiffness=110f),label="Globe latitude")
 val ripple=if(marker!=null&&!busy&&!reduced){
  val transition=rememberInfiniteTransition(label="Globe marker")
  transition.animateFloat(0f,1f,infiniteRepeatable(tween(1800,easing=FastOutSlowInEasing)),label="Globe ripple").value
 }else 0f
 Canvas(modifier.size(diameter).semantics{contentDescription=L10n.text("Глобус")}){
  val r=size.minDimension*.485f;val rad=(Math.PI/180).toFloat();val phi=lat*rad;val ss=kotlin.math.sin(phi);val cc=kotlin.math.cos(phi)
  drawCircle(c.surfaceContainerLow,r*1.025f)
  fun project(lo:Float,la:Float):Pair<Offset,Float>{
   val a=(lo-longitude.value)*rad;val b=la*rad;val cb=kotlin.math.cos(b);val sb=kotlin.math.sin(b);val ca=kotlin.math.cos(a)
   return center+Offset(r*cb*kotlin.math.sin(a),-r*(cc*sb-ss*cb*ca)) to (ss*sb+cc*cb*ca)
  }
  for(i in nothingLand.indices step 2){val(p,z)=project(nothingLand[i].toFloat(),nothingLand[i+1].toFloat());if(z>0)drawCircle(c.onSurface.copy(alpha=.19f+z*.51f),r*(.008f+z*.007f),p)}
  if(marker!=null&&!busy){val(p,z)=project(marker.first,marker.second);if(z>0){drawCircle(NothingRed.copy(alpha=.50f*(1f-ripple)),r*(.063f+.13f*ripple),p,style=Stroke(1.dp.toPx()));drawCircle(NothingRed,r*(if(active).049f else .041f),p)}}
 }
}

@Composable internal fun NothingIcon(icon:ImageVector,label:String?,modifier:Modifier=Modifier,tint:Color=MaterialTheme.colorScheme.onSurface){
 val name=icon.name.substringAfterLast('.')
 val strokes=when(name){
  "PowerSettingsNew"->listOf("12,2 12,11","7,5 4,8 3,12 4,16 7,19 12,21 17,19 20,16 21,12 20,8 17,5")
  "Dns"->listOf("3,4 21,4 21,10 3,10 3,4","3,14 21,14 21,20 3,20 3,14","6,7 7,7","6,17 7,17")
  "Settings"->listOf("9,3 15,3 21,9 21,15 15,21 9,21 3,15 3,9 9,3","10,9 14,9 15,10 15,14 14,15 10,15 9,14 9,10 10,9")
  "ChevronRight"->listOf("9,6 15,12 9,18")
  "ExpandMore"->listOf("6,9 12,15 18,9")
  "ArrowBack"->listOf("11,5 4,12 11,19","4,12 20,12")
  "Add"->listOf("12,5 12,19","5,12 19,12")
  "Close"->listOf("6,6 18,18","18,6 6,18")
  "Search"->listOf("13,4 7,4 4,7 4,13 7,16 13,16 16,13 16,7 13,4","15,15 21,21")
  "Check","Done"->listOf("4,12 9,17 20,6")
  "MoreHoriz","MoreVert"->emptyList()
  "Palette"->listOf("12,3 6,4 3,8 3,14 6,19 10,21 13,19 13,16 16,15 20,15 21,11 19,6 15,3 12,3","7,10 7,10.2","11,7 11,7.2","16,8 16,8.2","7,15 7,15.2")
  "Tune"->listOf("4,6 20,6","4,12 20,12","4,18 20,18","9,4 9,8","15,10 15,14","8,16 8,20")
  "Language"->listOf("8,3 16,3 21,8 21,16 16,21 8,21 3,16 3,8 8,3","3,12 21,12","12,3 8,8 8,16 12,21 16,16 16,8 12,3")
  "NetworkCheck","WifiTethering"->listOf("3,9 7,6 12,5 17,6 21,9","6,13 9,11 12,10 15,11 18,13","9,17 12,15 15,17","12,20 12,20.2")
  "PhoneAndroid"->listOf("8,3 16,3 18,5 18,19 16,21 8,21 6,19 6,5 8,3","10,17 14,17")
  "Block"->listOf("8,3 16,3 21,8 21,16 16,21 8,21 3,16 3,8 8,3","6,18 18,6")
  "Sort"->listOf("4,6 20,6","4,12 15,12","4,18 10,18")
  else->null
 }
 if(strokes==null){Icon(icon,label?.let(L10n::text),modifier.size(20.dp),tint);return}
 val points=remember(strokes){strokes.map{line->line.split(' ').map{xy->xy.substringBefore(',').toFloat() to xy.substringAfter(',').toFloat()}}}
 Canvas(modifier.size(20.dp).then(if(label==null)Modifier else Modifier.semantics{contentDescription=L10n.text(label)})){
  val u=size.minDimension/24
  fun at(x:Float,y:Float)=Offset((size.width-24*u)/2+x*u,(size.height-24*u)/2+y*u)
  if(points.isEmpty())for(i in listOf(5f,12f,19f))drawCircle(tint,1.25f*u,if(name=="MoreVert")at(12f,i)else at(i,12f))
  points.forEach{line->val path=Path();line.forEachIndexed{i,(x,y)->val p=at(x,y);if(i==0)path.moveTo(p.x,p.y)else path.lineTo(p.x,p.y)};drawPath(path,tint,style=Stroke(1.65f*u,cap=StrokeCap.Round,join=StrokeJoin.Round))}
 }
}

@Composable internal fun NothingButton(icon:ImageVector,label:String,onClick:()->Unit){
 Box(Modifier.size(48.dp).clip(CircleShape).clickable(role=Role.Button,onClick=onClick),contentAlignment=Alignment.Center){NothingIcon(icon,label)}
}

@Composable internal fun NothingRow(title:String,subtitle:String?=null,icon:ImageVector?=null,value:String?=null,onClick:(()->Unit)?=null,trailing:(@Composable ()->Unit)?=null){
 val c=MaterialTheme.colorScheme
 Row(Modifier.fillMaxWidth().then(if(onClick!=null)Modifier.clickable(role=Role.Button,onClick=onClick)else Modifier).heightIn(min=56.dp).padding(horizontal=14.dp,vertical=10.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
  if(icon!=null)NothingIcon(icon,null)
  Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(2.dp)){Txt(title,size=16,maxLines=3);if(subtitle!=null)Txt(subtitle,size=12,secondary=true,maxLines=3)}
  if(trailing!=null)trailing()else{
   if(value!=null)Txt(value,Modifier.widthIn(max=112.dp),size=12,secondary=true,maxLines=2)
   if(onClick!=null)NothingIcon(Icons.Outlined.ChevronRight,null,Modifier.size(15.dp),c.onSurfaceVariant)
  }
 }
}

@Composable internal fun NothingField(value:String,onChange:(String)->Unit,label:String,placeholder:String,modifier:Modifier=Modifier,secret:Boolean=false,search:Boolean=false){
 val c=MaterialTheme.colorScheme
 Column(modifier,verticalArrangement=Arrangement.spacedBy(6.dp)){
  if(!search)Txt(label,size=12,secondary=true)
  Row(Modifier.fillMaxWidth().heightIn(min=48.dp).clip(RoundedCornerShape(24.dp)).background(c.surfaceContainerLow).padding(horizontal=14.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp)){
   if(search)NothingIcon(Icons.Outlined.Search,null,Modifier.size(17.dp),c.onSurfaceVariant)
   BasicTextField(value,onChange,Modifier.weight(1f).semantics{contentDescription=L10n.text(label)},singleLine=true,
    textStyle=TextStyle(color=c.onSurface,fontSize=15.sp,fontFamily=LocalAppFont.current),cursorBrush=SolidColor(c.primary),
    visualTransformation=if(secret)PasswordVisualTransformation()else VisualTransformation.None,
    decorationBox={field->Box{if(value.isEmpty())Txt(placeholder,size=14,secondary=true,maxLines=1);field()}})
   if(search&&value.isNotEmpty())NothingButton(Icons.Outlined.Close,"Очистить"){onChange("")}
  }
 }
}

@Composable internal fun NothingAction(label:String,modifier:Modifier=Modifier,enabled:Boolean=true,onClick:()->Unit){
 val c=MaterialTheme.colorScheme
 Box(modifier.heightIn(min=48.dp).clip(CircleShape).background(if(enabled)c.primary else c.surfaceContainerHigh).clickable(enabled=enabled,role=Role.Button,onClick=onClick).padding(horizontal=18.dp,vertical=9.dp),contentAlignment=Alignment.Center){Txt(label,bold=true,color=if(enabled)c.onPrimary else c.onSurfaceVariant)}
}

@Composable internal fun NothingToggle(checked:Boolean,onChange:(Boolean)->Unit,enabled:Boolean){
 val c=MaterialTheme.colorScheme;val reduced=LocalLook.current.reduced
 val position by animateFloatAsState(if(checked)1f else 0f,if(reduced)snap()else tween(180),label="Switch thumb")
 val track by animateColorAsState(if(checked)NothingRed else c.surfaceContainerHighest,if(reduced)snap()else tween(180),label="Switch track")
 val thumb by animateColorAsState(if(checked)Color.White else c.onSurfaceVariant,if(reduced)snap()else tween(180),label="Switch ink")
 Box(Modifier.size(52.dp,48.dp).toggleable(checked,enabled=enabled,role=Role.Switch,onValueChange=onChange),contentAlignment=Alignment.Center){
  Box(Modifier.size(52.dp,32.dp).background(track,CircleShape)){
   Box(Modifier.offset(x=4.dp+20.dp*position,y=4.dp).size(24.dp).background(thumb,CircleShape))
  }
 }
}

@Composable internal fun NothingServerHeader(store:UiStore,title:String,query:String,onQuery:(String)->Unit,count:Int,onSource:()->Unit,onSort:()->Unit,onFolder:()->Unit,onRefresh:()->Unit,onPing:()->Unit,content:ServerListContent?=null){
 val c=MaterialTheme.colorScheme
 Column(Modifier.fillMaxWidth().padding(horizontal=20.dp).padding(bottom=12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
  Row(verticalAlignment=Alignment.CenterVertically){
   Row(Modifier.weight(1f).heightIn(min=48.dp).clickable(role=Role.Button,onClick=onSource),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)){Txt(title,Modifier.weight(1f,fill=false),size=16,bold=true,maxLines=1);NothingIcon(Icons.Outlined.ExpandMore,null,Modifier.size(15.dp))}
   NothingNumber(count.toString(),25,color=c.onSurfaceVariant)
   NothingButton(Icons.Outlined.Sort,"Сортировка",onSort)
  }
  Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically){
   (content?.folders?: (listOf("all" to "Подписка","favorites" to "Избранное")+store.folders.map{it.id to it.name})).forEach{(id,name)->
    val active=(content?.collection?:store.collection)==id
    Box(Modifier.heightIn(min=44.dp).clip(CircleShape).background(if(active)c.primary else c.surfaceContainerLow).selectable(active,role=Role.Tab){if(content!=null)content.choose(id)else store.text("collection",id)}.padding(horizontal=14.dp),contentAlignment=Alignment.Center){Txt(name,size=13,color=if(active)c.onPrimary else c.onSurface)}
   }
   NothingButton(Icons.Outlined.Add,"Папки",onFolder)
  }
  Row(verticalAlignment=Alignment.CenterVertically){
   val hint=content?.searchHint?:"Найти сервер"
   NothingField(query,onQuery,hint,hint,Modifier.weight(1f),search=true)
   NothingButton(content?.actionIcon?:Icons.Outlined.Refresh,content?.actionLabel?:"Обновить подписку",onRefresh)
   NothingButton(if(content?.running==true)Icons.Outlined.Stop else Icons.Outlined.NetworkCheck,if(content?.running==true)"Остановить проверку" else content?.checkLabel?:"Проверить все серверы",onPing)
  }
 }
}

@Composable internal fun NothingServerRow(server:Server,selected:Boolean,modifier:Modifier=Modifier,onSelect:()->Unit,actions:@Composable RowScope.()->Unit){
 val c=MaterialTheme.colorScheme
 val fill by animateColorAsState(if(selected)c.surfaceContainerHighest else c.surfaceContainerLow,if(LocalLook.current.reduced)snap()else tween(180),label="Nothing server")
 Row(modifier.fillMaxWidth().padding(vertical=3.dp).clip(CircleShape).background(fill).selectable(selected,role=Role.RadioButton,onClick=onSelect).heightIn(min=70.dp).padding(start=12.dp,end=3.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
  NothingFlag(server.flag,backplate=false)
  Column(Modifier.weight(1f)){Txt(nothingDisplayName(server.name),size=15,bold=selected);Txt(server.protocol,size=11,secondary=true,maxLines=1)}
  Row(verticalAlignment=Alignment.CenterVertically,content=actions)
 }
}

@Composable internal fun NothingDialog(title:String,onDismiss:()->Unit,content:@Composable ColumnScope.()->Unit){
 val c=MaterialTheme.colorScheme
 androidx.compose.ui.window.Dialog(onDismiss){
  Column(Modifier.fillMaxWidth().heightIn(max=560.dp).clip(RoundedCornerShape(28.dp)).background(c.background).border(1.dp,c.outlineVariant,RoundedCornerShape(28.dp)).verticalScroll(rememberScrollState()).padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
   Row(verticalAlignment=Alignment.CenterVertically){Txt(title,Modifier.weight(1f).padding(start=8.dp),size=22,bold=true);NothingButton(Icons.Outlined.Close,"Закрыть",onDismiss)}
   content()
  }
 }
}

@Composable internal fun NothingHeader(title:String,subtitle:String?=null,back:(()->Unit)?=null,actions:@Composable RowScope.()->Unit={}){
 Column(Modifier.fillMaxWidth().padding(start=20.dp,end=16.dp,top=8.dp,bottom=12.dp)){
  if(back!=null)NothingButton(Icons.Outlined.ArrowBack,"Назад",back)
  Row(Modifier.fillMaxWidth().heightIn(min=50.dp),verticalAlignment=Alignment.CenterVertically){Txt(title,Modifier.weight(1f),size=32,bold=true,maxLines=2);actions()}
  if(subtitle!=null)Txt(subtitle,size=13,secondary=true,maxLines=3)
 }
}

@Composable internal fun NothingHomeServer(server:Server,onClick:()->Unit,label:String="Выбранный сервер"){
 val c=MaterialTheme.colorScheme
 Column(Modifier.fillMaxWidth().padding(horizontal=22.dp).clip(RoundedCornerShape(22.dp)).background(c.primary).clickable(role=Role.Button,onClick=onClick).padding(horizontal=17.dp,vertical=13.dp),verticalArrangement=Arrangement.spacedBy(5.dp)){
  NothingLabel(label,c.onPrimary.copy(alpha=.75f))
  Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
   NothingFlag(server.flag)
   Column(Modifier.weight(1f)){Txt(nothingDisplayName(server.name),size=17,bold=true,color=c.onPrimary);Txt(server.protocol,size=11,color=c.onPrimary.copy(alpha=.75f),maxLines=1)}
   NothingIcon(Icons.Outlined.ChevronRight,null,Modifier.size(22.dp),c.onPrimary)
  }
 }
}

@Composable internal fun NothingSettingsPage(content:@Composable ColumnScope.()->Unit){
 Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal=20.dp).padding(bottom=24.dp)){
  NothingTitle("setup",Modifier.padding(top=16.dp))
  content()
 }
}

@Composable internal fun NothingSettingsSection(number:String,title:String,content:@Composable ColumnScope.()->Unit){
 val c=MaterialTheme.colorScheme
 Spacer(Modifier.height(23.dp))
 Box(Modifier.padding(start=8.dp)){NothingLabel(title)}
 Column(Modifier.fillMaxWidth().padding(top=8.dp).clip(RoundedCornerShape(28.dp)).background(c.surfaceContainerLow),content=content)
}

@Composable internal fun NothingSettings(store:UiStore,open:(String)->Unit){
 NothingSettingsPage{
  @Composable fun link(title:String,page:String,value:String?=null,icon:ImageVector=Icons.Outlined.Settings){NothingSetupRow(title,value,icon,onClick={open(page)})}
  Row(Modifier.fillMaxWidth().padding(top=14.dp),horizontalArrangement=Arrangement.spacedBy(10.dp)){
   NothingSettingsTile("Kill Switch","Нет VPN — нет сети",Icons.Outlined.Block,Modifier.weight(1f),store.killSwitch){val enabled=!store.killSwitch;store.toggle("killSwitch",enabled);if(enabled){store.text("backend","Обычный");if(store.proxyOnly)store.text("connectionOutput","tun")}}
   NothingSettingsTile("Подключение",store.backend,Icons.Outlined.PowerSettingsNew,Modifier.weight(1f)){open("connection")}
  }
  NothingSegments("Режим",listOf("tun" to "TUN","both" to "TUN + SOCKS","proxy" to "SOCKS"),store.connectionOutput){if(it!="proxy"||!store.killSwitch)store.text("connectionOutput",it)else open("kill")}
  NothingSegments("Маршрутизация",listOf("Авто" to "Авто","Полный" to "Всё в VPN","Обход РФ" to "Обход РФ","Белый список" to "Свои"),store.mode){store.text("mode",it)}
  NothingSettingsSection("","Соединение"){
   link("Приложения","split","Какие идут мимо VPN",Icons.Outlined.AltRoute)
   link("DNS","dns",DnsProfiles.label(store),Icons.Outlined.Language)
   link("Раздача VPN","lan-sharing",icon=Icons.Outlined.WifiTethering)
   NothingSetupRow("Подробные настройки",null,Icons.Outlined.Tune,trailing={NothingToggle(store.expert,{store.toggle("expert",it)},true)});if(store.expert)link("Открыть подробные настройки","advanced",icon=Icons.Outlined.Tune)
  }
  NothingSettingsSection("","Подписки"){link("Проверка серверов","probe",icon=Icons.Outlined.NetworkCheck);link("Спуфер","spoofer");link("Исключения и блокировка","rules",icon=Icons.Outlined.Block)}
  NothingSettingsSection("","Приложение"){
   link("Оформление","appearance","Nothing",Icons.Outlined.Palette);NothingLanguageRow();link("Диагностика","diagnostics",icon=Icons.Outlined.Info);link("Обновления","updates",icon=Icons.Outlined.Refresh);link("Шторка и уведомления","controls",icon=Icons.Outlined.Notifications);link("О приложении","about",icon=Icons.Outlined.Info)
  }
 }
}

private val emojiInNothing=Regex("""(?:[#*0-9]\uFE0F?\u20E3|[\x{1F000}-\x{1FAFF}\x{2600}-\x{27BF}\u231A\u231B\u23E9-\u23F3\u23F8-\u23FA\u2B05-\u2B07\u2B1B\u2B1C\u2B50\u2B55\uFE0E\uFE0F\u200D\x{E0020}-\x{E007F}])+""")
internal fun nothingDisplayName(name:String):String=emojiInNothing.replace(name,"").replace(Regex("[ \t]{2,}")," ").trim().ifEmpty{"—"}

@Composable private fun NothingFlag(flag:String,backplate:Boolean=true){
 val code=remember(flag){nothingFlagCode(flag)}
 val context=androidx.compose.ui.platform.LocalContext.current
 val cells=remember(code,context){code?.let{NothingPixelFlags.get(context,it)}}
 if(cells==null){
  val ink=MaterialTheme.colorScheme.onSurface;val bg=MaterialTheme.colorScheme.surfaceContainerHighest
  Canvas(Modifier.size(38.dp)){
   if(backplate)drawCircle(bg);val u=size.width/10
   listOf("1111111","1010001","1111111","0000000","1111111","1010001","1111111").forEachIndexed{y,row->row.forEachIndexed{x,dot->if(dot=='1')drawCircle(ink,u*.36f,Offset(u*(x+2),u*(y+2)))}}
  };return
 }
 Canvas(Modifier.size(38.dp)){
  if(backplate)drawCircle(Color(0xFF141414))
  val u=size.width/8
  for(y in 0..6)for(x in 0..6)if((x-3)*(x-3)+(y-3)*(y-3)<=11){
   drawCircle(Color(cells[y*7+x]),u*.43f,Offset(u*(x+1),u*(y+1)))
  }
 }

}

@Composable private fun NothingLabel(label:String,color:Color=MaterialTheme.colorScheme.onSurfaceVariant){
 Text(L10n.text(label).uppercase(),color=color,fontFamily=NothingMono,fontSize=11.sp,letterSpacing=.88.sp,maxLines=1)
}

@Composable private fun NothingSignal(active:Boolean,busy:Boolean){
 val muted=MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha=.30f)
 val red=Color(0xFFD71921)
 val reduced=LocalLook.current.reduced
 val pulse=if(busy&&!reduced){
  val transition=rememberInfiniteTransition(label="Nothing signal")
  transition.animateFloat(.32f,1f,infiniteRepeatable(tween(440),RepeatMode.Reverse),label="signal intensity").value
 }else 1f
 Canvas(Modifier.size(23.dp,12.dp)){
  val step=size.width/5
  for(i in 0..4){
   val lit=when{busy->i==2;active->i>=2;else->i==0}
   drawCircle(if(lit)red.copy(alpha=pulse)else muted,radius=step*.34f,center=Offset(step*(i+.5f),center.y))
  }
 }
}

private fun nothingFlagCode(flag:String):String?=if(flag.length==2&&flag.all{it.isLetter()})flag.lowercase()else flag.codePoints().toArray().takeIf{it.size==2&&it.all{cp->cp in 0x1F1E6..0x1F1FF}}?.map{('a'.code+it-0x1F1E6).toChar()}?.joinToString("")

@Composable internal fun NothingFastest(server:Server?,ping:Int?,running:Boolean,onClick:()->Unit){
 Column(Modifier.fillMaxWidth().padding(vertical=8.dp).clip(RoundedCornerShape(28.dp)).background(NothingRed).clickable(role=Role.Button,onClick=onClick).padding(18.dp),verticalArrangement=Arrangement.spacedBy(15.dp)){
  Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){NothingLabel("Авто",Color.White.copy(alpha=.83f));NothingIcon(Icons.Outlined.FlashOn,null,Modifier.size(22.dp),Color.White)}
  Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.Bottom,horizontalArrangement=Arrangement.spacedBy(10.dp)){
   Column(Modifier.weight(1f)){Txt("Самый быстрый",size=17,bold=true,color=Color.White);Txt(if(running)"Идёт замер · нажмите для отмены" else server?.name?.let(::nothingDisplayName)?:"Найти и подключить",size=12,color=Color.White.copy(alpha=.86f))}
   if(ping!=null){NothingFastestPing(ping);NothingLabel("мс",Color.White)}
  }
 }
}

@Composable private fun NothingFastestPing(ping:Int){
 val reduced=LocalLook.current.reduced
 val digits=ping.coerceAtLeast(0).toString()
 Row(Modifier.clearAndSetSemantics{contentDescription="$ping мс"},horizontalArrangement=Arrangement.spacedBy(4.dp)){
  digits.forEachIndexed{i,digit->key(digits.length-i){
   val transition=updateTransition(digit,label="Ping digit")
   val alpha=List(54){index->
    transition.animateFloat(transitionSpec={if(reduced)snap()else tween(165,delayMillis=(index%6)*12)},label="Ping dot"){
     if(numerals[it-'0'][index/6][index%6]=='1')1f else 0f
    }
   }
   Canvas(Modifier.size(25.dp,40.dp)){
    val u=minOf(size.width/6,size.height/9)
    alpha.forEachIndexed{j,a->if(a.value>0f)drawCircle(Color.White.copy(alpha=a.value),u*.45f,Offset((j%6+.5f)*u,(j/6+.5f)*u))}
   }
  }}
 }
}

@Composable internal fun NothingSettingsTile(title:String,subtitle:String,icon:ImageVector,modifier:Modifier=Modifier,active:Boolean=false,onClick:()->Unit){
 val c=MaterialTheme.colorScheme;val ink=if(active)Color.White else c.onSurface
 Column(modifier.height(110.dp).clip(RoundedCornerShape(28.dp)).background(if(active)NothingRed else c.surfaceContainerLow).clickable(role=Role.Button,onClick=onClick).padding(15.dp),verticalArrangement=Arrangement.SpaceBetween){
  NothingIcon(icon,null,Modifier.size(24.dp),ink)
  Column{Txt(title,size=15,bold=true,color=ink);Txt(subtitle,size=12,color=if(active)Color.White.copy(alpha=.86f)else c.onSurfaceVariant,maxLines=2)}
 }
}

@Composable private fun NothingTraffic(active:Boolean){
 val rates by VpnStatus.rates.collectAsState()
 val c=MaterialTheme.colorScheme
 Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(c.surfaceContainerLow).padding(horizontal=14.dp,vertical=11.dp),horizontalArrangement=Arrangement.spacedBy(15.dp)){
  listOf("↓ Загрузка" to rates?.first,"↑ Отдача" to rates?.second).forEach{(label,rate)->
   val speed=if(active)rate else 0L
   Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(5.dp)){
    NothingLabel(label)
    Row(verticalAlignment=Alignment.Bottom,horizontalArrangement=Arrangement.spacedBy(4.dp)){
     if(speed==null)Txt("—",size=22)else{NothingNumber((speed/1024).toString(),23);NothingLabel("КБ/с")}
    }
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(2.dp)){
     val kb=(speed?:0L)/1024.0;val lit=if(kb<=0)0 else (1+kotlin.math.log2(1+kb).toInt()).coerceAtMost(14)
     repeat(14){Box(Modifier.weight(1f).height(5.dp).background(if(it<lit)c.onSurface else c.surfaceContainerHighest))}
    }
   }
  }
 }
}

internal fun nothingRegion(flag:String):String?{
 val code=nothingFlagCode(flag)?:return null
 return when(code){
  in nothingEurope->"eu";in nothingAsia->"asia";in nothingAmerica->"us";in nothingOther->"other";else->null
 }
}
private val nothingEurope="ad al at ax ba be bg by ch cy cz de dk ee es fi fo fr gb gg gi gr hr hu ie im is it je li lt lu lv mc md me mk mt nl no pl pt ro rs ru se si sj sk sm tr ua va xk".split(' ').toSet()
private val nothingAsia="ae af am az bd bh bn bt cn ge hk id il in io iq ir jo jp kg kh kp kr kw kz la lb lk mm mn mo mv my np om ph pk ps qa sa sg sy th tj tl tm tw uz vn ye".split(' ').toSet()
private val nothingAmerica="ag ai ar aw bb bl bm bo bq br bs bz ca cl co cr cu cw dm do ec fk gd gf gl gp gt gy hn ht jm kn ky lc mf mq ms mx ni pa pe pm pr py sr sv sx tc tt um us uy vc ve vg vi".split(' ').toSet()
private val nothingOther=java.util.Locale.getISOCountries().map{it.lowercase(java.util.Locale.ROOT)}.toSet()-nothingEurope-nothingAsia-nothingAmerica

@Composable internal fun NothingRegions(selected:String,onSelect:(String)->Unit){
 val c=MaterialTheme.colorScheme
 Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal=16.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)){
  listOf("all" to "Все","eu" to "Европа","asia" to "Азия","us" to "Америка","other" to "Другие").forEach{(id,title)->
   val active=id==selected
   Box(Modifier.heightIn(min=42.dp).clip(CircleShape).background(if(active)c.onSurface else c.surfaceContainerLow).selectable(active,role=Role.Tab){onSelect(id)}.padding(horizontal=13.dp),contentAlignment=Alignment.Center){NothingLabel(title,if(active)c.background else c.onSurfaceVariant)}
  }
 }
}

internal val NothingGeist=FontFamily(Font(R.font.nothing_geist))
private val NothingMono=FontFamily(Font(R.font.nothing_geistmono))
private val NothingDoto=FontFamily(Font(R.font.nothing_doto,FontWeight.ExtraBold))
@Composable internal fun NothingTitle(text:String,modifier:Modifier=Modifier,onClick:(()->Unit)?=null){
 Text(text,modifier.then(if(onClick!=null)Modifier.clickable(onClick=onClick)else Modifier),fontFamily=NothingDoto,fontWeight=FontWeight.ExtraBold,fontSize=32.sp,lineHeight=38.sp,color=MaterialTheme.colorScheme.onSurface,maxLines=1)
}

@Composable private fun NothingConnectSlider(state:String,onToggle:()->Unit){
 val c=MaterialTheme.colorScheme;val reduced=LocalLook.current.reduced
 val right=state=="connected"||state=="connecting";val enabled=state!="stopping"
 var dragged by remember(state){mutableStateOf<Float?>(null)}
 val animation=remember(state){Animatable(if(right)1f else 0f)}
 var target by remember(state){mutableStateOf<Boolean?>(null)}
 val onToggleUpdated by rememberUpdatedState(onToggle)
 LaunchedEffect(target,dragged){
  val d=dragged
  if(d!=null)animation.snapTo(d)else{
   animation.animateTo(if(target?:right)1f else 0f,if(reduced)snap()else tween(180))
   if(target!=null){onToggleUpdated();kotlinx.coroutines.delay(550);target=null}
  }
 }
 BoxWithConstraints(Modifier.fillMaxWidth().height(68.dp).clip(CircleShape).background(c.onSurface)){
  val travel=(maxWidth-68.dp).coerceAtLeast(1.dp);val px=with(LocalDensity.current){travel.toPx()}
  val position=dragged?:animation.value
  val sweep=if(position>=.999f)maxWidth else (maxWidth*position)
  Box(Modifier.width(sweep).fillMaxHeight().background(NothingRed))
  Box(Modifier.matchParentSize().clickable(enabled=enabled&&target==null,role=Role.Button){target=!right}.pointerInput(px,state,enabled){
   var value=0f
   detectHorizontalDragGestures(onDragStart={value=if(right)1f else 0f;if(enabled&&target==null)dragged=value},onDragCancel={dragged=null},onDragEnd={if(dragged!=null){if((!right&&value>=.55f)||(right&&value<=.45f))target=!right;dragged=null}}){change,delta->
    if(dragged!=null){change.consume();value=(value+delta/px).coerceIn(0f,1f);dragged=value}
   }
  })
  val label=when{state=="stopping"->"Отключение";state=="connecting"&&position>.5f&&target!=false->"Отмена";position>=.5f->"Отключить";else->"Подключить"}
  BoxWithConstraints(Modifier.matchParentSize(),contentAlignment=Alignment.Center){
   val edge=with(LocalDensity.current){sweep.toPx()}
   for(red in listOf(false,true)) Box(Modifier.matchParentSize().drawWithContent{if(red)clipRect(right=edge){this@drawWithContent.drawContent()}else clipRect(left=edge){this@drawWithContent.drawContent()} }.then(if(red)Modifier.clearAndSetSemantics{}else Modifier),contentAlignment=Alignment.Center){
    Text(L10n.text(label).uppercase(),color=if(red)Color.White else c.background,fontFamily=NothingMono,fontSize=13.sp,letterSpacing=1.sp,maxLines=1)
   }
  }
  Box(Modifier.align(Alignment.CenterStart).offset(x=7.dp+travel*position).size(54.dp).background(if(position>=.5f)Color.White else NothingRed,CircleShape),contentAlignment=Alignment.Center){NothingIcon(Icons.Outlined.PowerSettingsNew,null,Modifier.size(26.dp),if(position>=.5f)NothingRed else Color.White)}
 }
}

@Composable internal fun NothingRoundButton(icon:ImageVector,label:String,modifier:Modifier=Modifier,small:Boolean=false,onClick:()->Unit){
 val c=MaterialTheme.colorScheme
 Box(modifier.size(if(small)40.dp else 48.dp).clip(CircleShape).background(if(small)c.surfaceContainerHighest else c.surfaceContainerLow).clickable(role=Role.Button,onClick=onClick),contentAlignment=Alignment.Center){NothingIcon(icon,label,Modifier.size(if(small)18.dp else 22.dp))}
}

@Composable internal fun NothingNodesHeader(count:Int,query:String,onQuery:(String)->Unit,running:Boolean,onPing:()->Unit,add:@Composable ()->Unit){
 Column(Modifier.fillMaxWidth().padding(horizontal=16.dp,vertical=10.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
  Row(Modifier.fillMaxWidth().padding(horizontal=4.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
   NothingTitle("nodes($count)",Modifier.weight(1f));NothingRoundButton(if(running)Icons.Outlined.Stop else Icons.Outlined.NetworkCheck,if(running)"Остановить проверку"else"Проверить все серверы",onClick=onPing);add()
  }
  NothingField(query,onQuery,"Сервер или протокол","Сервер или протокол",Modifier.fillMaxWidth(),search=true)
 }
}

@Composable internal fun NothingCollections(store:UiStore,onSort:()->Unit){
 val c=MaterialTheme.colorScheme
 Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal=16.dp),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically){
  (listOf("all" to "Подписки","favorites" to "Избранное")+store.folders.map{it.id to it.name}).forEach{(id,name)->
   val selected=store.collection==id
   Box(Modifier.heightIn(min=42.dp).clip(CircleShape).background(if(selected)c.onSurface else c.surfaceContainerLow).selectable(selected,role=Role.Tab){store.text("collection",id)}.padding(horizontal=14.dp),contentAlignment=Alignment.Center){NothingLabel(name,if(selected)c.background else c.onSurfaceVariant)}
  }
  NothingRoundButton(Icons.Outlined.Sort,"Сортировка",small=true,onClick=onSort)
 }
}

@Composable internal fun NothingSubscriptionCard(name:String,subscription:Subscription?,count:Int,open:Boolean,refreshing:Boolean,refresh:(()->Unit)?,toggle:()->Unit,manage:(()->Unit)?=null){
 val c=MaterialTheme.colorScheme
 val usage=subscription?.usedBytes;val limit=subscription?.limitBytes?.takeIf{it>0}
 val info=buildList{if(usage!=null&&limit!=null)add("${formatTraffic(usage)} / ${formatTraffic(limit)}")else add("$count шт.");subscription?.expiresAt?.let{add(java.text.DateFormat.getDateInstance().format(java.util.Date(it)))}}.joinToString(" · ")
 Column(Modifier.fillMaxWidth().padding(vertical=5.dp).clip(RoundedCornerShape(28.dp)).background(c.surfaceContainerLow).padding(15.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
  Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
   Column(Modifier.weight(1f).clickable(role=Role.Button,onClick=toggle).padding(vertical=4.dp)){Txt(name,size=16,bold=true);NothingLabel(info)}
   if(refresh!=null)if(refreshing)Box(Modifier.size(40.dp),contentAlignment=Alignment.Center){AppActivityIndicator(Modifier.size(20.dp))}else NothingRoundButton(Icons.Outlined.Refresh,"Обновить $name",small=true,onClick=refresh)
   if(manage!=null)NothingRoundButton(Icons.Outlined.MoreHoriz,"Управление подпиской",small=true,onClick=manage)
   NothingRoundButton(if(open)Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,if(open)"Свернуть $name"else"Раскрыть $name",small=true,onClick=toggle)
  }
  if(usage!=null&&limit!=null)Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(2.dp)){
   val lit=(30*(usage.toDouble()/limit).coerceIn(0.0,1.0)).toInt()
   repeat(30){Box(Modifier.weight(1f).height(5.dp).background(if(it<lit)c.onSurface else c.surfaceContainerHighest))}
  }
 }
}

@Composable private fun NothingSetupRow(title:String,subtitle:String?,icon:ImageVector,onClick:(()->Unit)?=null,trailing:(@Composable ()->Unit)?=null){
 val c=MaterialTheme.colorScheme
 Row(Modifier.fillMaxWidth().background(c.surfaceContainerLow).then(if(onClick!=null)Modifier.clickable(role=Role.Button,onClick=onClick)else Modifier).padding(horizontal=14.dp,vertical=11.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
  Box(Modifier.size(40.dp).background(c.surfaceContainerHighest,CircleShape),contentAlignment=Alignment.Center){NothingIcon(icon,null)}
  Column(Modifier.weight(1f)){Txt(title,size=16);if(subtitle!=null)Txt(subtitle,size=12,secondary=true)}
  if(trailing!=null)trailing()else if(onClick!=null)NothingIcon(Icons.Outlined.ChevronRight,null,Modifier.size(16.dp),c.onSurfaceVariant)
 }
}

@Composable private fun NothingSegments(title:String,items:List<Pair<String,String>>,selected:String,onSelect:(String)->Unit){
 val c=MaterialTheme.colorScheme
 Spacer(Modifier.height(16.dp));Box(Modifier.padding(start=8.dp,bottom=7.dp)){NothingLabel(title)}
 NothingSlidingGroup(items.size,items.indexOfFirst{it.first==selected},c.onSurface){
  items.forEach{(id,label)->val active=id==selected
   Box(Modifier.weight(1f).heightIn(min=44.dp).clip(CircleShape).selectable(active,role=Role.Tab){onSelect(id)},contentAlignment=Alignment.Center){NothingLabel(label,if(active)c.background else c.onSurfaceVariant)}
  }
 }
}

@Composable internal fun NothingImportSheet(onDismiss:()->Unit,body:@Composable ColumnScope.()->Unit){
 val c=MaterialTheme.colorScheme
 androidx.compose.ui.window.Dialog(onDismiss,properties=androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth=false)){
  Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha=.50f)).clickable(onClick=onDismiss),contentAlignment=Alignment.BottomCenter){
   val shape=RoundedCornerShape(topStart=32.dp,topEnd=32.dp)
   Column(Modifier.fillMaxWidth().widthIn(max=560.dp).clip(shape).background(c.surfaceContainerLow).clickable(remember{MutableInteractionSource()},null){}.imePadding().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal=16.dp,vertical=20.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
    NothingLabel("Добавить подписку или ключ");body()
   }
  }
 }
}

@Composable internal fun NothingImportInput(value:String,onChange:(String)->Unit){
 val c=MaterialTheme.colorScheme
 BasicTextField(value,onChange,Modifier.fillMaxWidth().heightIn(min=110.dp,max=170.dp).clip(RoundedCornerShape(20.dp)).background(c.background).padding(16.dp).semantics{contentDescription=L10n.text("Ссылка или ключ")},textStyle=TextStyle(color=c.onSurface,fontFamily=NothingMono,fontSize=13.sp),cursorBrush=SolidColor(c.onSurface),decorationBox={field->Box{if(value.isEmpty())Text("https://…  vless://  vmess://  trojan://  ss://  hysteria2://",fontFamily=NothingMono,fontSize=13.sp,color=c.onSurfaceVariant);field()}})
}

@Composable internal fun NothingImportButton(label:String,modifier:Modifier=Modifier,primary:Boolean=false,onClick:()->Unit){
 val c=MaterialTheme.colorScheme
 Box(modifier.heightIn(min=49.dp).clip(CircleShape).background(if(primary)NothingRed else c.surfaceContainerHighest).clickable(role=Role.Button,onClick=onClick).padding(horizontal=12.dp),contentAlignment=Alignment.Center){NothingLabel(label,if(primary)Color.White else c.onSurface)}
}

@Composable private fun NothingSlidingGroup(count:Int,selected:Int,fill:Color,content:@Composable RowScope.()->Unit){
 val c=MaterialTheme.colorScheme
 val at by animateFloatAsState(selected.coerceAtLeast(0).toFloat(),if(LocalLook.current.reduced)snap()else tween(235,easing=FastOutSlowInEasing),label="Selection slide")
 BoxWithConstraints(Modifier.fillMaxWidth().clip(CircleShape).background(c.surfaceContainerLow).padding(5.dp)){
  val slot=maxWidth/count
  Box(Modifier.matchParentSize()){
   if(selected>=0)Box(Modifier.offset(x=slot*at).width(slot).fillMaxHeight().background(fill,CircleShape))
  }
  Row(Modifier.fillMaxWidth().selectableGroup(),content=content)
 }
}

@Composable private fun NothingLanguageRow(){
 val context=androidx.compose.ui.platform.LocalContext.current
 val manager=context.getSystemService(android.app.LocaleManager::class.java)
 val options=listOf("system" to "Как в системе","ru" to "Русский","en" to "English")
 val current=manager.applicationLocales.let{if(it.isEmpty)"system"else it[0].language}
 var open by remember{mutableStateOf(false)}
 NothingSetupRow("Язык",options.firstOrNull{it.first==current}?.second,Icons.Outlined.Language,onClick={open=true})
 if(open)NothingDialog("Язык",{open=false}){options.forEach{(id,label)->ChoiceRow(label,id==current,{
  open=false;manager.applicationLocales=if(id=="system")android.os.LocaleList.getEmptyLocaleList()else android.os.LocaleList.forLanguageTags(id);L10n.refresh(context)
 })}}
}

@Composable internal fun NothingServerPing(value:Int){
 Text(value.toString(),fontFamily=NothingGeist,fontWeight=FontWeight.Medium,fontSize=16.sp,style=TextStyle(fontFeatureSettings="tnum"),color=MaterialTheme.colorScheme.onSurface,maxLines=1)
}
