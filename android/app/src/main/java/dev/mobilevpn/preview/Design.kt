package dev.mobilevpn.preview

import android.graphics.BitmapFactory
import android.os.Build
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import com.kyant.backdrop.backdrops.*
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.*
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow
import com.kyant.backdrop.shadow.InnerShadow
import kotlin.math.*

data class Look(val glass:Boolean=false,val dark:Boolean=false,val blur:Float=20f,val refraction:Float=16f,val material:String="Blur",val reduced:Boolean=false)
val LocalLook=staticCompositionLocalOf{Look()}
val LocalSource=staticCompositionLocalOf<LayerBackdrop?>{null}
val Inter=GlassFont

@Composable fun AppDesign(store:UiStore,content:@Composable ()->Unit){
 val context=LocalContext.current;val dark=when(store.theme){"light"->false;"dark"->true;else->isSystemInDarkTheme()}
 val base=if(dark)dynamicDarkColorScheme(context)else dynamicLightColorScheme(context)
 val colors=if(store.accent=="system")base else runCatching{val roles=com.google.android.material.color.MaterialColors.getColorRoles(android.graphics.Color.parseColor(store.accent),!dark);base.copy(primary=Color(roles.accent),onPrimary=Color(roles.onAccent),primaryContainer=Color(roles.accentContainer),onPrimaryContainer=Color(roles.onAccentContainer))}.getOrDefault(base)
 val glass=store.design=="glassy";val scheme=if(glass)colors.copy(background=if(dark)Color(0xFF000000)else Color(0xFFF2F2F7),surface=if(dark)Color(0xFF111114)else Color.White,surfaceContainer=if(dark)Color(0xFF1C1C1E)else Color.White,surfaceContainerLow=if(dark)Color(0xFF1C1C1E)else Color.White,surfaceContainerHigh=if(dark)Color(0xFF242426)else Color(0xFFF8F8FC),surfaceContainerHighest=if(dark)Color(0xFF303033)else Color(0xFFE6E6EB),onSurface=if(dark)Color(0xFFF5F5F7)else Color(0xFF151518),onSurfaceVariant=if(dark)Color(0xFFA6A6AE)else Color(0xFF66666F),outline=if(dark)Color(0xFF64646B)else Color(0xFF9A9AA2))else colors
 val source=rememberLayerBackdrop();val look=Look(glass,dark,store.blur,store.refraction,store.liquid,store.reduceMotion)
 MaterialTheme(colorScheme=scheme,typography=if(glass)Typography(bodyLarge=Typography().bodyLarge.copy(fontFamily=Inter),titleLarge=Typography().titleLarge.copy(fontFamily=Inter),titleMedium=Typography().titleMedium.copy(fontFamily=Inter))else Typography()){
  CompositionLocalProvider(LocalLook provides look,LocalSource provides source,LocalContentColor provides scheme.onSurface){
   RpcNativeScope(store){Box(Modifier.fillMaxSize().background(scheme.background)){
    Box(Modifier.matchParentSize().rpcBackdropSource()){
     if(glass)GlassWallpaper(LocalVpnRemote.current!!)
    }
    content()
   }}
  }
 }
}

@Composable fun Modifier.chrome(shape:Shape=RoundedCornerShape(24.dp),strong:Boolean=false):Modifier{
 val outline=glassShape(shape)

 val look=LocalLook.current;val c=MaterialTheme.colorScheme;val source=LocalSource.current
 if(!look.glass||source==null||LocalRpcLook.current.reduceTransparency)return background(if(strong)c.primaryContainer else c.surfaceContainerLow,outline)
 val edgeRefraction=LocalRpcLook.current.edgeRefraction
 val blur=if(look.material=="Clear")3f else if(look.material=="Frosted")look.blur+12f else look.blur
 val cache=LocalGlassRenderCache.current?.takeIf{it.original===source}
 val tint=(if(look.dark)Color(0xFF1E2436)else Color.White).copy(alpha=if(look.material=="Frosted").54f else if(look.dark).25f else .30f)
 return this.drawBackdrop(cache?.filtered?:source,{outline},effects={if(cache==null){vibrancy();blur(blur.dp.toPx())};if(edgeRefraction)lens((6f+look.refraction*.5f).coerceIn(6f,20f).dp.toPx(),look.refraction.dp.toPx(),depthEffect=true,chromaticAberration=false)},highlight={Highlight.Default.copy(width=.8.dp,blurRadius=1.dp,alpha=if(look.dark).45f else .8f)},shadow={Shadow(radius=12.dp,alpha=if(look.dark).15f else .07f)},onDrawSurface={drawRect(tint)})
}

