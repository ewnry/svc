package dev.ewnry.svc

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

data class Look(val glass:Boolean=false,val dark:Boolean=false,val blur:Float=20f,val refraction:Float=16f,val material:String="Blur",val reduced:Boolean=false,val nothing:Boolean=false,val hyper:Boolean=false)
val LocalLook=staticCompositionLocalOf{Look()}
val LocalSource=staticCompositionLocalOf<LayerBackdrop?>{null}
val Inter:FontFamily @Composable get()=GlassFont

@Composable fun AppDesign(store:UiStore,content:@Composable ()->Unit){
 val context=LocalContext.current;val dark=when(store.theme){"light"->false;"dark"->true;else->isSystemInDarkTheme()}
 val base=if(dark)dynamicDarkColorScheme(context)else dynamicLightColorScheme(context)
 val colors=if(store.accent=="system")base else runCatching{val roles=com.google.android.material.color.MaterialColors.getColorRoles(android.graphics.Color.parseColor(store.accent),!dark);base.copy(primary=Color(roles.accent),onPrimary=Color(roles.onAccent),primaryContainer=Color(roles.accentContainer),onPrimaryContainer=Color(roles.onAccentContainer))}.getOrDefault(base)
 val hyper=store.design=="hyperos";val nothing=store.design=="nothing";val glass=store.design=="glassy";val glassColors=if(store.accent=="system")colors.copy(primary=if(dark)Color(0xFF0A84FF)else Color(0xFF007AFF),onPrimary=Color.White)else colors;val scheme=if(hyper)hyperColors(dark)else if(nothing)nothingColors(dark)else if(glass)glassColors.copy(background=if(dark)Color(0xFF000000)else Color(0xFFF2F2F7),surface=if(dark)Color(0xFF111114)else Color.White,surfaceContainer=if(dark)Color(0xFF1C1C1E)else Color.White,surfaceContainerLow=if(dark)Color(0xFF1C1C1E)else Color.White,surfaceContainerHigh=if(dark)Color(0xFF242426)else Color(0xFFF8F8FC),surfaceContainerHighest=if(dark)Color(0xFF303033)else Color(0xFFE6E6EB),onSurface=if(dark)Color(0xFFF5F5F7)else Color(0xFF151518),onSurfaceVariant=if(dark)Color(0xFFA6A6AE)else Color(0xFF66666F),outline=if(dark)Color(0xFF64646B)else Color(0xFF9A9AA2))else colors
 val source=rememberLayerBackdrop();val look=Look(glass,dark,store.blur,store.refraction,store.liquid,store.reduceMotion,nothing,hyper)
 val materialRevision=store.materialRevision
 val materialUi=remember(store,materialRevision,nothing,hyper){if(nothing||hyper)MaterialUi()else MaterialUi.read(store)}
 val chosenFont=rememberAppFont(store)
 val selectedFont=chosenFont
 CompositionLocalProvider(LocalAppFont provides selectedFont,LocalMaterialUi provides materialUi){
 MaterialTheme(colorScheme=scheme,typography=if(glass)Typography(displaySmall=Typography().displaySmall.copy(fontFamily=Inter,fontSize=34.sp,lineHeight=41.sp,fontWeight=FontWeight.Bold),
headlineLarge=Typography().headlineLarge.copy(fontFamily=Inter,fontSize=34.sp,lineHeight=41.sp,fontWeight=FontWeight.Bold),
headlineMedium=Typography().headlineMedium.copy(fontFamily=Inter,fontSize=28.sp,lineHeight=34.sp),
titleLarge=Typography().titleLarge.copy(fontFamily=Inter,fontSize=22.sp,lineHeight=28.sp),
titleMedium=Typography().titleMedium.copy(fontFamily=Inter,fontSize=17.sp,lineHeight=22.sp,fontWeight=FontWeight.SemiBold),
titleSmall=Typography().titleSmall.copy(fontFamily=Inter,fontSize=15.sp,lineHeight=20.sp),
bodyLarge=Typography().bodyLarge.copy(fontFamily=Inter,fontSize=17.sp,lineHeight=22.sp),
bodyMedium=Typography().bodyMedium.copy(fontFamily=Inter,fontSize=15.sp,lineHeight=20.sp),
bodySmall=Typography().bodySmall.copy(fontFamily=Inter,fontSize=13.sp,lineHeight=18.sp),
labelLarge=Typography().labelLarge.copy(fontFamily=Inter,fontSize=17.sp,lineHeight=22.sp),
labelMedium=Typography().labelMedium.copy(fontFamily=Inter,fontSize=12.sp,lineHeight=16.sp),
labelSmall=Typography().labelSmall.copy(fontFamily=Inter,fontSize=11.sp,lineHeight=13.sp))else Typography().withAppFont(selectedFont)){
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
}

@Composable fun Modifier.chrome(shape:Shape=RoundedCornerShape(24.dp),strong:Boolean=false):Modifier{
 val c=MaterialTheme.colorScheme
 return if(LocalLook.current.glass)rpcChrome(shape)else background(if(strong)c.primaryContainer else c.surfaceContainerLow,glassShape(shape))
}

@Composable fun VIcon(icon:androidx.compose.ui.graphics.vector.ImageVector,label:String?,modifier:Modifier=Modifier,tint:Color=LocalContentColor.current){
 if(LocalLook.current.nothing){NothingIcon(icon,label,modifier,tint);return}
 if(!LocalLook.current.glass){Icon(icon,label?.let(L10n::text),modifier.size(24.dp),tint);return}
 GSymbol(icon,label,modifier,tint)
}

@Composable fun Txt(text:String,modifier:Modifier=Modifier,size:Int=16,bold:Boolean=false,secondary:Boolean=false,maxLines:Int=2,color:Color=Color.Unspecified){
 if(LocalLook.current.glass){GText(text,modifier,size,if(bold)FontWeight.SemiBold else FontWeight.Normal,secondary,color,maxLines);return}
 if(LocalMaterialUi.current.typography=="standard"){
  val typography=MaterialTheme.typography
  val style=when{size>=30->typography.headlineLarge;size>=24->typography.headlineSmall;size>=20->typography.titleLarge;size>=17->typography.bodyLarge;size>=15->typography.bodyLarge;size>=13->typography.bodyMedium;else->typography.bodySmall}
  LocalizedText(text,modifier,style=if(bold)style.copy(fontWeight=FontWeight.Medium)else style,color=if(color!=Color.Unspecified)color else if(secondary)MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,maxLines=maxLines,overflow=TextOverflow.Ellipsis);return
 }
 LocalizedText(text,modifier,fontSize=size.sp,lineHeight=(size+5).sp,fontWeight=if(bold)FontWeight.SemiBold else FontWeight.Normal,fontFamily=if(LocalLook.current.nothing)LocalAppFont.current else GlassFont,color=if(color!=Color.Unspecified)color else if(secondary)MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,maxLines=maxLines,overflow=TextOverflow.Ellipsis,letterSpacing=if(LocalLook.current.glass)(-.3).sp else 0.sp)
}

@Composable fun SmallButton(icon:androidx.compose.ui.graphics.vector.ImageVector,label:String,onClick:()->Unit){
 if(LocalLook.current.nothing){NothingButton(icon,label,onClick);return}
 if(LocalLook.current.glass){GIconButton(icon,label,onClick);return}
 IconButton(onClick,Modifier.size(48.dp)){VIcon(icon,label)}
}

@Composable fun Panel(modifier:Modifier=Modifier,content:@Composable ColumnScope.()->Unit){
 if(LocalLook.current.hyper){Column(modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(MaterialTheme.colorScheme.surface),content=content);return}
 if(LocalLook.current.glass){Box(modifier){GGroup(content=content)};return}
 if(LocalLook.current.nothing){Column(modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainerLow),content=content);return}
 MaterialPanel(modifier,content)
}

@Composable fun SettingRow(title:String,subtitle:String?=null,icon:androidx.compose.ui.graphics.vector.ImageVector?=null,value:String?=null,onClick:(()->Unit)?=null,trailing:(@Composable ()->Unit)?=null){
 if(LocalLook.current.hyper){HyperDetailRow(title,subtitle,value,icon!=null,onClick,trailing);return}
 if(LocalLook.current.nothing){NothingRow(title,subtitle,icon,value,onClick,trailing);return}
 if(LocalLook.current.glass){GRow(title,subtitle,icon,value,onClick,trailing);return}
 if(LocalMaterialUi.current.rows=="standard"){MaterialSettingRow(title,subtitle,icon,value,onClick,trailing);return}
 Row(Modifier.fillMaxWidth().then(if(onClick!=null)Modifier.clickable(onClick=onClick)else Modifier).heightIn(min=64.dp).padding(horizontal=16.dp,vertical=12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)){
  if(icon!=null){if(LocalLook.current.glass)VIcon(icon,null,Modifier.size(22.dp),MaterialTheme.colorScheme.primary)else Box(Modifier.size(34.dp).background(MaterialTheme.colorScheme.primary.copy(alpha=.10f),RoundedCornerShape(10.dp)),contentAlignment=Alignment.Center){VIcon(icon,null,Modifier.size(20.dp),MaterialTheme.colorScheme.primary)}}
  Column(Modifier.weight(1f)){Txt(title,bold=false);if(subtitle!=null)Txt(subtitle,size=12,secondary=true,maxLines=2)}
  if(trailing!=null)trailing()else{if(value!=null)SettingValue(value);if(onClick!=null)VIcon(Icons.Outlined.ChevronRight,null,Modifier.size(16.dp),MaterialTheme.colorScheme.onSurfaceVariant)}
 }
}

@Composable fun Sep(){if(LocalLook.current.nothing)return;HorizontalDivider(Modifier.padding(start=16.dp),thickness=.5.dp,color=MaterialTheme.colorScheme.onSurface.copy(alpha=.09f))}

@Composable fun AppSwitch(checked:Boolean,onChange:(Boolean)->Unit){AppSwitch(checked,onChange,true)}
@Composable fun AppSwitch(checked:Boolean,onChange:(Boolean)->Unit,enabled:Boolean){
 if(LocalLook.current.hyper){HyperSwitch(checked,"Переключатель",enabled,onChange);return}
 if(LocalLook.current.nothing){NothingToggle(checked,onChange,enabled);return}
 if(LocalLook.current.glass)GSwitch(checked,onChange,enabled)else Switch(checked,onChange,enabled=enabled)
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
 if(LocalLook.current.hyper){HyperDock(tab,onChoose=onChoose);return}
 if(LocalLook.current.nothing){NothingDock(tab,onChoose);return}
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
   if(look.glass)Box(Modifier.padding(start=6.dp).offset{IntOffset((slot*(raw?:release?:position.value)).roundToPx(),0)}.width(slot).height(54.dp).align(Alignment.CenterStart).drawBackdrop(tabsSource,{CircleShape},effects={if(grip>.001f)svcLiquidLens(8.dp.toPx()*grip,look.refraction.dp.toPx()*grip,chromaticAberration=true)},highlight={Highlight.Default.copy(width=1.dp,blurRadius=1.dp,alpha=.2f+.5f*grip)},layerBlock={scaleX=1f+.08f*grip;scaleY=1f+.18f*grip},onDrawSurface={drawRect((if(look.dark)Color.White else Color.Black).copy(alpha=.1f*(1f-.5f*grip)))}).clearAndSetSemantics{})
  }
 }
}

