package dev.ewnry.svc

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.*
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow
import com.kyant.backdrop.shadow.InnerShadow
import kotlin.math.abs
import kotlin.math.roundToInt

val GlassFont:FontFamily @Composable get()=LocalAppFont.current

@Composable fun GText(text:String,modifier:Modifier=Modifier,size:Int=17,weight:FontWeight=FontWeight.Normal,secondary:Boolean=false,color:Color=Color.Unspecified,maxLines:Int=1){
    LocalizedText(text,modifier,color=if(color!=Color.Unspecified)color else if(secondary)MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,fontFamily=GlassFont,fontSize=size.sp,fontWeight=weight,lineHeight=iosLineHeight(size).sp,letterSpacing=if(size>=28)(-.7).sp else if(size>=20)(-.25).sp else 0.sp,maxLines=maxLines,overflow=TextOverflow.Ellipsis)
}

@Composable fun GIconButton(icon:ImageVector,label:String,onClick:()->Unit,chrome:Boolean=true,enabled:Boolean=true){
    val source=remember{MutableInteractionSource()};val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if(pressed).93f else 1f,if(LocalRpcLook.current.reduceMotion)snap()else spring(.8f,650f),label="button press")
    Box(Modifier.size(44.dp).graphicsLayer{scaleX=scale;scaleY=scale;alpha=if(enabled)1f else .35f}.then(if(chrome)Modifier.rpcChrome(CircleShape)else Modifier).glassClip(CircleShape).clickable(source,indication=null,enabled=enabled,role=Role.Button,onClick=onClick),contentAlignment=Alignment.Center){GSymbol(icon,label,Modifier.size(21.dp),tint=MaterialTheme.colorScheme.onSurface)}
}

@Composable fun GButton(title:String,onClick:()->Unit,modifier:Modifier=Modifier,destructive:Boolean=false,filled:Boolean=true,enabled:Boolean=true){
    val interactions=remember{MutableInteractionSource()};val pressed by interactions.collectIsPressedAsState()
    val scale by animateFloatAsState(if(pressed).97f else 1f,if(LocalRpcLook.current.reduceMotion)snap()else spring(.85f,650f),label="action press")
    val accent=if(destructive)Color(0xFFFF453A)else MaterialTheme.colorScheme.primary
    Box(modifier.heightIn(min=48.dp).graphicsLayer{scaleX=scale;scaleY=scale;alpha=if(enabled)1f else .4f}.then(if(filled)Modifier.glassBackground(accent,CircleShape)else Modifier.rpcChrome(CircleShape,clear=true)).glassClip(CircleShape).clickable(interactions,null,enabled=enabled,role=Role.Button,onClick=onClick).padding(horizontal=22.dp,vertical=12.dp),contentAlignment=Alignment.Center){GText(title,size=17,weight=FontWeight.SemiBold,color=if(filled)MaterialTheme.colorScheme.onPrimary else accent)}
}

@Composable fun GGroup(title:String?=null,footer:String?=null,content:@Composable ColumnScope.()->Unit){
    Column(Modifier.fillMaxWidth()){
        if(title!=null)GText(title,Modifier.padding(start=16.dp,end=16.dp,top=24.dp,bottom=8.dp),size=13,secondary=true,maxLines=2)
        Column(Modifier.fillMaxWidth().glassClip(RoundedCornerShape(24.dp)).iosGroupedSurface(),content=content)
        if(footer!=null)GText(footer,Modifier.padding(start=16.dp,end=16.dp,top=8.dp),size=13,secondary=true,maxLines=5)
    }
}

@Composable fun GSeparator(inset:Dp=16.dp){Box(Modifier.fillMaxWidth().padding(start=inset).height(.5.dp).glassBackground(MaterialTheme.colorScheme.onSurface.copy(alpha=.12f)))}

