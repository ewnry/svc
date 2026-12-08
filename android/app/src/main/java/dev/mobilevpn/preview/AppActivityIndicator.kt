package dev.mobilevpn.preview

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*

@Composable fun AppActivityIndicator(modifier:Modifier=Modifier,color:Color=MaterialTheme.colorScheme.primary,strokeWidth:Dp=2.dp){
 if(!LocalLook.current.glass){CircularProgressIndicator(modifier,color,strokeWidth);return}
 val reduced=LocalLook.current.reduced
 val phase=if(reduced)0f else rememberInfiniteTransition(label="activity").animateFloat(0f,12f,infiniteRepeatable(tween(1000,easing=LinearEasing)),label="activity steps").value
 Canvas(modifier.semantics{contentDescription=L10n.text("Загрузка");progressBarRangeInfo=ProgressBarRangeInfo.Indeterminate}){
  val radius=size.minDimension/2;val step=phase.toInt()
  repeat(12){index->rotate(index*30f){drawLine(color.copy(alpha=.18f+.82f*((index-step+12)%12)/11f),Offset(center.x,center.y-radius*.5f),Offset(center.x,center.y-radius*.86f),strokeWidth=radius*.16f,cap=StrokeCap.Round)}}
 }
}
