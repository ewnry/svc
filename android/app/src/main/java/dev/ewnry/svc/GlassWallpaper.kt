package dev.ewnry.svc

import android.graphics.ImageDecoder
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import kotlin.math.*

internal object WallpaperRenderGeneration{val value=kotlinx.coroutines.flow.MutableStateFlow(0);fun loaded(){value.value++}}
private object WallpaperCache{
 private val mutex=Mutex()
 private val images=object:android.util.LruCache<String,ImageBitmap>(48*1024*1024){override fun sizeOf(key:String,image:ImageBitmap)=image.width*image.height*4}
 suspend fun load(context:android.content.Context,key:String):ImageBitmap?=mutex.withLock{
  images.get(key)?:runCatching{val bitmap=if(key.startsWith("custom:"))android.graphics.BitmapFactory.decodeFile(File(context.filesDir,"glass-wallpaper.jpg").absolutePath)else context.assets.open(key).use{android.graphics.BitmapFactory.decodeStream(it)};bitmap?.asImageBitmap()?.also{images.put(key,it)}}.getOrNull()
 }
}
private val wallpaperPresets=listOf("none" to "Без фона","sky" to "iOS 26 · Sky","shadow" to "iOS 26 · Shadow","halo" to "iOS 26 · Halo","dusk" to "iOS 26 · Dusk")
private fun wallpaperKey(value:String)=when(value){"azure"->"sky";"violet"->"dusk";"silver"->"shadow";"mint"->"halo";else->value}

@Composable fun GlassWallpaper(remote:Remote,modifier:Modifier=Modifier,notifyReady:Boolean=true){
    val name by remote.wallpaper.collectAsState();val blur by remote.wallpaperBlur.collectAsState();val dim by remote.wallpaperDim.collectAsState()
    val context=LocalContext.current;val dark=LocalRpcLook.current.dark
    val personal=remember(name){if(name.startsWith("library:"))PersonalLibrary.items(context,"wallpapers").firstOrNull{it.id==name.substringAfter(':')}else null}
    val personalImage by produceState<ImageBitmap?>(null,personal?.id){value=withContext(Dispatchers.IO){personal?.let{android.graphics.BitmapFactory.decodeFile(WallpaperLibrary.poster(context,it).path)?.asImageBitmap()}};if(notifyReady)WallpaperRenderGeneration.loaded()}
    val custom by produceState<ImageBitmap?>(null,name){if(name.startsWith("custom:"))value=withContext(Dispatchers.IO){WallpaperCache.load(context,name)};if(notifyReady)WallpaperRenderGeneration.loaded()}
    Box(modifier.fillMaxSize()){
        if(name!="none")Box(Modifier.fillMaxSize().blur(blur.dp)){
            if(personal!=null){if(personal.kind=="image"||!notifyReady)personalImage?.let{Image(it,null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)}else AnimatedWallpaper(personal,!LocalRpcLook.current.reduceMotion)}else if(name.startsWith("custom:")&&custom!=null)Image(custom!!,"",Modifier.fillMaxSize(),contentScale=ContentScale.Crop)else WallpaperArt(name,Modifier.fillMaxSize(),notifyReady)
        }
        if(name!="none"){
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha=dim)))
            val shade=if(dark)Color.Black else Color.White
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to shade.copy(alpha=.32f),.3f to Color.Transparent,.7f to Color.Transparent,1f to shade.copy(alpha=.2f))))
        }
    }
}

@Composable private fun WallpaperArt(name:String,modifier:Modifier=Modifier,notifyReady:Boolean=false){
    val context=LocalContext.current;val dark=LocalRpcLook.current.dark;val key=wallpaperKey(name)
    var image by remember{mutableStateOf<ImageBitmap?>(null)}
    LaunchedEffect(key,dark){withContext(Dispatchers.IO){WallpaperCache.load(context,"wallpapers/${key}_${if(dark)"dark"else"light"}.jpg")}?.let{image=it;if(notifyReady)WallpaperRenderGeneration.loaded()}}
    image?.let{Image(it,null,modifier,contentScale=ContentScale.Crop)}
}