@Composable fun GRow(title:String,subtitle:String?=null,icon:ImageVector?=null,value:String?=null,onClick:(()->Unit)?=null,trailing:(@Composable ()->Unit)?=null,destructive:Boolean=false){
    val interactions=remember{MutableInteractionSource()};val pressed by interactions.collectIsPressedAsState()
    val pressScale by animateFloatAsState(if(pressed).985f else 1f,if(LocalRpcLook.current.reduceMotion)snap()else tween(130),label="row press")
    Row(Modifier.graphicsLayer{scaleX=pressScale;scaleY=pressScale}.fillMaxWidth().glassBackground(if(pressed)MaterialTheme.colorScheme.onSurface.copy(alpha=.07f)else Color.Transparent).then(if(onClick!=null)Modifier.clickable(interactions,null,onClick=onClick)else Modifier).heightIn(min=if(subtitle==null)52.dp else 68.dp).padding(horizontal=16.dp,vertical=if(trailing!=null)0.dp else if(subtitle==null)12.dp else 13.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
        if(icon!=null)IosSettingsIcon(icon,destructive)
        Column(Modifier.weight(1f)){GText(title,maxLines=2,color=if(destructive)Color(0xFFFF453A)else Color.Unspecified);if(subtitle!=null)GText(subtitle,Modifier.padding(top=2.dp),size=15,secondary=true,maxLines=3)}
        if(value!=null)SettingValue(value)
        if(trailing!=null)trailing()else if(onClick!=null)GSymbol(Icons.Outlined.ChevronRight,null,Modifier.size(14.dp),tint=MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha=.55f))
    }
}

@Composable fun GChoice(title:String,value:String,options:List<Pair<String,String>>,selected:String,onChoose:(String)->Unit,icon:ImageVector?=null){
    var open by remember{mutableStateOf(false)}
    Box{GRow(title,icon=icon,value=value,onClick={open=true});RpcGlassMenu(open,{open=false}){options.forEach{(id,label)->GMenuItem(label,selected=id==selected,onClick={onChoose(id);open=false})}}}
}