@Composable fun VIcon(icon:androidx.compose.ui.graphics.vector.ImageVector,label:String?,modifier:Modifier=Modifier,tint:Color=LocalContentColor.current){
 if(!LocalLook.current.glass){Icon(icon,label?.let(L10n::text),modifier.size(24.dp),tint);return}
 val glyph=when(icon.name.substringAfterLast('.')){"PowerSettingsNew"->0xf785;"Settings"->0xf43c;"Dns","Storage"->0xf625;"ChevronRight"->0xf3d3;"ChevronLeft","ArrowBack"->0xf3d2;"ExpandMore"->0xf5d5;"Check","Done"->0xf3fd;"Close"->0xf404;"Search"->0xf4a5;"Add"->0xf489;"Folder","FolderOpen"->0xf434;"CreateNewFolder"->0xf678;"Favorite","FavoriteBorder"->0xf3e9;"MoreHoriz","MoreVert"->0xf46a;"Palette"->0xf8c8;"Language","Public","Route","AltRoute"->0xf6e5;"Tune","Sort"->0xf906;"Refresh"->0xf49a;"Delete","DeleteOutline"->0xf4c4;"ArrowUpward"->0xf5e5;"ArrowDownward"->0xf5d5;"DarkMode","Bedtime"->0xf71c;else->0xf804}
 val context=LocalContext.current;val face=remember{androidx.core.content.res.ResourcesCompat.getFont(context,R.font.cupertino)}
 Canvas(modifier.size(24.dp).semantics{if(label!=null)contentDescription=L10n.text(label)}.drawWithCache{val paint=android.graphics.Paint(3).apply{typeface=face;textSize=minOf(size.width,size.height);color=tint.toArgb()};val path=android.graphics.Path();val text=String(Character.toChars(glyph));paint.getTextPath(text,0,text.length,0f,0f,path);val b=android.graphics.RectF();path.computeBounds(b,true);onDrawBehind{drawIntoCanvas{it.nativeCanvas.save();it.nativeCanvas.translate((size.width-b.width())/2-b.left,(size.height-b.height())/2-b.top);it.nativeCanvas.drawPath(path,paint);it.nativeCanvas.restore()}}}){}
}

@Composable fun Txt(text:String,modifier:Modifier=Modifier,size:Int=16,bold:Boolean=false,secondary:Boolean=false,maxLines:Int=2,color:Color=Color.Unspecified){
 if(LocalLook.current.glass){GText(text,modifier,size,if(bold)FontWeight.SemiBold else FontWeight.Normal,secondary,color,maxLines);return}
 LocalizedText(text,modifier,fontSize=size.sp,lineHeight=(size+5).sp,fontWeight=if(bold)FontWeight.SemiBold else FontWeight.Normal,fontFamily=if(LocalLook.current.glass)Inter else FontFamily.Default,color=if(color!=Color.Unspecified)color else if(secondary)MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,maxLines=maxLines,overflow=TextOverflow.Ellipsis,letterSpacing=if(LocalLook.current.glass)(-.3).sp else 0.sp)
}

@Composable fun SmallButton(icon:androidx.compose.ui.graphics.vector.ImageVector,label:String,onClick:()->Unit){
 IconButton(onClick,Modifier.size(48.dp)){VIcon(icon,label)}
}

@Composable fun Panel(modifier:Modifier=Modifier,content:@Composable ColumnScope.()->Unit){
 if(LocalLook.current.glass){Box(modifier){GGroup(content=content)};return}
 Column(modifier.fillMaxWidth().chrome(RoundedCornerShape(if(LocalLook.current.glass)24.dp else 28.dp)).clip(RoundedCornerShape(24.dp)),content=content)
}

