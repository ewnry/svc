package dev.ewnry.svc

import android.app.Instrumentation
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.unit.sp
import java.io.File

// Run only against the separate dev.ewnry.svc.materialaudit application ID.
class MaterialElementsRunner:Instrumentation(){
 override fun onCreate(arguments:Bundle?){super.onCreate(arguments);start()}
 override fun onStart(){
  val out=Bundle();var activity:MainActivity?=null
  try{
   check(targetContext.packageName=="dev.ewnry.svc.materialaudit")
   val store=UiStore(targetContext,false)
   fun set(key:String,value:String)=store.text("md3:$key",value)
   runOnMainSync{
    store.text("design","material");store.text("theme","light")
    set("navigation","invalid");check(MaterialUi.read(store).navigation=="pill")
    set("navigation","compact");set("rows","standard");set("cards","filled");set("header","standard");set("typography","standard");set("choices","dropdown")
   }
   check(MaterialUi.read(UiStore(targetContext,false)).navigation=="compact")
   val a=startActivitySync(Intent(targetContext,MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as MainActivity;activity=a
   var observed=MaterialUi()
   val showAppearance=mutableStateOf(false)
   runOnMainSync{a.setContent{AppDesign(store){
    observed=LocalMaterialUi.current
    Column(Modifier.fillMaxSize().statusBarsPadding()){
     PageHeader(if(showAppearance.value)"Оформление"else"Элементы Material 3")
     Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp)){if(showAppearance.value)MaterialAppearanceSettings(store,{})else MaterialElementSettings(store)}
    }
   }}}
   waitForIdleSync();Thread.sleep(1200)
   check(observed.navigation=="compact"&&observed.rows=="standard")
   fun screenshot(name:String){uiAutomation.takeScreenshot()?.let{b->File(targetContext.filesDir,name).outputStream().use{b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};b.recycle()}}
   screenshot("md3-standard.png")
   runOnMainSync{showAppearance.value=true};waitForIdleSync();Thread.sleep(500);screenshot("md3-appearance-light.png")
   runOnMainSync{showAppearance.value=false}
   runOnMainSync{set("navigation","pill");set("rows","grouped");set("cards","rounded");set("fields","filled");set("buttons","tonal");set("header","large");set("typography","custom");store.text("theme","dark")}
   waitForIdleSync();Thread.sleep(1200)
   check(observed.navigation=="pill"&&observed.rows=="grouped")
   screenshot("md3-modern.png")
   runOnMainSync{showAppearance.value=true};waitForIdleSync();Thread.sleep(500);screenshot("md3-appearance-dark.png")
   runOnMainSync{showAppearance.value=false}
   // Every selectable container and native navigation must render in the same theme.
   for(card in listOf("filled","outlined","elevated","rounded")){
    runOnMainSync{set("cards",card);set("navigation","standard")};waitForIdleSync();Thread.sleep(100)
    check(observed.cards==card&&observed.navigation=="standard")
   }
   val builtinFaces=listOf(
    Triple(R.font.inter_w100,100,0),
    Triple(R.font.inter_w200,200,0),
    Triple(R.font.inter_w300,300,0),
    Triple(R.font.inter_w400,400,0),
    Triple(R.font.inter_w500,500,0),
    Triple(R.font.inter_w600,600,0),
    Triple(R.font.inter_w700,700,0),
    Triple(R.font.inter_w800,800,0),
    Triple(R.font.inter_w900,900,0),
    Triple(R.font.inter_i100,100,1),
    Triple(R.font.inter_i200,200,1),
    Triple(R.font.inter_i300,300,1),
    Triple(R.font.inter_i400,400,1),
    Triple(R.font.inter_i500,500,1),
    Triple(R.font.inter_i600,600,1),
    Triple(R.font.inter_i700,700,1),
    Triple(R.font.inter_i800,800,1),
    Triple(R.font.inter_i900,900,1),
    Triple(R.font.onest_w100,100,0),
    Triple(R.font.onest_w200,200,0),
    Triple(R.font.onest_w300,300,0),
    Triple(R.font.onest_w400,400,0),
    Triple(R.font.onest_w500,500,0),
    Triple(R.font.onest_w600,600,0),
    Triple(R.font.onest_w700,700,0),
    Triple(R.font.onest_w800,800,0),
    Triple(R.font.onest_w900,900,0),
   )
   builtinFaces.forEach{(resource,weight,slant)->
    val face=android.graphics.fonts.Font.Builder(targetContext.resources,resource).build()
    check(face.style.weight==weight&&face.style.slant==slant){"Incorrect bundled font face: $resource"}
   }
   val fontFile=File(targetContext.cacheDir,"audit-variable.ttf")
   targetContext.resources.openRawResource(R.font.onest).use{input->fontFile.outputStream().use{input.copyTo(it)}}
   val range=variableWeightRange(fontFile);check(range!=null&&range.start<=400f&&range.endInclusive>=700f)
   val userFamily=userFontFamily(fontFile)
   var normalWidth=0f;var boldWidth=0f
   val screen=mutableStateOf("servers");val previewState=mutableStateOf("disconnected")
   runOnMainSync{
    store.text("theme","light");set("navigation","compact");set("typography","standard")
    store.addSubscription("Демо")
    store.updateMetadata(Subscription("Демо",System.currentTimeMillis()+12L*86400000,12_000_000_000,100_000_000_000))
    demoServers.clear();demoServers.addAll((0..17).map{index->Server("audit$index","${listOf("Нидерланды · Амстердам","Германия · Франкфурт","Финляндия · Хельсинки")[index%3]} ${index+1}",listOf("nl","de","fi")[index%3],"Демо","VLESS · REALITY",42+index)})
    store.text("server","audit0");store.text("collection","all")
    a.setContent{AppDesign(store){
     val scope=rememberCoroutineScope();val runtime=remember{VpnRuntime(scope,targetContext,store)}
     val resolver=LocalFontFamilyResolver.current
     val regular=resolver.resolve(userFamily,fontWeight=FontWeight.Normal).value as android.graphics.Typeface
     val bold=resolver.resolve(userFamily,fontWeight=FontWeight.Bold).value as android.graphics.Typeface
     normalWidth=android.graphics.Paint().apply{typeface=regular;textSize=48f}.measureText("Hamburgefonts 0123456789")
     boldWidth=android.graphics.Paint().apply{typeface=bold;textSize=48f}.measureText("Hamburgefonts 0123456789")
     CompositionLocalProvider(LocalVpnRuntime provides runtime,LocalHomePreview provides true,LocalHomePreviewState provides previewState.value,LocalHomePresentation provides HomePresentation("orbit","circle","bottom")){
      Column(Modifier.fillMaxSize().statusBarsPadding()){
       Box(Modifier.weight(1f)){
        if(screen.value=="servers")ServerHub(store,{})else if(screen.value=="font"){
         Column(Modifier.padding(24.dp)){
          androidx.compose.material3.Text("Regular 400 · Пример текста",fontFamily=userFamily,fontWeight=FontWeight.Normal,fontSize=24.sp)
          androidx.compose.material3.Text("Bold 700 · Пример текста",fontFamily=userFamily,fontWeight=FontWeight.Bold,fontSize=24.sp)
          androidx.compose.material3.Text("Inter Regular 400",fontFamily=InterFont,fontWeight=FontWeight.Normal,fontSize=24.sp)
          androidx.compose.material3.Text("Inter Bold 700",fontFamily=InterFont,fontWeight=FontWeight.Bold,fontSize=24.sp)
          androidx.compose.material3.Text("Inter Italic 400",fontFamily=InterFont,fontStyle=FontStyle.Italic,fontSize=24.sp)
          androidx.compose.material3.Text("Inter Bold Italic 700",fontFamily=InterFont,fontWeight=FontWeight.Bold,fontStyle=FontStyle.Italic,fontSize=24.sp)
         }
        }else ConnectionScreen(store,{},{},{})
       }
       StandardMaterialNavigation(if(screen.value=="servers")1 else 0,{})
      }
     }
    }}
   }
   waitForIdleSync();Thread.sleep(700);check(kotlin.math.abs(normalWidth-boldWidth)>.1f)
   screenshot("md3-native-servers.png")
   runOnMainSync{screen.value="home"};waitForIdleSync();Thread.sleep(400);screenshot("md3-orbit-idle.png")
   runOnMainSync{previewState.value="connecting"};Thread.sleep(700);screenshot("md3-orbit-connecting.png")
   runOnMainSync{screen.value="font"};waitForIdleSync();Thread.sleep(300);screenshot("variable-font-weights.png")
   fontFile.delete()
   out.putString("result","PASS: MD3 elements, native server list/home/ring previews, 27 explicit bundled font weights/styles, variable axis and distinct 400/700 glyph metrics")
   finish(-1,out)
  }catch(t:Throwable){out.putString("error",t.toString());finish(0,out)}
  finally{activity?.let{a->runOnMainSync{a.finish()}}}
 }
}