@Composable fun GMenuItem(title:String,icon:ImageVector?=null,selected:Boolean=false,destructive:Boolean=false,onClick:()->Unit){
    val source=remember{MutableInteractionSource()};val pressed by source.collectIsPressedAsState()
    Row(Modifier.fillMaxWidth().heightIn(min=48.dp).glassClip(RoundedCornerShape(14.dp)).glassBackground(if(pressed)MaterialTheme.colorScheme.onSurface.copy(alpha=.08f)else Color.Transparent).clickable(source,null,role=Role.Button,onClick=onClick).padding(horizontal=12.dp,vertical=12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
        if(selected)GSymbol(Icons.Outlined.Check,null,Modifier.size(18.dp),tint=MaterialTheme.colorScheme.primary)else Spacer(Modifier.width(18.dp))
        if(destructive)GText(title,Modifier.weight(1f),color=Color(0xFFFF453A),maxLines=3)else OptionTitle(title,Modifier.weight(1f))
        if(icon!=null)GSymbol(icon,null,Modifier.size(20.dp),tint=if(destructive)Color(0xFFFF453A)else MaterialTheme.colorScheme.onSurface)
    }
}

@Composable fun GSearch(value:String,onValueChange:(String)->Unit,hint:String,compactProgress:Float=0f,onExpand:()->Unit={}){
    val progress=compactProgress.coerceIn(0f,1f)
    Row(Modifier.fillMaxWidth().height(48.dp-4.dp*progress).rpcChrome(CircleShape,clear=true).glassClip(CircleShape).then(if(progress>.5f)Modifier.clickable(onClick=onExpand).semantics{contentDescription=L10n.text("Поиск")}else Modifier).padding(horizontal=11.dp+1.dp*progress),verticalAlignment=Alignment.CenterVertically){
        GSymbol(Icons.Outlined.Search,null,Modifier.size(20.dp),tint=MaterialTheme.colorScheme.onSurfaceVariant)
        Row(Modifier.weight(1f).clipToBounds().graphicsLayer{alpha=1f-progress},verticalAlignment=Alignment.CenterVertically){
         Spacer(Modifier.width(7.dp))
         BasicTextField(value,onValueChange,Modifier.weight(1f).padding(vertical=10.dp),enabled=progress<.5f,singleLine=true,textStyle=TextStyle(fontFamily=GlassFont,fontSize=17.sp,color=MaterialTheme.colorScheme.onSurface),cursorBrush=SolidColor(MaterialTheme.colorScheme.primary),keyboardOptions=KeyboardOptions(imeAction=ImeAction.Search),decorationBox={field->if(value.isEmpty())GText(hint,secondary=true);field()})
         if(value.isNotEmpty())GIconButton(Icons.Outlined.Cancel,"Очистить",{onValueChange("")},chrome=false)
        }
    }
}

@Composable fun GSwitch(checked:Boolean,onChange:(Boolean)->Unit,enabled:Boolean=true){
    val choose by rememberUpdatedState(onChange);val look=LocalRpcLook.current
    var drag by remember{mutableStateOf<Float?>(null)};var pressed by remember{mutableStateOf(false)};var speed by remember{mutableFloatStateOf(0f)}
    val animated by animateFloatAsState(drag?:if(checked)1f else 0f,if(drag!=null||look.reduceMotion)snap()else spring(.8f,650f),label="liquid toggle position")
    val progress=(drag?:animated).coerceIn(0f,1f);val presentation by rememberUpdatedState(progress)
    val tapScale by animateFloatAsState(if(pressed&&drag==null).96f else 1f,if(look.reduceMotion)snap()else spring(.9f,800f),label="toggle tap feedback")
    val grip by animateFloatAsState(if(pressed)1f else 0f,if(look.reduceMotion)snap()else spring(.85f,700f),label="liquid toggle lens")
    val source=rememberLayerBackdrop();val page=LocalBackdrop.current;val toggleBackdrop=if(page!=null)rememberCombinedBackdrop(page,source)else source;val travel=with(LocalDensity.current){22.dp.toPx()}
    val off=Color(0xFF787880).copy(alpha=if(look.dark).36f else .2f);val on=if(look.customAccent)MaterialTheme.colorScheme.primary else if(look.dark)Color(0xFF30D158)else Color(0xFF34C759)
    val background=MaterialTheme.colorScheme.surfaceContainer
    Box(Modifier.size(80.dp,48.dp).graphicsLayer{alpha=if(enabled)1f else .5f}.semantics{role=Role.Switch;toggleableState=ToggleableState(checked);if(enabled)onClick{choose(!checked);true}else disabled()}.pointerInput(enabled,checked){
        if(!enabled)return@pointerInput
        awaitEachGesture{
            val down=awaitFirstDown(false);down.consume();pressed=true
            val start=presentation;var sliding=false
            val velocity=VelocityTracker();velocity.addPosition(down.uptimeMillis,down.position)
            try{while(true){
                val event=awaitPointerEvent();val p=event.changes.firstOrNull{it.id==down.id}?:break
                val dx=p.position.x-down.position.x;val dy=p.position.y-down.position.y
                if(p.isConsumed||(!sliding&&abs(dy)>viewConfiguration.touchSlop&&abs(dy)>abs(dx)))break
                velocity.addPosition(p.uptimeMillis,p.position)
                if(abs(dx)>viewConfiguration.touchSlop)sliding=true
                if(sliding){drag=(start+dx/travel).coerceIn(0f,1f);speed=velocity.calculateVelocity().x;p.consume()}
                if(!p.pressed){choose(if(sliding)(drag?:start)>=.5f else !checked);p.consume();break}
            }}finally{pressed=false;drag=null;speed=0f}
        }
    },contentAlignment=Alignment.Center){
        Box(Modifier.size(64.dp,28.dp).graphicsLayer{scaleX=tapScale;scaleY=tapScale}){
            Box(Modifier.size(80.dp,48.dp).align(Alignment.Center).layerBackdrop(source),contentAlignment=Alignment.Center){Box(Modifier.size(64.dp,28.dp).background(lerp(off,on,progress),CircleShape))}
            val deformation=(speed/2500f).coerceIn(-.15f,.15f)*grip
            val optical=if(!look.reduceTransparency)Modifier.drawBackdrop(
                backdrop=toggleBackdrop,shape={CircleShape},effects={blur(8.dp.toPx()*(1f-grip));if(look.edgeRefraction)svcLiquidLens(5.dp.toPx()*grip,10.dp.toPx()*grip,chromaticAberration=true,material=GlassMaterials.get(look.liquidStyle),optimization=look.optimization)},
                highlight={Highlight.Ambient.copy(width=.33.dp,blurRadius=.17.dp,alpha=grip)},shadow={Shadow(radius=4.dp,color=Color.Black.copy(alpha=.08f))},innerShadow={InnerShadow(radius=4.dp*grip,alpha=grip)},
                layerBlock={scaleX=1f+.5f*grip+abs(deformation);scaleY=1f+.5f*grip-abs(deformation)*.4f},onDrawSurface={drawRect(Color.White.copy(alpha=(1f-grip).coerceIn(0f,1f)))})
            else Modifier.graphicsLayer{val scale=if(look.reduceMotion)1f else 1f+.5f*grip;scaleX=scale;scaleY=scale}.shadow(1.5.dp,CircleShape).background(Color.White,CircleShape)
            Box(Modifier.align(Alignment.CenterStart).offset{IntOffset((2.dp+22.dp*progress).roundToPx(),0)}.size(38.dp,24.dp).then(optical))
        }
    }
}

@Composable fun GSegment(options:List<String>,selected:Int,onSelect:(Int)->Unit){
    if(options.isEmpty())return
    var drag by remember{mutableStateOf<Float?>(null)};val chosen by rememberUpdatedState(onSelect);val current by rememberUpdatedState(selected)
    val look=LocalRpcLook.current;val contour=glassShape(CircleShape);val source=rememberLayerBackdrop()
    var released by remember{mutableStateOf<Float?>(null)};var settle by remember{mutableIntStateOf(0)}
    val position=remember{Animatable(selected.toFloat())}
    val grip by animateFloatAsState(if(drag!=null)1f else 0f,if(look.reduceMotion)snap()else spring(.95f,400f),label="segment lens grip")
    LaunchedEffect(selected,settle){if(drag==null){released?.let{position.snapTo(it)};released=null;if(look.reduceMotion)position.snapTo(selected.toFloat())else position.animateTo(selected.toFloat(),spring(.85f,650f))}}
    val value=(drag?:released?:position.value).coerceIn(0f,options.lastIndex.toFloat())
    BoxWithConstraints(Modifier.fillMaxWidth().height(48.dp),contentAlignment=Alignment.Center){
        val segment=(maxWidth-4.dp)/options.size;val px=with(LocalDensity.current){segment.toPx()}
        Box(Modifier.fillMaxWidth().height(48.dp).pointerInput(options){awaitEachGesture{
            val down=awaitFirstDown(false);down.consume();var moved=false
            try{while(true){val event=awaitPointerEvent();val p=event.changes.firstOrNull{it.id==down.id}?:break
                if(p.isConsumed)break
                if(abs(p.position.x-down.position.x)>viewConfiguration.touchSlop)moved=true
                if(!moved&&abs(p.position.y-down.position.y)>viewConfiguration.touchSlop*2)break
                if(moved)drag=((p.position.x-2.dp.toPx())/px-.5f).coerceIn(0f,options.lastIndex.toFloat())
                p.consume();if(!p.pressed){val target=if(moved)(drag?:current.toFloat()).roundToInt()else ((p.position.x-2.dp.toPx())/px).toInt().coerceIn(0,options.lastIndex);released=drag;drag=null;settle++;chosen(target);break}
            }}finally{if(drag!=null){released=drag;drag=null;settle++}}
        }}){
            Row(Modifier.fillMaxSize().layerBackdrop(source).glassBackground(MaterialTheme.colorScheme.onSurface.copy(alpha=.075f),CircleShape).padding(horizontal=2.dp),verticalAlignment=Alignment.CenterVertically){options.forEachIndexed{i,label->
                Box(Modifier.weight(1f).fillMaxHeight().semantics{role=Role.Tab;this.selected=i==selected;contentDescription=L10n.text(label);onClick{chosen(i);true}},contentAlignment=Alignment.Center){/* Labels render above the selection, never inside its refraction source. */}
            }}
            val optical=if(look.reduceTransparency)Modifier.background(if(look.dark)Color(0xFF636366)else Color.White,contour)else Modifier.drawBackdrop(source,{contour},effects={if(look.edgeRefraction&&grip>.001f)svcLiquidLens(5.dp.toPx()*grip,look.refraction.dp.toPx()*.6f*grip,chromaticAberration=true,material=GlassMaterials.get(look.liquidStyle),optimization=look.optimization)},highlight={Highlight.Default.copy(width=.7.dp,blurRadius=1.dp,alpha=.25f+.6f*grip)},innerShadow={InnerShadow(radius=3.dp,alpha=.3f*grip)},shadow={Shadow(radius=5.dp,alpha=.5f*grip)},layerBlock={scaleX=1f+.03f*grip;scaleY=1f+.22f*grip},onDrawSurface={drawRect((if(look.dark)Color(0xFF636366)else Color.White).copy(alpha=.9f*(1f-.4f*grip)))})
            Box(Modifier.offset{IntOffset((2.dp+segment*value).roundToPx(),2.dp.roundToPx())}.width(segment).height(44.dp).then(optical).clearAndSetSemantics{})
            Row(Modifier.fillMaxSize().padding(horizontal=2.dp),verticalAlignment=Alignment.CenterVertically){options.forEachIndexed{i,label->
                Box(Modifier.weight(1f).fillMaxHeight().clearAndSetSemantics{},contentAlignment=Alignment.Center){GText(label,Modifier.padding(horizontal=4.dp),size=15,weight=if(i==selected)FontWeight.SemiBold else FontWeight.Medium)}
            }}
        }
    }
}


