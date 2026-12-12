package dev.ewnry.svc

import android.graphics.BitmapFactory
import android.os.Build
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.kyant.backdrop.backdrops.*
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.drawPlainBackdrop
import com.kyant.backdrop.effects.*
import com.kyant.backdrop.shadow.Shadow
import kotlinx.coroutines.flow.MutableStateFlow

data class RpcLook(val glassy:Boolean=false,val dark:Boolean=false,val reduceTransparency:Boolean=false,val reduceMotion:Boolean=false,val customAccent:Boolean=false,val liquidStyle:String="blur",val blur:Float=20f,val tint:Float=.32f,val refraction:Float=16f,val roundness:Float=1f,val edgeRefraction:Boolean=true,val optimization:Int=0,val bevel:Float=18f)
val LocalRpcLook=staticCompositionLocalOf{RpcLook()}
val LocalBackdrop=LocalSource
val LocalVpnRemote=staticCompositionLocalOf<Remote?>{null}
val LocalGError=staticCompositionLocalOf<(String)->Unit>{{}}

class Remote(val store:UiStore){
 val bevelWidth=MutableStateFlow(store.floatPreference("glassBevel",GlassMaterials.get(store.liquid).bevel))
 fun setBevelWidth(value:Float,persist:Boolean=true){val v=value.coerceIn(1f,100f);bevelWidth.value=v;if(persist)store.number("glassBevel",v)}
 val optimization=MutableStateFlow(store.preference("glassOptimization","2").toIntOrNull()?.coerceIn(0,3)?:2)
 fun setOptimization(level:Int){val v=level.coerceIn(0,3);store.text("glassOptimization",v.toString());optimization.value=v}
 val edgeRefraction=MutableStateFlow(store.preference("edgeRefraction","true").toBoolean())
 fun setEdgeRefraction(value:Boolean){store.text("edgeRefraction",value.toString());edgeRefraction.value=value}
 val roundness=MutableStateFlow(store.floatPreference("glassRoundness",1f).takeIf{it.isFinite()}?.coerceIn(.28f,1f)?:1f)
 fun storeProduct()=store.product
 fun setRoundness(value:Float,persist:Boolean=true){val valid=value.takeIf{it.isFinite()}?.coerceIn(.28f,1f)?:1f;roundness.value=valid;if(persist)store.number("glassRoundness",valid)}
 val design=MutableStateFlow(store.design);val theme=MutableStateFlow(store.theme);val liquidStyle=MutableStateFlow(store.liquid.lowercase());val liquidBlur=MutableStateFlow(store.blur);val liquidTint=MutableStateFlow(store.floatPreference("tint",GlassMaterials.get(store.liquid).tint));val liquidRefraction=MutableStateFlow(store.refraction);val reduceTransparency=MutableStateFlow(store.preference("transparency","false").toBoolean());val reduceMotion=MutableStateFlow(store.reduceMotion);val accent=MutableStateFlow(store.accent)
 val wallpaper=MutableStateFlow(store.preference("wallpaper","sky"));val wallpaperBlur=MutableStateFlow(store.floatPreference("wallpaperBlur",0f));val wallpaperDim=MutableStateFlow(store.floatPreference("wallpaperDim",.16f))
 init{liquidTint.value=store.floatPreference("tint",GlassMaterials.get(store.liquid).tint);reduceTransparency.value=store.preference("transparency","false").toBoolean()}
 fun setWallpaper(v:String){store.text("wallpaper",v);wallpaper.value=v}
 fun setWallpaperBlur(v:Float,persist:Boolean=true){store.number("wallpaperBlur",v);wallpaperBlur.value=v}
 fun setWallpaperDim(v:Float,persist:Boolean=true){store.number("wallpaperDim",v);wallpaperDim.value=v}
 fun setAccent(v:String){store.text("accent",v);accent.value=v}
 fun sync(){design.value=store.design;theme.value=store.theme;liquidStyle.value=store.liquid.lowercase();liquidBlur.value=store.blur;liquidRefraction.value=store.refraction;reduceMotion.value=store.reduceMotion;accent.value=store.accent}
 fun setDesign(v:String){store.text("design",v);design.value=v}
 fun setTheme(v:String){store.text("theme",v);theme.value=v}
 fun setLiquidPreset(v:String){val p=GlassMaterials.get(v);store.text("liquid",p.id.replaceFirstChar{it.uppercase()});liquidStyle.value=p.id;setLiquidBlur(p.blur);setLiquidTint(p.tint);setLiquidRefraction(p.refraction);setBevelWidth(p.bevel)}
 fun setLiquidBlur(v:Float,persist:Boolean=true){store.number("blur",v);liquidBlur.value=v}
 fun setLiquidTint(v:Float,persist:Boolean=true){store.number("tint",v);liquidTint.value=v}
 fun setLiquidRefraction(v:Float,persist:Boolean=true){store.number("refraction",v);liquidRefraction.value=v}
 fun setReduceTransparency(v:Boolean){store.text("transparency",v.toString());reduceTransparency.value=v}
 fun setReduceMotion(v:Boolean){store.toggle("motion",v);reduceMotion.value=v}
}

