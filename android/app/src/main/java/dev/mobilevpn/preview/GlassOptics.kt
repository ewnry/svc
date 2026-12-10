package dev.mobilevpn.preview

import android.graphics.RuntimeShader
import android.graphics.Paint
import android.graphics.BlendMode
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.unit.Density
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.LayerBackdrop

internal val LocalModalBackdrop=staticCompositionLocalOf<LayerBackdrop?>{null}
internal val LocalDockContent=staticCompositionLocalOf<LayerBackdrop?>{null}

/** Sharp samples fade into the shared blur before the optical lens is applied. */
internal class GlassOptics(private val filtered:Backdrop,private val original:Backdrop,private val shape:Shape):Backdrop{
 override val isCoordinatesDependent=true
 private var lastKey:Any?=null
 private val mask=RuntimeShader("""
  uniform float2 size;
  uniform float4 radii;
  uniform float width;
  half4 main(float2 xy){
   float2 p=xy-size*.5;
   float r=p.x<0. ? (p.y<0. ? radii.x:radii.w):(p.y<0. ? radii.y:radii.z);
   float2 q=abs(p)-(size*.5-r);
   float d=length(max(q,0.))+min(max(q.x,q.y),0.)-r;
   float a=.18*(1.-smoothstep(0.,width,max(-d,0.)));
   return half4(a);
  }
 """)
 private val paint=Paint().apply{shader=mask;blendMode=BlendMode.DST_IN}
 override fun DrawScope.drawBackdrop(density:Density,coordinates:LayoutCoordinates?,layerBlock:(GraphicsLayerScope.()->Unit)?){
  with(filtered){drawBackdrop(density,coordinates,layerBlock)}
  val key=Triple(size,this.density,layoutDirection)
  if(key!=lastKey){
   lastKey=key
   val r=(shape.createOutline(size,layoutDirection,density) as? Outline.Rounded)?.roundRect
   mask.setFloatUniform("size",size.width,size.height)
   mask.setFloatUniform("width",(size.minDimension*.3f).coerceAtMost(18f*density.density))
   mask.setFloatUniform("radii",r?.topLeftCornerRadius?.x?:0f,r?.topRightCornerRadius?.x?:0f,r?.bottomRightCornerRadius?.x?:0f,r?.bottomLeftCornerRadius?.x?:0f)
  }
  val canvas=drawContext.canvas.nativeCanvas
  val checkpoint=canvas.saveLayer(0f,0f,size.width,size.height,null)
  with(original){drawBackdrop(density,coordinates,layerBlock)}
  canvas.drawRect(0f,0f,size.width,size.height,paint)
  canvas.restoreToCount(checkpoint)
 }
}
