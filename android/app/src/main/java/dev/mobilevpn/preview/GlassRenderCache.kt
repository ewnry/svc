package dev.mobilevpn.preview

import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.RenderEffect
import android.graphics.Shader
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.delay
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop

@Stable internal class GlassRenderCache(val original:LayerBackdrop,val filtered:LayerBackdrop)
internal val LocalGlassRenderCache=staticCompositionLocalOf<GlassRenderCache?>{null}

/** Shared full-resolution prefilter. Refraction stays local to each control. */
@Composable internal fun rememberGlassRenderCache(original:LayerBackdrop,blur:Float,generation:Any?=null,enabled:Boolean=true):GlassRenderCache{
    val layer=rememberGraphicsLayer()
    val radius=with(LocalDensity.current){blur.dp.toPx()}
    val effect=remember(radius){
        val saturation=RenderEffect.createColorFilterEffect(ColorMatrixColorFilter(ColorMatrix().apply{setSaturation(1.5f)}))
        (if(radius>0f)RenderEffect.createBlurEffect(radius,radius,saturation,Shader.TileMode.CLAMP)else saturation).asComposeRenderEffect()
    }
    SideEffect{layer.renderEffect=effect}
    val raster=remember(original){mutableStateOf<ImageBitmap?>(null)}
    val measured=remember(original){mutableStateOf(IntSize.Zero)}
    LaunchedEffect(original,radius,generation,enabled,measured.value){
        raster.value=null
        if(enabled){
            // Only the wallpaper is frozen. Moving lenses still sample live controls.
            delay(180)
            withFrameNanos{}
            withFrameNanos{}
            if(layer.size.width>0&&layer.size.height>0){
                try{raster.value=layer.toImageBitmap()}
                catch(cancelled:kotlinx.coroutines.CancellationException){throw cancelled}
                catch(_:Exception){raster.value=null}
            }
        }
    }
    val capture:ContentDrawScope.()->Unit=remember(original,layer,raster,measured){ {
        val dimensions=original.graphicsLayer.size
        if(measured.value!=dimensions)measured.value=dimensions
        if(dimensions.width>0&&dimensions.height>0){
            val bitmap=raster.value
            if(bitmap!=null&&bitmap.width==dimensions.width&&bitmap.height==dimensions.height)drawImage(bitmap)
            else{
                layer.record(this,layoutDirection,dimensions){drawLayer(original.graphicsLayer)}
                drawLayer(layer)
            }
        }
    } }
    val filtered=rememberLayerBackdrop(onDraw=capture)
    return remember(original,filtered){GlassRenderCache(original,filtered)}
}


