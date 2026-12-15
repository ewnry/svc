package dev.ewnry.svc

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Constraints
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable fun GlassAppearance(remote:Remote,page:String,onPage:(String)->Unit){
    val design by remote.design.collectAsState();val theme by remote.theme.collectAsState();val preset by remote.liquidStyle.collectAsState()
    val blur by remote.liquidBlur.collectAsState();val tint by remote.liquidTint.collectAsState();val refraction by remote.liquidRefraction.collectAsState()
    val bevel by remote.bevelWidth.collectAsState()
    val transparency by remote.reduceTransparency.collectAsState();val motion by remote.reduceMotion.collectAsState()
    var headerMode by remember{mutableStateOf(serverHeaderMode(remote.store))}
    when(page){
        "Дизайн"->GPage("Дизайн приложения"){
            item{Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(14.dp)){
                DesignPreview(remote,"Material",false,design=="material",Modifier.weight(1f)){remote.setDesign("material")}
                DesignPreview(remote,"Glassy",true,design=="glassy",Modifier.weight(1f)){remote.setDesign("glassy")}
            }}
            item{Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(14.dp)){
                DesignPreview(remote,"Nothing",false,design=="nothing",Modifier.weight(1f)){remote.setDesign("nothing")}
                DesignTile("HyperOS",false,design=="hyperos",Modifier.weight(1f)){remote.setDesign("hyperos")}
            }}
        }
        "Цветовая тема"->GPage("Цветовая тема"){
            item{Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(14.dp)){
                DesignPreview(remote,"Светлая",true,theme=="light",Modifier.weight(1f),previewDark=false){remote.setTheme("light")}
                DesignPreview(remote,"Тёмная",true,theme=="dark",Modifier.weight(1f),previewDark=true){remote.setTheme("dark")}
            }}
            item{Spacer(Modifier.height(28.dp));GGroup(){GRow("Как в системе",icon=Icons.Outlined.Settings,onClick={remote.setTheme("system")},trailing={if(theme=="system")GSymbol(Icons.Outlined.Check,null,tint=MaterialTheme.colorScheme.primary)})}}
        }
        "Шрифт"->GPage("Шрифт"){item{FontSettings(remote.store)}}
        "Скругление"->GlassCornerSettings(remote)
        "Преломление","Материал"->GPage("Материал"){
            item{GGroup("Эффекты"){
                GRow("Преломление краёв",trailing={GSwitch(remote.edgeRefraction.collectAsState().value,remote::setEdgeRefraction)})
                GSeparator()
                val level by remote.optimization.collectAsState()
                GChoice("Оптимизация",listOf("Выключена","Лёгкая","Средняя","Мощная")[level],listOf("0" to "Выключена","1" to "Лёгкая","2" to "Средняя","3" to "Мощная"),level.toString(),onChoose={remote.setOptimization(it.toInt())})
            }}
            item{val level by remote.optimization.collectAsState();GText(when(level){1->"Без отражений и цветных краёв";2->"Облегчённая оптика до 30 кадров/с";3->"Простая линза до 20 кадров/с";else->"Все оптические эффекты"},Modifier.padding(horizontal=16.dp),size=13,secondary=true)}
            item{GGroup("Точная настройка"){Column(Modifier.padding(horizontal=16.dp,vertical=14.dp)){
                Row{GText("Размытие",Modifier.weight(1f));GText("${(GlassMaterials.blurProgress(blur)*100).toInt()} %",size=15,secondary=true)}
                GSlider(GlassMaterials.blurProgress(blur),{remote.setLiquidBlur(GlassMaterials.blurFromProgress(it),false)},{remote.setLiquidBlur(remote.liquidBlur.value)})
                Row{GText("Плотность",Modifier.weight(1f));GText("${(tint*100).toInt()} %",size=15,secondary=true)}
                GSlider(tint/.65f,{remote.setLiquidTint(it*.65f,false)},{remote.setLiquidTint(remote.liquidTint.value)})
                if(remote.edgeRefraction.collectAsState().value){GText("Преломление");GSlider(refraction/30f,{remote.setLiquidRefraction(it*30f,false)},{remote.setLiquidRefraction(remote.liquidRefraction.value)});Row{GText("Ширина края",Modifier.weight(1f));GText(bevel.toInt().toString(),size=15,secondary=true)};GSlider((bevel-1f)/99f,{remote.setBevelWidth(1f+it*99f,false)},{remote.setBevelWidth(remote.bevelWidth.value)})}
            }}}
            item{GText("Готовые материалы",Modifier.padding(start=16.dp),size=15,weight=FontWeight.Medium)}
            items(GlassMaterials.all.size){i->val m=GlassMaterials.all[i];MaterialPreview(remote,m.id,m.title,m.detail,preset==m.id){remote.setLiquidPreset(m.id)}}
        }
        else->GPage("Оформление"){
            item{GGroup{
                GRow("Дизайн приложения",icon=Icons.Outlined.Apps,value=if(design=="glassy")"Glassy"else"Material",onClick={onPage("Дизайн")});GSeparator(50.dp)
                GRow("Цветовая тема",icon=Icons.Outlined.Palette,value=when(theme){"light"->"Светлая";"dark"->"Тёмная";else->"Системная"},onClick={onPage("Цветовая тема")})
            }}
            item{GGroup("Персонализация"){
                GRow("Шрифт",icon=Icons.Outlined.TextFields,value=appFontLabel(remote.store),onClick={onPage("Шрифт")});GSeparator(50.dp)
                GRow("Главный экран",icon=Icons.Outlined.Home,onClick={onPage("Главный экран")});GSeparator(50.dp)
                GChoice("Панель серверов",serverHeaderModes.first{it.first==headerMode}.second,serverHeaderModes,headerMode,{headerMode=it;remote.store.text("glassServerHeader",it)},icon=Icons.Outlined.List);GSeparator(50.dp)
                GRow("Скругление",icon=Icons.Outlined.Tune,onClick={onPage("Скругление")});GSeparator(50.dp)
                GRow("Акцентный цвет",icon=Icons.Outlined.Palette,onClick={onPage("Акцент")});GSeparator(50.dp)
                GRow("Обои",icon=Icons.Outlined.Wallpaper,onClick={onPage("Обои")});GSeparator(50.dp)
                GRow("Материал",icon=Icons.Outlined.Palette,value=GlassMaterials.get(preset).title,onClick={onPage("Материал")})
            }}
            item{GGroup("Доступность"){
                GRow("Меньше прозрачности",trailing={GSwitch(transparency,remote::setReduceTransparency)});GSeparator()
                GRow("Меньше движения",trailing={GSwitch(motion,remote::setReduceMotion)})
            }}
        }
    }
}