@Composable fun SettingRow(title:String,subtitle:String?=null,icon:androidx.compose.ui.graphics.vector.ImageVector?=null,value:String?=null,onClick:(()->Unit)?=null,trailing:(@Composable ()->Unit)?=null){
 if(LocalLook.current.glass){GRow(title,subtitle,icon,value,onClick,trailing);return}
 Row(Modifier.fillMaxWidth().then(if(onClick!=null)Modifier.clickable(onClick=onClick)else Modifier).heightIn(min=64.dp).padding(horizontal=16.dp,vertical=12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)){
  if(icon!=null){if(LocalLook.current.glass)VIcon(icon,null,Modifier.size(22.dp),MaterialTheme.colorScheme.primary)else Box(Modifier.size(34.dp).background(MaterialTheme.colorScheme.primary.copy(alpha=.10f),RoundedCornerShape(10.dp)),contentAlignment=Alignment.Center){VIcon(icon,null,Modifier.size(20.dp),MaterialTheme.colorScheme.primary)}}
  Column(Modifier.weight(1f)){Txt(title,bold=false);if(subtitle!=null)Txt(subtitle,size=12,secondary=true,maxLines=2)}
  if(trailing!=null)trailing()else{if(value!=null)SettingValueBadge(value);if(onClick!=null)VIcon(Icons.Outlined.ChevronRight,null,Modifier.size(16.dp),MaterialTheme.colorScheme.onSurfaceVariant)}
 }
}

@Composable fun Sep(){HorizontalDivider(Modifier.padding(start=16.dp),thickness=.5.dp,color=MaterialTheme.colorScheme.onSurface.copy(alpha=.09f))}

@Composable fun AppSwitch(checked:Boolean,onChange:(Boolean)->Unit){
 if(!LocalLook.current.glass){Switch(checked,onChange);return}
 val source=LocalSource.current;val look=LocalLook.current;val latest by rememberUpdatedState(checked);val callback by rememberUpdatedState(onChange)
 var raw by remember{mutableStateOf<Float?>(null)};val position by animateFloatAsState(if(checked)1f else 0f,if(look.reduced)snap()else spring(.85f,550f),label="toggle")
 val expanded by animateFloatAsState(if(raw!=null)1f else 0f,spring(.9f,500f),label="toggle grip")
 val travel=with(LocalDensity.current){27.dp.toPx()}
 Box(Modifier.size(72.dp,48.dp).semantics{role=Role.Switch;stateDescription=if(checked)"Включено" else "Выключено";onClick{callback(!latest);true}}.pointerInput(travel){awaitEachGesture{val down=awaitFirstDown();var dragging=false;val initial=if(latest)1f else 0f;while(true){val p=awaitPointerEvent().changes.firstOrNull{it.id==down.id}?:break;val dx=p.position.x-down.position.x;if(abs(dx)>viewConfiguration.touchSlop){dragging=true;raw=(initial+dx/travel).coerceIn(0f,1f);p.consume()};if(!p.pressed){if(dragging){callback((raw?:initial)>.5f)}else callback(!latest);raw=null;break}}}},contentAlignment=Alignment.Center){
  Box(Modifier.size(62.dp,31.dp).background(lerp(MaterialTheme.colorScheme.onSurface.copy(alpha=.18f),Color(0xFF34C66A),raw?:position),CircleShape))
  val surface=if(source==null)Modifier.background(Color.White,CircleShape)else Modifier.drawBackdrop(source,{CircleShape},effects={blur(3.dp.toPx());lens(6.dp.toPx(),(5+10*expanded).dp.toPx(),chromaticAberration=false)},highlight={Highlight.Default.copy(width=1.dp,alpha=.9f)},onDrawSurface={drawRect(Color.White.copy(alpha=.72f-.25f*expanded))})
  Box(Modifier.align(Alignment.CenterStart).padding(start=7.dp).offset{IntOffset(((raw?:position)*travel).roundToInt(),0)}.size(31.dp,27.dp).graphicsLayer{scaleX=1f+.2f*expanded;scaleY=1f+.12f*expanded}.then(surface))
 }
}