@Composable fun GlassWallpaperSettings(remote:Remote){
    val chosen by remote.wallpaper.collectAsState();val blur by remote.wallpaperBlur.collectAsState();val dim by remote.wallpaperDim.collectAsState()
    val context=LocalContext.current;val scope=rememberCoroutineScope();val error=LocalGError.current
    var importing by remember{mutableStateOf(false)}
    var libraryVersion by remember{mutableIntStateOf(0)}
    var importError by remember{mutableStateOf("")}
    val library=remember(libraryVersion){PersonalLibrary.items(context,"wallpapers")}
    LaunchedEffect(Unit){
     val old=File(context.filesDir,"glass-wallpaper.jpg")
     if(chosen.startsWith("custom:")&&old.isFile&&PersonalLibrary.items(context,"wallpapers").none{it.id=="legacy"}){
      withContext(Dispatchers.IO){val dir=File(context.filesDir,"wallpapers").apply{mkdirs()};old.copyTo(File(dir,"wall-legacy.jpg"),true);PersonalLibrary.add(context,"wallpapers",PersonalAsset("legacy","Мои обои","wallpapers/wall-legacy.jpg","image"))}
      remote.setWallpaper("library:legacy");libraryVersion++
     }
    }
    val picker=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->if(uri!=null)scope.launch{
     importing=true;importError=""
     try{val item=withContext(Dispatchers.IO){WallpaperLibrary.import(context,uri)};libraryVersion++;remote.setWallpaper("library:${item.id}")}
     catch(cancel:CancellationException){throw cancel}catch(_:Exception){importError="Не удалось добавить фон. Выберите изображение, GIF или видео до 100 МБ."}finally{importing=false}
    }}
    GPage("Обои"){
        item{GGroup{GRow(if(importing)"Загрузка…"else"Добавить обои",icon=Icons.Outlined.PhotoLibrary,onClick={if(!importing)picker.launch(arrayOf("image/*","video/*"))})}}
        if(importError.isNotBlank())item{GText(importError,size=13,color=MaterialTheme.colorScheme.error,maxLines=4)}
        if(library.isNotEmpty()){
         item{GText("Мои обои",Modifier.padding(top=20.dp,bottom=8.dp,start=16.dp),size=13,secondary=true)}
         items(library.size){index->val item=library[index]
          val preview by produceState<ImageBitmap?>(null,item.id){value=withContext(Dispatchers.IO){android.graphics.BitmapFactory.decodeFile(WallpaperLibrary.poster(context,item).path)?.asImageBitmap()}}
          Row(Modifier.fillMaxWidth().padding(bottom=8.dp).glassClip(RoundedCornerShape(18.dp)).iosGroupedSurface().clickable{remote.setWallpaper("library:${item.id}")}.padding(10.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
           Box(Modifier.size(72.dp,64.dp).clip(RoundedCornerShape(10.dp))){preview?.let{Image(it,null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)}}
           Column(Modifier.weight(1f)){GText(item.name,size=15,maxLines=2);GText(when(item.kind){"video"->"Видео";"gif"->"GIF";else->"Изображение"},size=12,secondary=true)}
           if(chosen=="library:${item.id}")GSymbol(Icons.Outlined.Check,null,Modifier.size(20.dp),tint=MaterialTheme.colorScheme.primary)
           GIconButton(Icons.Outlined.DeleteOutline,"Удалить обои",{if(chosen=="library:${item.id}")remote.setWallpaper("none");scope.launch{withContext(Dispatchers.IO){WallpaperLibrary.remove(context,item)};libraryVersion++}},chrome=false)
          }
         }
        }
        item{GText("Видео и GIF воспроизводятся без звука. При уменьшении движения отображается неподвижный кадр.",size=13,secondary=true,maxLines=4)}
        item{GText("Готовые обои",Modifier.padding(top=24.dp,bottom=10.dp,start=16.dp),size=13,secondary=true)}
        item{Column(verticalArrangement=Arrangement.spacedBy(12.dp)){
            wallpaperPresets.chunked(2).forEach{row->Row(horizontalArrangement=Arrangement.spacedBy(12.dp)){
                row.forEach{(key,label)->Column(Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.surfaceContainer).clickable{remote.setWallpaper(key)}){
                    Box(Modifier.fillMaxWidth().aspectRatio(1.5f),contentAlignment=Alignment.Center){if(key=="none")GSymbol(Icons.Outlined.FormatColorReset,null,Modifier.size(26.dp),tint=MaterialTheme.colorScheme.onSurfaceVariant)else WallpaperArt(key,Modifier.fillMaxSize());if(wallpaperKey(chosen)==key)Box(Modifier.align(Alignment.TopEnd).padding(10.dp).size(24.dp).background(MaterialTheme.colorScheme.primary,CircleShape),contentAlignment=Alignment.Center){GSymbol(Icons.Outlined.Check,null,Modifier.size(16.dp),tint=MaterialTheme.colorScheme.onPrimary)}}
                    GText(label,Modifier.padding(horizontal=12.dp,vertical=9.dp),size=13,weight=FontWeight.Medium)
                }};if(row.size==1)Spacer(Modifier.weight(1f))
            }}
        }}
        item{GGroup("Эффекты"){Column(Modifier.padding(horizontal=16.dp,vertical=8.dp)){
            Row{GText("Размытие",Modifier.weight(1f));GText(blur.toInt().toString(),size=15,secondary=true)}
            GSlider(blur/30f,{remote.setWallpaperBlur(it*30f,false)},{remote.setWallpaperBlur(remote.wallpaperBlur.value)})
            Row{GText("Затемнение",Modifier.weight(1f));GText("${(dim*100).toInt()} %",size=15,secondary=true)}
            GSlider(dim/.65f,{remote.setWallpaperDim(it*.65f,false)},{remote.setWallpaperDim(remote.wallpaperDim.value)})
        }}}
    }
}

