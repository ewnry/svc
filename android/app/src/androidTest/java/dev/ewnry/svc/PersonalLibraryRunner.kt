package dev.ewnry.svc

import android.app.Instrumentation
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.core.content.FileProvider
import java.io.File

class PersonalLibraryRunner:Instrumentation(){
 override fun onCreate(arguments:Bundle?){super.onCreate(arguments);start()}
 override fun onStart(){
  val out=Bundle();var activity:MainActivity?=null
  try{
   check(targetContext.packageName=="dev.ewnry.svc.materialaudit")
   val context=targetContext;PersonalLibrary.save(context,"wallpapers",emptyList());PersonalLibrary.save(context,"fonts",emptyList());val dir=File(context.cacheDir,"updates").apply{mkdirs()}
   val items=listOf("library-test.png","library-test.gif","library-test.mp4").map{name->
    val f=File(dir,name);this.context.assets.open(name).use{input->f.outputStream().use{input.copyTo(it)}}
    WallpaperLibrary.import(context,FileProvider.getUriForFile(context,"${context.packageName}.updates",f))
   }
   check(items.map{it.kind}==listOf("image","gif","video"))
   check(PersonalLibrary.items(context,"wallpapers").size==3)
   items.forEach{check(WallpaperLibrary.poster(context,it).isFile)}
   val fonts=File(context.filesDir,"fonts").apply{mkdirs()}
   val importedFonts=(1..2).map{index->
    val id=java.util.UUID.randomUUID().toString();val f=File(fonts,"font-$id.ttf")
    context.resources.openRawResource(if(index==1)R.font.inter else R.font.onest).use{input->f.outputStream().use{input.copyTo(it)}}
    PersonalAsset(id,PersonalLibrary.fontName(f,"fallback.ttf"),"fonts/${f.name}","font").also{PersonalLibrary.add(context,"fonts",it)}
   }
   check(importedFonts[0].name.contains("Inter")&&importedFonts[1].name.contains("Onest"))
   check(PersonalLibrary.items(context,"fonts").size==2)
   val store=UiStore(context,false);store.text("design","glassy");store.text("appFont","user:${importedFonts[0].id}");AppFonts.revision++
   check(appFontLabel(store).contains("Inter"))
   val a=startActivitySync(Intent(context,MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as MainActivity;activity=a
   val screen=mutableStateOf("fonts");var remote:Remote?=null
   runOnMainSync{a.setContent{AppDesign(store){remote=LocalVpnRemote.current
    Column(Modifier.fillMaxSize().statusBarsPadding()){
     when(screen.value){
      "fonts"->FontSettings(store)
      "gallery"->GlassWallpaperSettings(remote!!)
      else->AnimatedWallpaper(items.first{it.kind==screen.value},true)
     }
    }
   }}}
   fun capture(name:String){uiAutomation.takeScreenshot()?.let{b->File(context.filesDir,name).outputStream().use{b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};b.recycle()}}
   waitForIdleSync();Thread.sleep(500);capture("personal-fonts.png")
   runOnMainSync{screen.value="gallery"};waitForIdleSync();Thread.sleep(500);capture("personal-wallpapers.png")
   for(kind in listOf("gif","video")){
    runOnMainSync{screen.value=kind};Thread.sleep(300);capture("$kind-a.png")
    val first=android.graphics.BitmapFactory.decodeFile(File(context.filesDir,"$kind-a.png").path)
    var changed=false
    for(pause in listOf(137L,211L,89L,307L,163L)){
     Thread.sleep(pause);capture("$kind-b.png")
     val second=android.graphics.BitmapFactory.decodeFile(File(context.filesDir,"$kind-b.png").path)
     if(!first.sameAs(second))changed=true
     second.recycle()
    }
    check(changed){"No animated frames for $kind"};first.recycle()

   }
   runOnMainSync{screen.value="fonts"};waitForIdleSync()
   PersonalLibrary.remove(context,"fonts",importedFonts[0].id);check(PersonalLibrary.items(context,"fonts").size==1)
   WallpaperLibrary.remove(context,items[1]);check(PersonalLibrary.items(context,"wallpapers").size==2);check(!File(context.filesDir,items[1].file).exists())
   out.putString("result","PASS: 3 wallpaper formats retained, GIF/video rendered, font names/collection persisted, individual deletion")
   finish(-1,out)
  }catch(t:Throwable){out.putString("error",t.toString());finish(0,out)}
  finally{activity?.let{a->runOnMainSync{a.finish()}}}
 }
}
