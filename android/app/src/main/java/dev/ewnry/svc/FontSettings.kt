package dev.ewnry.svc

import android.graphics.Typeface
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.clickable
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.ui.unit.sp
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

internal object AppFonts { var revision by mutableIntStateOf(0) }
internal val LocalAppFont=staticCompositionLocalOf { InterFont }
private val GoogleSansFont=FontFamily(Font(R.font.svc_google_sans))
internal fun defaultAppFont(design:String)=when(design){"nothing"->NothingGeist;"glassy","hyperos"->InterFont;else->GoogleSansFont}
private fun defaultAppFontName(design:String)=when(design){"nothing"->"Geist";"glassy","hyperos"->"Inter";else->"Google Sans"}
internal fun appFontLabel(store:UiStore):String{
 AppFonts.revision
 val selected=store.preference("appFont","default")
 if(selected.startsWith("user:"))return PersonalLibrary.items(store.appContext,"fonts").firstOrNull{it.id==selected.substringAfter(':')}?.name?:"Inter"
 return when(selected){"default"->defaultAppFontName(store.design);"onest"->"Onest";"system"->"Системный";"serif"->"Serif";"mono"->"Monospace";"custom"->"Свой шрифт";else->"Inter"}
}
@Composable internal fun rememberAppFont(store:UiStore):FontFamily{
 val revision=AppFonts.revision
 return remember(store,revision,store.design){val selected=store.preference("appFont","default");if(selected.startsWith("user:")){runCatching{val item=PersonalLibrary.items(store.appContext,"fonts").first{it.id==selected.substringAfter(':')};userFontFamily(File(store.appContext.filesDir,item.file))}.getOrDefault(InterFont)}else when(selected){
  "default"->defaultAppFont(store.design)
  "onest"->OnestFont
  "system"->FontFamily.SansSerif
  "serif"->FontFamily.Serif
  "mono"->FontFamily.Monospace
  "custom"->runCatching{
   val name=store.preference("appFontFile","")
   require(Regex("font-[a-f0-9-]+[.](ttf|otf)").matches(name))
   userFontFamily(File(store.appContext.filesDir,"fonts/$name"))
  }.getOrDefault(InterFont)
  else->InterFont
 }}
}