@Composable fun DemoNotice(){Txt("Предпросмотр · демонстрационные данные",Modifier.fillMaxWidth().padding(vertical=6.dp),size=11,secondary=true,maxLines=1)}

@Composable fun AppDialog(title:String,onDismiss:()->Unit,content:@Composable ColumnScope.()->Unit){
 if(LocalLook.current.nothing){NothingDialog(title,onDismiss,content);return}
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
   val glass=if(source==null)Modifier.background(Color.White,CircleShape)else Modifier.drawBackdrop(source,{CircleShape},effects={blur(3.dp.toPx());if(edgeRefraction)svcLiquidLens(5.dp.toPx(),(5+10*expansion).dp.toPx())},highlight={Highlight.Default.copy(width=1.dp)},onDrawSurface={drawRect(Color.White.copy(alpha=.72f-.25f*expansion))})
   Box(Modifier.offset{IntOffset((fraction*travel).roundToInt(),0)}.size(32.dp,26.dp).graphicsLayer{scaleX=1f+.18f*expansion;scaleY=1f+.2f*expansion}.then(glass))
  }
 }
}

@Composable fun AppField(value:String,onChange:(String)->Unit,label:String,placeholder:String="",secret:Boolean=false){
 if(LocalLook.current.nothing){NothingField(value,onChange,label,placeholder,secret=secret);return}
 if(!LocalLook.current.glass){MaterialInputField(value,onChange,label,placeholder,secret);return}
 val colors=MaterialTheme.colorScheme
 Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
  GText(label,Modifier.padding(start=16.dp),size=13,secondary=true,maxLines=2)
  Box(Modifier.fillMaxWidth().heightIn(min=52.dp).glassClip(RoundedCornerShape(16.dp)).iosGroupedSurface().padding(horizontal=16.dp,vertical=15.dp)){
   androidx.compose.foundation.text.BasicTextField(value,onChange,Modifier.fillMaxWidth().semantics{contentDescription=L10n.text(label)},singleLine=true,visualTransformation=if(secret)androidx.compose.ui.text.input.PasswordVisualTransformation()else androidx.compose.ui.text.input.VisualTransformation.None,textStyle=androidx.compose.ui.text.TextStyle(color=colors.onSurface,fontSize=17.sp,lineHeight=22.sp,fontFamily=Inter),cursorBrush=SolidColor(colors.primary),decorationBox={field->if(value.isEmpty())GText(placeholder,secondary=true);field()})
  }
 }
}