@Composable fun GSlider(value:Float,onChange:(Float)->Unit,onFinished:()->Unit,enabled:Boolean=true){
    val change by rememberUpdatedState(onChange);val finish by rememberUpdatedState(onFinished)
    BoxWithConstraints(Modifier.fillMaxWidth().height(48.dp).semantics{progressBarRangeInfo=ProgressBarRangeInfo(value,0f..1f);setProgress{change(it.coerceIn(0f,1f));finish();true}}){
        val width=with(LocalDensity.current){maxWidth.toPx()};val knob=with(LocalDensity.current){12.dp.toPx()}
        Box(Modifier.fillMaxSize().pointerInput(width,enabled){if(!enabled)return@pointerInput;awaitEachGesture{val down=awaitFirstDown(false);down.consume();change(((down.position.x-knob)/(width-knob*2)).coerceIn(0f,1f));try{while(true){val event=awaitPointerEvent();val p=event.changes.firstOrNull{it.id==down.id}?:break;if(p.isConsumed)break;change(((p.position.x-knob)/(width-knob*2)).coerceIn(0f,1f));p.consume();if(!p.pressed)break}}finally{finish()}}}){
            Box(Modifier.align(Alignment.Center).fillMaxWidth().height(4.dp).background(MaterialTheme.colorScheme.onSurface.copy(alpha=.12f),CircleShape))
            Box(Modifier.align(Alignment.CenterStart).fillMaxWidth(value.coerceIn(0f,1f)).height(4.dp).background(MaterialTheme.colorScheme.primary,CircleShape))
            Box(Modifier.align(Alignment.CenterStart).offset{IntOffset(((width-knob*2)*value).roundToInt(),0)}.size(24.dp).shadow(2.dp,CircleShape).background(Color.White,CircleShape))
        }
    }
}