@Composable fun RpcNativeScope(store:UiStore,content:@Composable ()->Unit){
 val remote=remember(store){Remote(store)};SideEffect{remote.sync()}
 val look=LocalLook.current;val source=LocalSource.current!!
 val wallpaper by remote.wallpaper.collectAsState();val wallpaperBlur by remote.wallpaperBlur.collectAsState();val wallpaperDim by remote.wallpaperDim.collectAsState();val loaded by WallpaperRenderGeneration.value.collectAsState()
 val wallpaperKind=remember(wallpaper){if(wallpaper.startsWith("library:"))PersonalLibrary.items(store.appContext,"wallpapers").firstOrNull{it.id==wallpaper.substringAfter(':')}?.kind else null}
 val movingWallpaper=look.glass&&!look.reduced&&wallpaperKind in listOf("video","gif")
 val cache=rememberGlassRenderCache(source,store.blur,listOf(wallpaper,wallpaperBlur,wallpaperDim,look.dark,loaded,movingWallpaper),look.glass&&!movingWallpaper);val modal=remember{RpcModalState()};val overlay=remember{RpcOverlay()}
 val nativeLook=RpcLook(look.glass,look.dark,remote.reduceTransparency.collectAsState().value,look.reduced,store.accent!="system",look.material.lowercase(),look.blur,remote.liquidTint.collectAsState().value,look.refraction,remote.roundness.collectAsState().value,remote.edgeRefraction.collectAsState().value,remote.optimization.collectAsState().value,remote.bevelWidth.collectAsState().value)
 val scene=rememberLayerBackdrop()
 CompositionLocalProvider(LocalRpcLook provides nativeLook,LocalGlassRenderCache provides cache,LocalRpcModal provides modal,LocalRpcOverlay provides overlay,LocalModalBackdrop provides scene,LocalVpnRemote provides remote){
  Box(Modifier.fillMaxSize()){
   Box(Modifier.fillMaxSize().then(if(modal.open||overlay.open)Modifier.layerBackdrop(scene)else Modifier)){content()}
   CompositionLocalProvider(LocalSource provides scene,LocalGlassRenderCache provides null){RpcModalHost(modal);GlassMenuHost(overlay)}
  }
 }
}

@Composable fun Modifier.rpcBackdropSource(enabled:Boolean=true):Modifier{
 val source=LocalBackdrop.current;val cache=LocalGlassRenderCache.current;return if(enabled&&LocalRpcLook.current.glassy&&source!=null){if(cache!=null&&source===cache.original)this.layerBackdrop(cache.filtered).layerBackdrop(source)else this.layerBackdrop(source)}else this
}