@Composable fun Action(label:String,modifier:Modifier=Modifier,enabled:Boolean=true,onClick:()->Unit){
 if(LocalLook.current.nothing){NothingAction(label,modifier,enabled,onClick);return}
 if(LocalLook.current.glass){GButton(label,onClick,modifier,enabled=enabled);return}
 if(!LocalLook.current.glass){MaterialAction(label,modifier,enabled,onClick);return}
 val c=MaterialTheme.colorScheme;val interaction=remember{MutableInteractionSource()};val pressed by interaction.collectIsPressedAsState();val scale by animateFloatAsState(if(pressed).97f else 1f,spring(.9f,650f),label="action press")
 Box(modifier.heightIn(min=48.dp).graphicsLayer{scaleX=scale;scaleY=scale;alpha=if(enabled)1f else .4f}.chrome(CircleShape).background(c.primary.copy(alpha=.78f),CircleShape).clip(CircleShape).clickable(interaction,null,enabled=enabled,onClick=onClick).padding(horizontal=20.dp,vertical=13.dp),contentAlignment=Alignment.Center){Txt(label,bold=true,color=c.onPrimary)}
}

@Composable fun RpcToggle(checked:Boolean,onChange:(Boolean)->Unit){
 if(LocalLook.current.nothing){NothingToggle(checked,onChange,true);return}
 if(LocalLook.current.glass)GSwitch(checked,onChange)else Switch(checked,onChange)
}