@Composable private fun DesignPreview(remote:Remote,title:String,glass:Boolean,selected:Boolean,modifier:Modifier=Modifier,previewDark:Boolean=LocalRpcLook.current.dark,onClick:()->Unit){
    Column(modifier,horizontalAlignment=Alignment.CenterHorizontally){
        Box(Modifier.fillMaxWidth().aspectRatio(.59f).border(if(selected)2.dp else 1.dp,if(selected)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha=.14f),RoundedCornerShape(26.dp)).padding(5.dp).clip(RoundedCornerShape(21.dp))){
            Layout(content={RealAppearancePreview(remote,glass,previewDark,nothing=title=="Nothing")},modifier=Modifier.fillMaxSize()){measurables,constraints->
                val actualWidth=360.dp.roundToPx();val scale=constraints.maxWidth.toFloat()/actualWidth
                val actualHeight=(constraints.maxHeight/scale).toInt()
                val screen=measurables.single().measure(Constraints.fixed(actualWidth,actualHeight))
                layout(constraints.maxWidth,constraints.maxHeight){screen.placeWithLayer(0,0){scaleX=scale;scaleY=scale;transformOrigin=TransformOrigin(0f,0f)}}
            }
            Box(Modifier.matchParentSize().clickable(onClick=onClick))
        }
        GText(title,Modifier.padding(top=12.dp,bottom=10.dp),size=15,weight=FontWeight.Medium)
        Box(Modifier.size(24.dp).border(if(selected)0.dp else 1.5.dp,MaterialTheme.colorScheme.onSurfaceVariant,CircleShape).background(if(selected)MaterialTheme.colorScheme.primary else Color.Transparent,CircleShape).clickable(onClick=onClick),contentAlignment=Alignment.Center){if(selected)GSymbol(Icons.Outlined.Check,null,Modifier.size(15.dp),tint=MaterialTheme.colorScheme.onPrimary)}
    }
}

