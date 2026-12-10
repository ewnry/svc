package dev.mobilevpn.preview

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.kyant.backdrop.backdrops.*
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.*
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow
import com.kyant.backdrop.shadow.InnerShadow
import androidx.compose.ui.zIndex
import kotlin.math.*

// Refraction source and indicator are separate layers, following Backdrop's catalog.
// Tap and drag share the same lens and spring settlement.
@Composable fun RpcLiquidDock(selected:Int,onSelect:(Int)->Unit){
    val sdp=LocalVpnRemote.current?.storeProduct()=="SDP"
    val names=listOf("Подключение",if(sdp)"Стратегии"else"Серверы")
    val icons=listOf(Icons.Outlined.PowerSettingsNew,Icons.Outlined.Dns)
    val look=LocalRpcLook.current;val contour=glassShape(CircleShape);val page=LocalBackdrop.current?:return
    val scroll=LocalDockContent.current
    val dockBackdrop=if(scroll!=null)rememberCombinedBackdrop(page,scroll)else page
    val renderedTabs=rememberLayerBackdrop()
        val selection=remember{Animatable(selected.coerceIn(0,1).toFloat())}
    var fromDrag by remember{mutableStateOf(false)}
    var tapMotion by remember{mutableStateOf(false)};var lastMain by remember{mutableIntStateOf(selected.coerceIn(0,1))}
    var raw by remember{mutableStateOf<Float?>(null)};var speed by remember{mutableFloatStateOf(0f)}
    var settle by remember{mutableIntStateOf(0)};var released by remember{mutableStateOf<Float?>(null)};var releaseVelocity by remember{mutableFloatStateOf(0f)}
    val choose by rememberUpdatedState(onSelect);val tab by rememberUpdatedState(selected)
    val held by animateFloatAsState(if(raw!=null||tapMotion)1f else 0f,if(look.reduceMotion)snap()else spring(.95f,if(fromDrag)350f else 1000f),label="lens grip")
    val smoothSpeed by animateFloatAsState(speed,if(raw!=null)snap()else spring(.95f,350f),label="lens velocity")
    LaunchedEffect(selected,settle){
        if(selected<2)lastMain=selected
        if(raw==null){
            released?.let{selection.snapTo(it)};released=null
            val target=lastMain.toFloat()
            val moving=abs(selection.value-target)>.001f
            tapMotion=tapMotion||moving
            try{if(look.reduceMotion)selection.snapTo(target)else if(moving)selection.animateTo(target,spring(if(fromDrag).78f else .9f,if(fromDrag)540f else 1400f),initialVelocity=if(fromDrag)releaseVelocity else 0f)else if(tapMotion)kotlinx.coroutines.delay(100)}finally{releaseVelocity=0f;tapMotion=false}
        }
    }
    val indicatorAlpha by animateFloatAsState(if(selected==2&&raw==null)0f else 1f,if(look.reduceMotion)snap()else tween(160),label="dock selection visibility")

    BoxWithConstraints(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal=12.dp).padding(bottom=6.dp).height(88.dp),contentAlignment=Alignment.Center){
        val totalWidth=minOf(maxWidth,400.dp);val width=totalWidth-74.dp;val slot=(width-8.dp)/2;val px=with(LocalDensity.current){slot.toPx()}
        val value={ (raw?:released?:selection.value).coerceIn(0f,1f) }
        val stretch={ (abs(smoothSpeed)/2000f).coerceAtMost(.03f)*held }
        val focused by remember{derivedStateOf{if(raw!=null)value().roundToInt()else if(tab<2)tab else -1}}
        Row(Modifier.width(totalWidth),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
        Box(Modifier.width(width).height(64.dp).pointerInput(px){awaitEachGesture{
            val down=awaitFirstDown(false);down.consume();val finger=(down.position.x-4.dp.toPx())/px
            val touched=floor(finger).toInt().coerceIn(0,1);val initial=selection.value
            val grab=if(touched==tab)finger-(initial+.5f)else 0f
            val tracker=VelocityTracker();tracker.addPosition(down.uptimeMillis,down.position)
            var dragging=false;var cancelled=false
            try{while(true){val event=awaitPointerEvent();val p=event.changes.firstOrNull{it.id==down.id}?:break
                if(p.isConsumed){cancelled=true;break}
                val dx=p.position.x-down.position.x;val dy=p.position.y-down.position.y
                if(!dragging&&abs(dy)>viewConfiguration.touchSlop*2&&abs(dy)>abs(dx)){cancelled=true;break}
                if(abs(dx)>viewConfiguration.touchSlop)dragging=true
                tracker.addPosition(p.uptimeMillis,p.position)
                if(dragging){raw=((p.position.x-4.dp.toPx())/px-.5f-grab).coerceIn(0f,1f);speed=tracker.calculateVelocity().x}
                p.consume();if(!p.pressed)break
            }
            val end=raw
            if(end!=null){fromDrag=true;tapMotion=true;released=end;releaseVelocity=(speed/px).coerceIn(-12f,12f);raw=null;settle++}
            if(!cancelled){if(!dragging){fromDrag=false;tapMotion=true;settle++};choose(if(dragging)(end?:tab.toFloat()).roundToInt().coerceIn(0,1)else touched)}
            }finally{if(raw!=null){tapMotion=true;released=raw;raw=null;settle++};speed=0f}
        }},contentAlignment=Alignment.CenterStart){
            Row(Modifier.fillMaxWidth().height(64.dp).layerBackdrop(renderedTabs).rpcChrome(contour,clear=true,backdrop=dockBackdrop).padding(4.dp),verticalAlignment=Alignment.CenterVertically){icons.forEachIndexed{i,icon->
                val strength=if(i==focused)1f else 0f
                Column(Modifier.width(slot).fillMaxHeight().semantics(mergeDescendants=true){role=Role.Tab;this.selected=i==selected;contentDescription=L10n.text(names[i]);onClick{fromDrag=false;tapMotion=true;settle++;choose(i);true}}.graphicsLayer{val proximity=if(raw!=null)(1f-abs(value()-i)).coerceIn(0f,1f)else strength;scaleX=1f+.08f*proximity*held;scaleY=scaleX},verticalArrangement=Arrangement.Center,horizontalAlignment=Alignment.CenterHorizontally){
                    GSymbol(icon,null,Modifier.size(24.dp),tint=if(strength>.5f)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                    GText(names[i],Modifier.graphicsLayer{alpha=.65f+.35f*strength},size=10,weight=if(i==selected)FontWeight.SemiBold else FontWeight.Medium,color=if(strength>.5f)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                }
            }}
            val optical=if(look.reduceTransparency)Modifier.graphicsLayer{alpha=indicatorAlpha;scaleX=1f+.10f*held;scaleY=1f+.32f*held}.background(MaterialTheme.colorScheme.onSurface.copy(alpha=.09f),contour)else Modifier.drawBackdrop(renderedTabs,{contour},effects={if(look.edgeRefraction&&held>.001f)svcLiquidLens(10.dp.toPx()*held,look.refraction.dp.toPx()*held,chromaticAberration=true,material=GlassMaterials.get(look.liquidStyle),optimization=look.optimization)},highlight={Highlight.Default.copy(width=1.dp,blurRadius=1.5.dp,alpha=held)},shadow={Shadow(radius=8.dp,alpha=held)},innerShadow={InnerShadow(radius=6.dp,alpha=.18f*held)},layerBlock={alpha=indicatorAlpha;scaleX=1f+.10f*held+stretch();scaleY=1f+.32f*held-stretch()*.4f;translationY=-2.dp.toPx()*held},onDrawSurface={drawRect((if(look.dark)Color.White else Color.Black).copy(alpha=(if(look.dark).065f else .055f)*(1f-.6f*held)))})
            Box(Modifier.padding(start=4.dp).offset{IntOffset((slot*value()).roundToPx(),0)}.width(slot).height(56.dp).zIndex(1f).then(optical).clearAndSetSemantics{})
        }
        val settingsPress=remember{MutableInteractionSource()};val pressed by settingsPress.collectIsPressedAsState()
        val settingsScale by animateFloatAsState(if(pressed).94f else 1f,if(look.reduceMotion)snap()else spring(.72f,600f),label="settings press")
        val active by animateFloatAsState(if(selected==2)1f else 0f,if(look.reduceMotion)snap()else tween(180),label="settings selection")
        Box(Modifier.size(64.dp).graphicsLayer{scaleX=settingsScale;scaleY=settingsScale}.rpcChrome(CircleShape,clear=true,backdrop=dockBackdrop)
            .background(MaterialTheme.colorScheme.primary.copy(alpha=.12f*active),CircleShape)
            .clickable(interactionSource=settingsPress,indication=null,role=Role.Tab){choose(2)}
            .semantics{this.selected=selected==2;contentDescription=L10n.text("Настройки")},contentAlignment=Alignment.Center){
            GSymbol(Icons.Outlined.Settings,null,Modifier.size(25.dp),tint=if(selected==2)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
        }
        }
    }
}