@Composable fun BottomNav(tab:Int,onChoose:(Int)->Unit){
 val glass=LocalLook.current.glass;val labels=listOf("Подключение","Серверы","Настройки");val icons=listOf(Icons.Outlined.PowerSettingsNew,Icons.Outlined.Dns,Icons.Outlined.Settings)
 BoxWithConstraints(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal=24.dp,vertical=12.dp),contentAlignment=Alignment.Center){
  val width=minOf(maxWidth,360.dp);val slot=(width-12.dp)/3;val position by animateFloatAsState(tab.toFloat(),if(LocalLook.current.reduced)snap()else spring(.83f,500f),label="navigation lens")
  Box(Modifier.width(width).height(66.dp).chrome(CircleShape)){
   Box(Modifier.padding(start=6.dp).offset{IntOffset((slot*position).roundToPx(),0)}.width(slot).height(54.dp).align(Alignment.CenterStart).then(if(glass)Modifier.chrome(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha=.10f),CircleShape)else Modifier.background(MaterialTheme.colorScheme.secondaryContainer,CircleShape)))
   Row(Modifier.fillMaxSize().padding(6.dp)){labels.forEachIndexed{i,label->Column(Modifier.width(slot).fillMaxHeight().clip(CircleShape).selectable(i==tab,onClick={onChoose(i)},role=Role.Tab),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){VIcon(icons[i],null,Modifier.size(22.dp),if(i==tab)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant);Txt(label,size=10,bold=i==tab,color=if(i==tab)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)}}}
  }
 }
}

@Composable fun LiquidNavigation(tab:Int,onChoose:(Int)->Unit){
 if(LocalLook.current.glass){RpcLiquidDock(tab,onChoose)}else{SvcMaterialDock(tab,onChoose)}
 return
 val look=LocalLook.current
 val names=listOf("Подключение","Серверы","Настройки");val icons=listOf(Icons.Outlined.PowerSettingsNew,Icons.Outlined.Dns,Icons.Outlined.Settings)
 val tabsSource=rememberLayerBackdrop();val position=remember{Animatable(tab.toFloat())};val choose by rememberUpdatedState(onChoose);val current by rememberUpdatedState(tab)
 var raw by remember{mutableStateOf<Float?>(null)};var release by remember{mutableStateOf<Float?>(null)};var settle by remember{mutableIntStateOf(0)}
 val grip by animateFloatAsState(if(raw!=null)1f else 0f,if(look.reduced)snap()else spring(.95f,400f),label="nav grip")
 LaunchedEffect(tab,settle){if(raw==null){release?.let{position.snapTo(it)};release=null;if(look.reduced)position.snapTo(tab.toFloat())else position.animateTo(tab.toFloat(),spring(.85f,500f))}}
 BoxWithConstraints(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal=24.dp,vertical=12.dp),contentAlignment=Alignment.Center){
  val width=minOf(maxWidth,360.dp);val slot=(width-12.dp)/3;val px=with(LocalDensity.current){slot.toPx()}
  Box(Modifier.width(width).height(66.dp).pointerInput(px){awaitEachGesture{
   val down=awaitFirstDown(false);down.consume();val start=position.value;val downSlot=((down.position.x-6.dp.toPx())/px).toInt().coerceIn(0,2);var dragging=false;var cancelled=false
   try{while(true){val p=awaitPointerEvent().changes.firstOrNull{it.id==down.id}?:break;val dx=p.position.x-down.position.x;val dy=p.position.y-down.position.y;if(!dragging&&abs(dy)>viewConfiguration.touchSlop*2&&abs(dy)>abs(dx)){cancelled=true;break};if(abs(dx)>viewConfiguration.touchSlop)dragging=true;if(dragging){raw=(if(downSlot==current)start+dx/px else (p.position.x-6.dp.toPx())/px-.5f).coerceIn(0f,2f)};p.consume();if(!p.pressed)break}
    val end=raw;if(end!=null){release=end;raw=null;settle++};if(!cancelled)choose(if(dragging)(end?:current.toFloat()).roundToInt().coerceIn(0,2)else downSlot)
   }finally{if(raw!=null){release=raw;raw=null;settle++}}
  }}){
   if(!look.glass){Box(Modifier.matchParentSize().background(MaterialTheme.colorScheme.surfaceContainerHigh,CircleShape));Box(Modifier.padding(start=6.dp).offset{IntOffset((slot*(raw?:release?:position.value)).roundToPx(),0)}.width(slot).height(54.dp).align(Alignment.CenterStart).background(MaterialTheme.colorScheme.secondaryContainer,CircleShape))}
   Row(Modifier.fillMaxSize().layerBackdrop(tabsSource).then(if(look.glass)Modifier.chrome(CircleShape)else Modifier).padding(6.dp)){names.forEachIndexed{i,name->Column(Modifier.width(slot).fillMaxHeight().semantics(mergeDescendants=true){role=Role.Tab;selected=i==tab;contentDescription=name;onClick{choose(i);true}},horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){VIcon(icons[i],null,Modifier.size(22.dp),if(i==tab)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface);Txt(name,size=10,bold=i==tab)}}}
   val c=MaterialTheme.colorScheme
   if(look.glass)Box(Modifier.padding(start=6.dp).offset{IntOffset((slot*(raw?:release?:position.value)).roundToPx(),0)}.width(slot).height(54.dp).align(Alignment.CenterStart).drawBackdrop(tabsSource,{CircleShape},effects={if(grip>.001f)lens(8.dp.toPx()*grip,look.refraction.dp.toPx()*grip,chromaticAberration=true)},highlight={Highlight.Default.copy(width=1.dp,blurRadius=1.dp,alpha=.2f+.5f*grip)},layerBlock={scaleX=1f+.08f*grip;scaleY=1f+.18f*grip},onDrawSurface={drawRect((if(look.dark)Color.White else Color.Black).copy(alpha=.1f*(1f-.5f*grip)))}).clearAndSetSemantics{})
  }
 }
}

