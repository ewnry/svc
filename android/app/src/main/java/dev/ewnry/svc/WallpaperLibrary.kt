package dev.ewnry.svc

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.media.MediaMetadataRetriever
import android.net.Uri
import java.io.File
import java.util.UUID

internal object WallpaperLibrary{
 fun import(context:Context,uri:Uri):PersonalAsset{
  val temp=PersonalLibrary.copy(context,uri,"wallpapers",100*1024*1024)
  var result:File?=null
  try{
   val mime=context.contentResolver.getType(uri).orEmpty()
   val header=temp.inputStream().use{it.readNBytes(12)}
   val gif=header.take(3).toByteArray().contentEquals("GIF".toByteArray())
   var kind=if(gif)"gif"else"image"
   var poster:Bitmap?=null
   if(mime.startsWith("video/")||header.size>=8&&String(header,4,4)=="ftyp"){
    val retriever=MediaMetadataRetriever()
    try{retriever.setDataSource(temp.path);require((retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()?:0)>0);poster=retriever.getScaledFrameAtTime(0,MediaMetadataRetriever.OPTION_CLOSEST,720,1280);requireNotNull(poster);kind="video"}finally{retriever.release()}
   }else{
    poster=ImageDecoder.decodeBitmap(ImageDecoder.createSource(temp)){decoder,info,_->
     val ratio=minOf(1f,2048f/maxOf(info.size.width,info.size.height));decoder.setTargetSize((info.size.width*ratio).toInt().coerceAtLeast(1),(info.size.height*ratio).toInt().coerceAtLeast(1));decoder.allocator=ImageDecoder.ALLOCATOR_SOFTWARE
    }
   }
   val id=UUID.randomUUID().toString();val target=File(temp.parentFile,"wall-$id.${if(kind=="image")"jpg"else if(kind=="gif")"gif"else"video"}");result=target
   if(kind=="image"){target.outputStream().use{check(poster!!.compress(Bitmap.CompressFormat.JPEG,92,it))}}else check(temp.renameTo(target))
   val thumb=File(temp.parentFile,"wall-$id.jpg")
   if(kind!="image")thumb.outputStream().use{check(poster!!.compress(Bitmap.CompressFormat.JPEG,85,it))}
   poster?.recycle()
   return PersonalAsset(id,PersonalLibrary.displayName(context,uri).substringBeforeLast('.'),"wallpapers/${target.name}",kind).also{PersonalLibrary.add(context,"wallpapers",it)}
  }catch(t:Throwable){result?.delete();throw t}finally{temp.delete()}
 }
 fun poster(context:Context,item:PersonalAsset)=if(item.kind=="image")File(context.filesDir,item.file)else File(context.filesDir,"wallpapers/wall-${item.id}.jpg")
 fun remove(context:Context,item:PersonalAsset){PersonalLibrary.remove(context,"wallpapers",item.id);File(context.filesDir,"wallpapers/wall-${item.id}.jpg").delete()}
}
