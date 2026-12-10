package dev.mobilevpn.preview

import android.app.ActivityManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.*
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.*
import com.kyant.backdrop.shadow.Shadow
import kotlin.math.roundToInt

internal data class GlassMenu(val key:Any,val anchor:Rect,val backdrop:LayerBackdrop?,val renderCache:GlassRenderCache?,val dismiss:()->Unit,val content:@Composable ColumnScope.()->Unit)
class RpcOverlay { internal var menu by mutableStateOf<GlassMenu?>(null);internal var open by mutableStateOf(false) }
val LocalRpcOverlay=staticCompositionLocalOf<RpcOverlay?>{null}

@Composable fun RpcGlassMenu(expanded:Boolean,onDismissRequest:()->Unit,content:@Composable ColumnScope.()->Unit){
    val host=LocalRpcOverlay.current?:return;val key=remember{Any()};val coordinates=remember{arrayOfNulls<androidx.compose.ui.layout.LayoutCoordinates>(1)}
    val currentContent by rememberUpdatedState(content);val dismiss by rememberUpdatedState(onDismissRequest)
    val backdrop=LocalModalBackdrop.current?:LocalBackdrop.current;val renderCache=LocalGlassRenderCache.current?.takeIf{it.original===backdrop}
    Box(Modifier.size(0.dp).onGloballyPositioned{coordinates[0]=it.parentLayoutCoordinates})
    val configuration=LocalConfiguration.current
    LaunchedEffect(expanded,configuration.screenWidthDp,configuration.screenHeightDp){withFrameNanos{};val anchor=coordinates[0]?.takeIf{it.isAttached}?.boundsInRoot();if(expanded&&anchor!=null){host.menu=GlassMenu(key,anchor,backdrop,renderCache,{dismiss()},{currentContent()});host.open=true}else if(host.menu?.key===key)host.open=false}
    DisposableEffect(key){onDispose{if(host.menu?.key===key)host.open=false}}
}

@Composable internal fun BoxScope.GlassMenuHost(host:RpcOverlay){
    val visible=remember{MutableTransitionState(false)};visible.targetState=host.open
    val reduced=LocalRpcLook.current.reduceMotion
    val transition=updateTransition(visible,label="glass menu")
    val opacity by transition.animateFloat(transitionSpec={if(reduced)snap()else tween(110)},label="menu opacity"){if(it)1f else 0f}
    val scale by transition.animateFloat(transitionSpec={if(reduced)snap()else spring(.82f,520f)},label="menu shape"){if(it)1f else .92f}
    val entry=host.menu
    LaunchedEffect(visible.currentState,visible.targetState){if(!visible.currentState&&!visible.targetState)host.menu=null}
    if(entry==null||(!visible.currentState&&!visible.targetState))return
    BackHandler{entry.dismiss()}
    BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black.copy(alpha=.08f*opacity)).clickable(interactionSource=remember{MutableInteractionSource()},indication=null){entry.dismiss()}){
        val density=LocalDensity.current;var menuSize by remember{mutableStateOf(IntSize.Zero)}
        val margin=with(density){16.dp.toPx()};val gap=with(density){8.dp.toPx()};val w=with(density){maxWidth.toPx()};val h=with(density){maxHeight.toPx()}
        val direction=LocalLayoutDirection.current;val safe=WindowInsets.safeDrawing
        val left=maxOf(margin,safe.getLeft(density,direction).toFloat());val right=maxOf(margin,safe.getRight(density,direction).toFloat())
        val safeTop=maxOf(margin,safe.getTop(density).toFloat());val bottom=maxOf(margin,safe.getBottom(density).toFloat())
        val x=(entry.anchor.right-menuSize.width).coerceIn(left,(w-menuSize.width-right).coerceAtLeast(left))
        val below=entry.anchor.bottom+gap;val top=(if(below+menuSize.height<h-bottom)below else entry.anchor.top-menuSize.height-gap).coerceIn(safeTop,(h-menuSize.height-bottom).coerceAtLeast(safeTop))
        val origin=if(top<entry.anchor.top)1f else 0f
        CompositionLocalProvider(LocalBackdrop provides entry.backdrop,LocalGlassRenderCache provides entry.renderCache){
        Surface(Modifier.offset{IntOffset(x.roundToInt(),top.roundToInt())}.widthIn(min=240.dp,max=320.dp).onGloballyPositioned{menuSize=it.size}.graphicsLayer{alpha=opacity;scaleX=scale;scaleY=scale;transformOrigin=TransformOrigin(1f,origin)}.rpcChrome(RoundedCornerShape(26.dp)).semantics{paneTitle="Меню выбора"},shape=glassShape(RoundedCornerShape(26.dp)),color=Color.Transparent){Column(Modifier.heightIn(max=380.dp).verticalScroll(rememberScrollState()).padding(vertical=8.dp),content=entry.content)}
        }
    }
}