@Composable fun DemoNotice(){Txt("Предпросмотр · демонстрационные данные",Modifier.fillMaxWidth().padding(vertical=6.dp),size=11,secondary=true,maxLines=1)}

@Composable fun AppDialog(title:String,onDismiss:()->Unit,content:@Composable ColumnScope.()->Unit){
 if(LocalLook.current.glass){RpcSheet(title,onDismiss,content);return}
 if(LocalLook.current.glass){androidx.compose.ui.window.Dialog(onDismiss,properties=androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth=false)){Column(Modifier.fillMaxWidth().padding(24.dp).widthIn(max=360.dp).heightIn(max=620.dp).chrome(RoundedCornerShape(32.dp)).background(MaterialTheme.colorScheme.surface.copy(alpha=.80f),RoundedCornerShape(32.dp)).clip(RoundedCornerShape(32.dp)).verticalScroll(rememberScrollState()).padding(18.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){Box(Modifier.fillMaxWidth().padding(top=6.dp,bottom=8.dp),contentAlignment=Alignment.Center){Txt(title,size=17,bold=true,maxLines=2)};content()}}}
 else AlertDialog(onDismiss,title={LocalizedText(title)},text={Column(verticalArrangement=Arrangement.spacedBy(12.dp),content=content)},confirmButton={TextButton(onDismiss){LocalizedText("Закрыть")}})
}