@Composable private fun RealAppearancePreview(remote:Remote,glass:Boolean,dark:Boolean,nothing:Boolean=false){
    val context=LocalContext.current;val accent by remote.accent.collectAsState();val source=rememberLayerBackdrop()
    val dynamic=if(dark)dynamicDarkColorScheme(context)else dynamicLightColorScheme(context)
    val base=accentPalette(dynamic,accent,dark)
    val colors=if(nothing)nothingColors(dark)else if(!glass)base else base.copy(background=if(dark)Color.Black else Color(0xFFF2F2F7),surface=if(dark)Color(0xFF111114)else Color.White,surfaceContainer=if(dark)Color(0xFF1C1C1E)else Color.White,onSurface=if(dark)Color(0xFFF5F5F7)else Color(0xFF151518),onSurfaceVariant=if(dark)Color(0xFFA6A6AE)else Color(0xFF66666F))
    val look=LocalRpcLook.current.copy(glassy=glass,dark=dark,reduceMotion=true)
    val font=if(glass)rememberAppFont(remote.store)else defaultAppFont(if(nothing)"nothing"else"material")
    val materialUi=MaterialUi.read(remote.store)
    MaterialTheme(colorScheme=colors,typography=Typography().withAppFont(font)){CompositionLocalProvider(LocalRpcLook provides look,LocalBackdrop provides source,LocalLook provides Look(glass=glass,dark=dark,reduced=true,nothing=nothing),LocalAppFont provides font,LocalMaterialUi provides materialUi){
        Box(Modifier.fillMaxSize().background(colors.background)){
            if(glass){
                GlassWallpaper(remote,Modifier.rpcBackdropSource(),notifyReady=false)
                Column(Modifier.fillMaxSize().padding(top=54.dp)){GlassSettings(remote,"",{})}
                Row(Modifier.fillMaxWidth().padding(horizontal=20.dp,vertical=5.dp),verticalAlignment=Alignment.CenterVertically){GIconButton(Icons.Outlined.Computer,"",{});Spacer(Modifier.weight(1f));GIconButton(Icons.Outlined.MoreHoriz,"",{})}
                Box(Modifier.align(Alignment.BottomCenter)){GlassTabBar(4){}}
            }else{
                Column(Modifier.fillMaxSize()){
                    Box(Modifier.weight(1f)){RpcSettings(remote.store,{})}
                    LiquidNavigation(2){}
                }
            }
        }
    }}
}

@Composable private fun MaterialPreview(remote:Remote,id:String,title:String,subtitle:String,selected:Boolean,onSelect:()->Unit){
    val look=LocalRpcLook.current
    val m=GlassMaterials.get(id)
    val sample=look.copy(liquidStyle=m.id,blur=m.blur,tint=m.tint,refraction=m.refraction,bevel=m.bevel)
    val source=rememberLayerBackdrop()
    Column(Modifier.fillMaxWidth().padding(bottom=18.dp)){
        Box(Modifier.fillMaxWidth().height(114.dp).border(if(selected)2.dp else 1.dp,if(selected)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha=.1f),RoundedCornerShape(23.dp)).padding(4.dp).clip(RoundedCornerShape(19.dp))){
            CompositionLocalProvider(LocalRpcLook provides sample,LocalBackdrop provides source){
                Box(Modifier.matchParentSize().rpcBackdropSource()){
                    GlassWallpaper(remote,notifyReady=false)
                    Column(Modifier.fillMaxSize().padding(12.dp),verticalArrangement=Arrangement.SpaceBetween){
                        GText("SVC",size=28,weight=FontWeight.Bold,color=MaterialTheme.colorScheme.onSurface.copy(alpha=.65f))
                        GText("VPN  ·  SVC  ·  VPN",size=20,color=MaterialTheme.colorScheme.onSurface.copy(alpha=.4f))
                        GText("Simple VPN Client",size=15,color=MaterialTheme.colorScheme.onSurface.copy(alpha=.6f))
                    }
                }
                Row(Modifier.align(Alignment.Center).padding(horizontal=16.dp).fillMaxWidth().rpcChrome(RoundedCornerShape(24.dp)).padding(horizontal=16.dp,vertical=10.dp),verticalAlignment=Alignment.CenterVertically){
                    GSymbol(Icons.Outlined.Public,null,tint=MaterialTheme.colorScheme.primary);Spacer(Modifier.width(12.dp));GText("Подключено",Modifier.weight(1f),weight=FontWeight.Medium);GSwitch(true,{},enabled=false)
                }
            }
            Box(Modifier.matchParentSize().clickable(onClick=onSelect))
        }
        Row(Modifier.fillMaxWidth().clickable(onClick=onSelect).padding(start=5.dp,top=10.dp),verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){GText(title,size=17,weight=FontWeight.Medium);GText(subtitle,size=13,secondary=true)};if(selected)GSymbol(Icons.Outlined.Check,null,tint=MaterialTheme.colorScheme.primary)}
    }
}


