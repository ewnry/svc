package dev.ewnry.svc

import android.graphics.Bitmap
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.view.Surface
import android.view.TextureView
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import java.io.File

// Continuous hardware decode, not a new random seek/decode for every displayed frame.
// A small three-buffer bridge keeps video visible to the Compose glass backdrop.
@Composable internal fun HardwareVideoWallpaper(item:PersonalAsset){
 val context=LocalContext.current
 var frame by remember(item.id){mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null)}
 val player=remember(item.id){MediaPlayer()}
 val buffers=remember(item.id){arrayOfNulls<Bitmap>(3)}
 var surface by remember(item.id){mutableStateOf<Surface?>(null)}
 DisposableEffect(player){onDispose{runCatching{player.stop()};player.release();surface?.release()}}
 Box(Modifier.fillMaxSize()){
  AndroidView(modifier=Modifier.fillMaxSize().graphicsLayer{alpha=.001f},factory={ctx->TextureView(ctx).apply{
   isOpaque=false
   surfaceTextureListener=object:TextureView.SurfaceTextureListener{
    var last=0L;var index=0
    override fun onSurfaceTextureAvailable(texture:SurfaceTexture,width:Int,height:Int){
     texture.setDefaultBufferSize(720,1280)
     val output=Surface(texture);surface=output
     player.setSurface(output);player.setVolume(0f,0f);player.isLooping=true
     player.setOnPreparedListener{it.start()}
     player.setOnErrorListener{_,_,_->true}
     player.setDataSource(File(context.filesDir,item.file).path);player.prepareAsync()
    }
    override fun onSurfaceTextureSizeChanged(texture:SurfaceTexture,width:Int,height:Int){}
    override fun onSurfaceTextureDestroyed(texture:SurfaceTexture):Boolean{runCatching{player.pause()};player.setSurface(null);surface?.release();surface=null;return true}
    override fun onSurfaceTextureUpdated(texture:SurfaceTexture){
     val now=android.os.SystemClock.elapsedRealtime();if(now-last<32)return;last=now
     val bitmap=buffers[index]?:Bitmap.createBitmap(540,960,Bitmap.Config.ARGB_8888).also{buffers[index]=it}
     index=(index+1)%buffers.size
     getBitmap(bitmap)?.let{frame=it.asImageBitmap()}
    }
   }
  }})
  frame?.let{Image(it,null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)}
 }
}