@Composable fun ChoiceRow(label:String,selected:Boolean,onClick:()->Unit,subtitle:String?=null){
 if(optionQualifier(label)!=null){
  Row(Modifier.fillMaxWidth().clickable(onClick=onClick).heightIn(min=52.dp).padding(horizontal=16.dp,vertical=11.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
   Column(Modifier.weight(1f)){OptionTitle(label);if(subtitle!=null)Txt(subtitle,size=13,secondary=true,maxLines=3)}
   if(selected)VIcon(Icons.Outlined.Check,"Выбрано",tint=MaterialTheme.colorScheme.primary)else Spacer(Modifier.size(24.dp))
  };return
 }

 SettingRow(label,subtitle,onClick=onClick,trailing={if(selected)VIcon(Icons.Outlined.Check,"Выбрано",tint=MaterialTheme.colorScheme.primary)else Spacer(Modifier.size(24.dp))})
}

@Composable fun AppSlider(value:Float,onValue:(Float)->Unit,range:ClosedFloatingPointRange<Float>,label:String){
 if(!LocalLook.current.glass){Slider(value,onValue,valueRange=range);return}
 val edgeRefraction=LocalRpcLook.current.edgeRefraction
 val updated by rememberUpdatedState(onValue);val source=LocalSource.current;val c=MaterialTheme.colorScheme;val look=LocalLook.current
 var dragging by remember{mutableStateOf(false)};val expansion by animateFloatAsState(if(dragging)1f else 0f,if(look.reduced)snap()else spring(.85f,550f),label="slider grip")
 BoxWithConstraints(Modifier.fillMaxWidth().height(48.dp).semantics{contentDescription=L10n.text(label);progressBarRangeInfo=ProgressBarRangeInfo(value,range);setProgress{updated(it.coerceIn(range));true}}){
  val travel=with(LocalDensity.current){(maxWidth-32.dp).toPx()};val fraction=((value-range.start)/(range.endInclusive-range.start)).coerceIn(0f,1f)
  Box(Modifier.fillMaxWidth().height(48.dp).pointerInput(travel,range){awaitEachGesture{val down=awaitFirstDown();dragging=true;down.consume();fun apply(x:Float){updated(range.start+((x-16.dp.toPx())/travel).coerceIn(0f,1f)*(range.endInclusive-range.start))};try{apply(down.position.x);while(true){val p=awaitPointerEvent().changes.firstOrNull{it.id==down.id}?:break;apply(p.position.x);p.consume();if(!p.pressed)break}}finally{dragging=false}}},contentAlignment=Alignment.CenterStart){
   Box(Modifier.fillMaxWidth().height(6.dp).background(c.onSurface.copy(alpha=.15f),CircleShape))
   Box(Modifier.fillMaxWidth(fraction).height(6.dp).background(c.primary,CircleShape))
   val glass=if(source==null)Modifier.background(Color.White,CircleShape)else Modifier.drawBackdrop(source,{CircleShape},effects={blur(3.dp.toPx());if(edgeRefraction)lens(5.dp.toPx(),(5+10*expansion).dp.toPx())},highlight={Highlight.Default.copy(width=1.dp)},onDrawSurface={drawRect(Color.White.copy(alpha=.72f-.25f*expansion))})
   Box(Modifier.offset{IntOffset((fraction*travel).roundToInt(),0)}.size(32.dp,26.dp).graphicsLayer{scaleX=1f+.18f*expansion;scaleY=1f+.2f*expansion}.then(glass))
  }
 }
}

@Composable fun AppField(value:String,onChange:(String)->Unit,label:String,placeholder:String=""){
 if(!LocalLook.current.glass){OutlinedTextField(value,onChange,label={LocalizedText(label)},placeholder={LocalizedText(placeholder)},singleLine=true,modifier=Modifier.fillMaxWidth());return}
 Column(verticalArrangement=Arrangement.spacedBy(7.dp)){
  Txt(label,Modifier.padding(start=5.dp),size=12,secondary=true)
  Box(Modifier.fillMaxWidth().glassClip(RoundedCornerShape(12.dp)).background(if(LocalLook.current.dark)Color.Black.copy(alpha=.18f)else Color.White.copy(alpha=.65f)).glassBorder(.5.dp,MaterialTheme.colorScheme.onSurface.copy(alpha=.12f),RoundedCornerShape(12.dp)).padding(horizontal=12.dp,vertical=11.dp)){
   if(value.isEmpty())Txt(placeholder,size=15,secondary=true,maxLines=1)
   androidx.compose.foundation.text.BasicTextField(value,onChange,Modifier.fillMaxWidth(),singleLine=true,textStyle=androidx.compose.ui.text.TextStyle(color=MaterialTheme.colorScheme.onSurface,fontSize=16.sp,fontFamily=Inter),cursorBrush=SolidColor(MaterialTheme.colorScheme.primary))
  }
 }
}

@Composable fun Action(label:String,modifier:Modifier=Modifier,enabled:Boolean=true,onClick:()->Unit){
 if(LocalLook.current.glass){GButton(label,onClick,modifier,enabled=enabled);return}
 if(!LocalLook.current.glass){Button(onClick,modifier,enabled=enabled){LocalizedText(label)};return}
 val c=MaterialTheme.colorScheme;val interaction=remember{MutableInteractionSource()};val pressed by interaction.collectIsPressedAsState();val scale by animateFloatAsState(if(pressed).97f else 1f,spring(.9f,650f),label="action press")
 Box(modifier.heightIn(min=48.dp).graphicsLayer{scaleX=scale;scaleY=scale;alpha=if(enabled)1f else .4f}.chrome(CircleShape).background(c.primary.copy(alpha=.78f),CircleShape).clip(CircleShape).clickable(interaction,null,enabled=enabled,onClick=onClick).padding(horizontal=20.dp,vertical=13.dp),contentAlignment=Alignment.Center){Txt(label,bold=true,color=c.onPrimary)}
}

@Composable fun RpcToggle(checked:Boolean,onChange:(Boolean)->Unit){
 val edgeRefraction=LocalRpcLook.current.edgeRefraction
 val look=LocalLook.current;if(!look.glass){Switch(checked,onChange);return}
 val choose by rememberUpdatedState(onChange);val current by rememberUpdatedState(checked)
 var drag by remember{mutableStateOf<Float?>(null)};var pressed by remember{mutableStateOf(false)};var speed by remember{mutableFloatStateOf(0f)}
 val animated by animateFloatAsState(drag?:if(checked)1f else 0f,if(drag!=null||look.reduced)snap()else spring(.8f,650f),label="RPC toggle position")
 val progress=(drag?:animated).coerceIn(0f,1f);val presentation by rememberUpdatedState(progress)
 val tapScale by animateFloatAsState(if(pressed&&drag==null).96f else 1f,if(look.reduced)snap()else spring(.9f,800f),label="RPC toggle tap")
 val grip by animateFloatAsState(if(drag!=null)1f else 0f,if(look.reduced)snap()else spring(.72f,700f),label="RPC toggle lens")
 val track=rememberLayerBackdrop();val page=LocalSource.current;val combined=if(page!=null)rememberCombinedBackdrop(page,track)else track;val travel=with(LocalDensity.current){20.dp.toPx()}
 val off=Color(0xFF787880).copy(alpha=if(look.dark).36f else .2f);val on=if(look.dark)Color(0xFF30D158)else Color(0xFF34C759)
 Box(Modifier.size(80.dp,48.dp).semantics{role=Role.Switch;toggleableState=ToggleableState(checked);onClick{choose(!current);true}}.pointerInput(travel){awaitEachGesture{
  val down=awaitFirstDown(false);down.consume();pressed=true;val start=presentation;var sliding=false;val velocity=VelocityTracker();velocity.addPosition(down.uptimeMillis,down.position)
  try{while(true){val p=awaitPointerEvent().changes.firstOrNull{it.id==down.id}?:break;val dx=p.position.x-down.position.x;val dy=p.position.y-down.position.y;if(p.isConsumed||(!sliding&&abs(dy)>viewConfiguration.touchSlop&&abs(dy)>abs(dx)))break;velocity.addPosition(p.uptimeMillis,p.position);if(abs(dx)>viewConfiguration.touchSlop)sliding=true;if(sliding){drag=(start+dx/travel).coerceIn(0f,1f);speed=velocity.calculateVelocity().x;p.consume()};if(!p.pressed){choose(if(sliding)(drag?:start)>=.5f else !current);p.consume();break}}}finally{pressed=false;drag=null;speed=0f}
 }},contentAlignment=Alignment.Center){
  Box(Modifier.size(64.dp,28.dp).graphicsLayer{scaleX=tapScale;scaleY=tapScale}){
   Box(Modifier.size(80.dp,48.dp).align(Alignment.Center).layerBackdrop(track),contentAlignment=Alignment.Center){Box(Modifier.size(64.dp,28.dp).background(lerp(off,on,progress),CircleShape))}
   val deformation=(speed/2500f).coerceIn(-.15f,.15f)*grip
   val optical=Modifier.drawBackdrop(combined,{CircleShape},effects={blur(8.dp.toPx()*(1f-grip));if(edgeRefraction)lens(5.dp.toPx()*grip,10.dp.toPx()*grip,chromaticAberration=true)},highlight={Highlight.Ambient.copy(width=.33.dp,blurRadius=.17.dp,alpha=grip)},shadow={Shadow(radius=4.dp,color=Color.Black.copy(alpha=.08f))},innerShadow={InnerShadow(radius=4.dp*grip,alpha=grip)},layerBlock={scaleX=1f+.5f*grip+abs(deformation);scaleY=1f+.5f*grip-abs(deformation)*.4f},onDrawSurface={drawRect(Color.White.copy(alpha=(1f-grip).coerceIn(0f,1f)))})
   Box(Modifier.align(Alignment.CenterStart).offset{IntOffset((2.dp+20.dp*progress).roundToPx(),0)}.size(40.dp,24.dp).then(optical))
  }
 }
}
