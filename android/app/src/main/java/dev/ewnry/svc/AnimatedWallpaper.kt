package dev.ewnry.svc

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.media.MediaMetadataRetriever
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.*
import java.io.File

// Render into Compose's image layer so glass sampling sees the moving background too.
// Hardware video decode and bounded GIF rendering; no random frame extraction.
@Composable internal fun AnimatedWallpaper(item:PersonalAsset,animate:Boolean){
 val context=LocalContext.current;val lifecycle=LocalLifecycleOwner.current.lifecycle
 var resumed by remember{mutableStateOf(lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))}
 DisposableEffect(lifecycle){val observer=LifecycleEventObserver{_,_->resumed=lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)};lifecycle.addObserver(observer);onDispose{lifecycle.removeObserver(observer)}}
 var image by remember(item.id){mutableStateOf<ImageBitmap?>(null)}
 LaunchedEffect(item.id,resumed,animate){
  val file=File(context.filesDir,item.file)
  if(!resumed||!animate){image=withContext(Dispatchers.IO){android.graphics.BitmapFactory.decodeFile(WallpaperLibrary.poster(context,item).path)?.asImageBitmap()};return@LaunchedEffect}
  try{
  if(item.kind=="video")return@LaunchedEffect
  else{
   @Suppress("DEPRECATION")
   val movie=withContext(Dispatchers.IO){file.inputStream().use{android.graphics.Movie.decodeStream(it)}}
   requireNotNull(movie)
   val scale=minOf(1f,960f/maxOf(movie.width(),movie.height()).coerceAtLeast(1))
   val width=(movie.width()*scale).toInt().coerceAtLeast(1)
   val height=(movie.height()*scale).toInt().coerceAtLeast(1)
   val duration=movie.duration().takeIf{it>0}?:1000
   val started=android.os.SystemClock.elapsedRealtime()
   val buffers=List(3){Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888)};var index=0
   while(isActive){
    movie.setTime(((android.os.SystemClock.elapsedRealtime()-started)%duration).toInt())
    val frame=buffers[index];index=(index+1)%buffers.size
    frame.eraseColor(android.graphics.Color.TRANSPARENT)
    val canvas=android.graphics.Canvas(frame);canvas.scale(scale,scale);movie.draw(canvas,0f,0f)
    image=frame.asImageBitmap();delay(33)
   }

  }
  }catch(cancel:CancellationException){throw cancel}catch(_:Exception){image=withContext(Dispatchers.IO){android.graphics.BitmapFactory.decodeFile(WallpaperLibrary.poster(context,item).path)?.asImageBitmap()}}
 }
 if(item.kind=="video"&&resumed&&animate)HardwareVideoWallpaper(item)else image?.let{Image(it,null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)}
}