@Composable fun Modifier.rpcChrome(shape:Shape,clear:Boolean=false,refract:Boolean=true,backdrop:com.kyant.backdrop.Backdrop?=null):Modifier{
 val outline=glassShape(shape)

 val look=LocalRpcLook.current;val colors=MaterialTheme.colorScheme;val source=backdrop?:LocalBackdrop.current
 if(!look.glassy||look.reduceTransparency||source==null)return background(colors.surfaceContainerHigh,outline)
 val cache=LocalGlassRenderCache.current?.takeIf{it.original===source}
 if(!refract||!look.edgeRefraction){
  val surface=remember(look,colors,source,outline,cache){Modifier.drawPlainBackdrop(cache?.filtered?:source,{outline},effects={if(cache==null){vibrancy();blur(look.blur.dp.toPx())}},onDrawSurface={drawRect((if(look.dark)Color(0xFF24242A)else Color.White).copy(alpha=look.tint))}).border(.5.dp,colors.onSurface.copy(alpha=.12f),outline)}
  return then(surface)
 }
 val opticalSource=remember(source,cache,outline,look.optimization){if(cache!=null&&look.optimization==0)GlassOptics(cache.filtered,source,outline)else cache?.filtered?:source}
 val chrome=remember(look,colors,source,outline,cache,refract,opticalSource){
  val tint=(if(look.dark)Color(0xFF24242A)else Color.White).copy(alpha=look.tint)
  Modifier.drawBackdrop(opticalSource,{outline},resolutionScale=when(look.optimization){2->.75f;3->.5f;else->1f},
   effects={if(cache==null){vibrancy();blur(look.blur.dp.toPx())};if(refract&&Build.VERSION.SDK_INT>=33)svcLiquidLens(look.bevel.dp.toPx(),look.refraction.dp.toPx(),depthEffect=true,chromaticAberration=true,material=GlassMaterials.get(look.liquidStyle),optimization=look.optimization)},
   highlight=if(look.optimization>0)null else ({com.kyant.backdrop.highlight.Highlight.Default.copy(width=.65.dp,alpha=if(look.dark).36f else .55f)}),
   shadow=if(look.optimization>=2)null else ({Shadow(radius=10.dp,color=Color.Black.copy(alpha=if(look.dark).16f else .08f))}),
   onDrawSurface={drawRect(tint)})
 }

 return then(chrome)
}



@Composable fun GPage(title:String,content:LazyListScope.()->Unit){
 Box(Modifier.fillMaxSize(),contentAlignment=Alignment.TopCenter){LazyColumn(Modifier.widthIn(max=760.dp).fillMaxHeight(),contentPadding=PaddingValues(start=20.dp,end=20.dp,bottom=24.dp+LocalFloatingDockInset.current)){item{GText(title,Modifier.padding(top=8.dp,bottom=14.dp),size=34,weight=FontWeight.Bold)};content()}}
}

@Composable fun GlassSettings(remote:Remote,page:String,onPage:(String)->Unit){
 val s=remote.store
 GPage("Настройки"){
  item{GGroup{GRow("Оформление",icon=Icons.Outlined.Palette,value=if(s.design=="glassy")"Glassy"else "Material",onClick={onPage("appearance")})}}
  item{GGroup("Подключение"){GRow("Режим подключения",icon=Icons.Outlined.PowerSettingsNew,value=s.backend,onClick={onPage("connection")});GSeparator(58.dp);GRow("Маршрутизация",icon=Icons.Outlined.AltRoute,value=s.mode,onClick={onPage("tunnel")});GSeparator(58.dp);GRow("DNS",icon=Icons.Outlined.Language,onClick={onPage("dns")});GSeparator(58.dp);GRow("Раздача VPN",icon=Icons.Outlined.WifiTethering,onClick={onPage("lan-sharing")})}}
  item{GGroup("Правила"){GRow("Исключения и блокировка",icon=Icons.Outlined.Block,onClick={onPage("rules")})}}
  item{Spacer(Modifier.height(20.dp));GGroup{ExpertModeToggle(s);if(s.expert){GSeparator(16.dp);GRow("Открыть подробные настройки",icon=Icons.Outlined.Tune,onClick={onPage("advanced")})}}}
  item{GGroup("Подписки"){GRow("Спуфер",icon=Icons.Outlined.PhoneAndroid,onClick={onPage("spoofer")});GSeparator(58.dp);GRow("Проверка серверов",icon=Icons.Outlined.NetworkCheck,onClick={onPage("probe")})}}
  item{GGroup("Интерфейс"){LanguageChoiceRow()}}
  item{GGroup("Приложение"){GRow("Обновления",icon=Icons.Outlined.Refresh,onClick={onPage("updates")});GSeparator(58.dp);GRow("Шторка и уведомления",icon=Icons.Outlined.Notifications,onClick={onPage("controls")});GSeparator(58.dp);GRow("Диагностика",icon=Icons.Outlined.NetworkCheck,onClick={onPage("diagnostics")});GSeparator(58.dp);GRow("О приложении",icon=Icons.Outlined.Info,onClick={onPage("about")})}}

 }
}

@Composable fun GlassTabBar(selected:Int,onSelect:(Int)->Unit){LiquidNavigation(2){onSelect(it)}}
@Composable fun RpcDock(selected:Int,onSelect:(Int)->Unit){BottomNav(2){onSelect(it)}}
@Composable fun SettingsPanel(remote:Remote){CompositionLocalProvider(LocalLook provides LocalLook.current.copy(glass=false)){RpcSettings(remote.store,{})}}
