package dev.ewnry.svc

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.*

@Composable fun SubscriptionImportMenu(expanded:Boolean,dismiss:()->Unit,content:@Composable ColumnScope.()->Unit){
 if(LocalLook.current.glass){RpcGlassMenu(expanded,dismiss,content);return}
 val gap=with(LocalDensity.current){8.dp.roundToPx()}
 val position=remember(gap){object:PopupPositionProvider{
  override fun calculatePosition(anchorBounds:IntRect,windowSize:IntSize,layoutDirection:LayoutDirection,popupContentSize:IntSize):IntOffset{
   val margin=gap*2
   val x=(anchorBounds.right-popupContentSize.width).coerceIn(margin,(windowSize.width-popupContentSize.width-margin).coerceAtLeast(margin))
   val below=anchorBounds.bottom+gap
   val y=(if(below+popupContentSize.height<windowSize.height-margin)below else anchorBounds.top-popupContentSize.height-gap).coerceIn(margin,(windowSize.height-popupContentSize.height-margin).coerceAtLeast(margin))
   return IntOffset(x,y)
  }
 }}
 val visible=remember{MutableTransitionState(false)};visible.targetState=expanded
 val transition=updateTransition(visible,label="subscription menu")
 val reduced=LocalLook.current.reduced
 val scale by transition.animateFloat(transitionSpec={if(reduced)snap()else spring(.82f,520f)},label="menu scale"){if(it)1f else .92f}
 val opacity by transition.animateFloat(transitionSpec={if(reduced)snap()else tween(110)},label="menu opacity"){if(it)1f else 0f}
 if(visible.currentState||visible.targetState)Popup(popupPositionProvider=position,onDismissRequest=dismiss,properties=PopupProperties(focusable=true)){
  val shape=RoundedCornerShape(26.dp)
  Column(Modifier.width(256.dp).graphicsLayer{alpha=opacity;scaleX=scale;scaleY=scale;transformOrigin=TransformOrigin(1f,0f)}.then(if(LocalLook.current.glass)Modifier.rpcChrome(shape)else Modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh,shape)).padding(vertical=8.dp),content=content)
 }
}