@Composable internal fun FontSettings(store:UiStore){
 val scope=rememberCoroutineScope();val revision=AppFonts.revision;val context=store.appContext
 var busy by remember{mutableStateOf(false)};var error by remember{mutableStateOf("")}
 val selected=remember(revision,store.design){store.preference("appFont","default")}
 val imported=remember(revision){PersonalLibrary.items(context,"fonts")}
 fun choose(id:String){store.text("appFont",id);if(store.design=="material")store.text("md3:typography","custom");AppFonts.revision++}
 LaunchedEffect(Unit){
  val old=store.preference("appFontFile","")
  if(Regex("font-[a-f0-9-]+[.](ttf|otf)").matches(old)&&File(context.filesDir,"fonts/$old").isFile&&PersonalLibrary.items(context,"fonts").none{it.file=="fonts/$old"}){
   val file=File(context.filesDir,"fonts/$old");val id=UUID.randomUUID().toString()
   PersonalLibrary.add(context,"fonts",PersonalAsset(id,withContext(Dispatchers.IO){PersonalLibrary.fontName(file,old)},"fonts/$old","font"))
   if(store.preference("appFont","default")=="custom")choose("user:$id")else AppFonts.revision++
  }
 }
 val picker=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->if(uri!=null)scope.launch{
  busy=true;error=""
  try{
   val item=withContext(Dispatchers.IO){
    val temp=PersonalLibrary.copy(context,uri,"fonts",20*1024*1024)
    try{
     val magic=temp.inputStream().use{it.readNBytes(4)}
     val ext=when{magic.contentEquals(byteArrayOf(0,1,0,0))->"ttf";magic.contentEquals("OTTO".toByteArray())->"otf";else->throw IllegalArgumentException("format")}
     Typeface.Builder(temp).build()
     val id=UUID.randomUUID().toString();val target=File(temp.parentFile,"font-$id.$ext")
     val label=PersonalLibrary.fontName(temp,PersonalLibrary.displayName(context,uri))
     check(temp.renameTo(target));PersonalAsset(id,label,"fonts/${target.name}","font").also{try{PersonalLibrary.add(context,"fonts",it)}catch(t:Throwable){target.delete();throw t}}
    }finally{temp.delete()}
   };choose("user:${item.id}")
  }catch(cancel:kotlinx.coroutines.CancellationException){throw cancel}catch(_:Exception){error="Не удалось загрузить шрифт. Выберите корректный TTF или OTF до 20 МБ."}finally{busy=false}
 }}
 Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(12.dp)){
  Panel{
   listOf(Triple("default",defaultAppFontName(store.design)+" · по умолчанию",defaultAppFont(store.design)),Triple("inter","Inter",InterFont),Triple("onest","Onest",OnestFont),Triple("system","Системный",FontFamily.SansSerif),Triple("serif","Serif",FontFamily.Serif),Triple("mono","Monospace",FontFamily.Monospace)).forEachIndexed{i,(id,label,font)->
    if(i>0)Sep();FontLibraryRow(label,font,selected==id,{choose(id)})
   }
  }
  if(imported.isNotEmpty()){
   Txt("Мои шрифты",size=15,bold=true)
   Panel{imported.forEachIndexed{i,item->
    if(i>0)Sep()
    val font=remember(item.file){runCatching{userFontFamily(File(context.filesDir,item.file))}.getOrDefault(InterFont)}
    FontLibraryRow(item.name,font,selected=="user:${item.id}",{choose("user:${item.id}")},{
     if(selected=="user:${item.id}")choose("default")
     PersonalLibrary.remove(context,"fonts",item.id);AppFonts.revision++
    })
   }}
  }
  Action(if(busy)"Загрузка…"else"Добавить свой шрифт",Modifier.fillMaxWidth(),enabled=!busy){picker.launch(arrayOf("*/*"))}
  Txt("Переменный шрифт использует встроенные веса. У файла с одним начертанием жирность формируется Android.",size=13,secondary=true,maxLines=4)
  Panel{Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
   Txt("Предпросмотр",size=22,bold=true);Txt("Съешь ещё этих мягких французских булок",maxLines=3);Txt("The quick brown fox · 0123456789",size=15,maxLines=2)
  }}
  if(error.isNotBlank())Txt(error,color=MaterialTheme.colorScheme.error,maxLines=4)
 }
}

@Composable private fun FontLibraryRow(label:String,font:FontFamily,selected:Boolean,onChoose:()->Unit,onDelete:(()->Unit)?=null){
 androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth().heightIn(min=64.dp).clickable(onClick=onChoose).padding(start=16.dp,end=8.dp),verticalAlignment=androidx.compose.ui.Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
  Column(Modifier.weight(1f).padding(vertical=12.dp)){
   androidx.compose.material3.Text(L10n.text(label),fontFamily=font,fontSize=18.sp,maxLines=2,color=MaterialTheme.colorScheme.onSurface)
   androidx.compose.material3.Text("Aa Бб · 012345",fontFamily=font,fontSize=13.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
  }
  if(selected)VIcon(Icons.Outlined.Check,L10n.text("Выбран"),tint=MaterialTheme.colorScheme.primary)
  if(onDelete!=null)IconButton(onDelete){VIcon(Icons.Outlined.DeleteOutline,L10n.text("Удалить шрифт"))}
 }
}

internal fun androidx.compose.material3.Typography.withAppFont(font:FontFamily)=copy(
 displayLarge=displayLarge.copy(fontFamily=font),displayMedium=displayMedium.copy(fontFamily=font),displaySmall=displaySmall.copy(fontFamily=font),
 headlineLarge=headlineLarge.copy(fontFamily=font),headlineMedium=headlineMedium.copy(fontFamily=font),headlineSmall=headlineSmall.copy(fontFamily=font),
 titleLarge=titleLarge.copy(fontFamily=font),titleMedium=titleMedium.copy(fontFamily=font),titleSmall=titleSmall.copy(fontFamily=font),
 bodyLarge=bodyLarge.copy(fontFamily=font),bodyMedium=bodyMedium.copy(fontFamily=font),bodySmall=bodySmall.copy(fontFamily=font),
 labelLarge=labelLarge.copy(fontFamily=font),labelMedium=labelMedium.copy(fontFamily=font),labelSmall=labelSmall.copy(fontFamily=font)
)
