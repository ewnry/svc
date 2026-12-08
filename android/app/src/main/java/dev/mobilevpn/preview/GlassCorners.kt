package dev.mobilevpn.preview

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.unit.*

private data class GlassCorner(val original:CornerSize,val amount:Float):CornerSize{
 override fun toPx(shapeSize:Size,density:Density)=original.toPx(shapeSize,density)*amount
}
internal fun roundedGlassShape(base:Shape,amount:Float):Shape{
 if(base !is CornerBasedShape||base.topStart is GlassCorner)return base
 val factor=amount.takeIf{it.isFinite()}?.coerceIn(.28f,1f)?:1f
 if(factor==1f)return base
 return base.copy(GlassCorner(base.topStart,factor),GlassCorner(base.topEnd,factor),GlassCorner(base.bottomEnd,factor),GlassCorner(base.bottomStart,factor))
}
@Composable internal fun glassShape(base:Shape):Shape{
 val look=LocalRpcLook.current
 return remember(base,look.glassy,look.roundness){if(look.glassy)roundedGlassShape(base,look.roundness)else base}
}
@Composable internal fun Modifier.glassClip(shape:Shape)=clip(glassShape(shape))
@Composable internal fun Modifier.glassBackground(color:Color,shape:Shape=RectangleShape)=background(color,glassShape(shape))
@Composable internal fun Modifier.glassBorder(width:Dp,color:Color,shape:Shape=RectangleShape)=border(width,color,glassShape(shape))

@Composable fun GlassCornerSettings(remote:Remote){
 val amount by remote.roundness.collectAsState()
 GPage("Скругление"){
  item{Box(Modifier.fillMaxWidth().padding(bottom=18.dp),contentAlignment=Alignment.Center){
   HomeLayoutPreview(remote.store,homeDefaults(homeStyle(remote.store),true),Modifier.width(180.dp).aspectRatio(.53f),amount)
  }}
  item{GGroup{Column(Modifier.padding(16.dp)){
   GSegment(listOf("Квадрат","Мягкий","Округлый"),when{amount<.5f->0;amount<.85f->1;else->2}){remote.setRoundness(listOf(.28f,.65f,1f)[it])}
   Spacer(Modifier.height(18.dp))
   Row(Modifier.fillMaxWidth()){GText("Скругление",Modifier.weight(1f));GText("${((amount-.28f)/.72f*100).toInt()} %",secondary=true)}
   GSlider((amount-.28f)/.72f,{remote.setRoundness(.28f+it*.72f,false)},{remote.setRoundness(remote.roundness.value)})
  }}}
 }
}
