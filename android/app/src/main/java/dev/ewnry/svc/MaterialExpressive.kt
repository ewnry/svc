package dev.ewnry.svc

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import kotlin.math.*

private class ExpressiveShape(val depth:Float,val state:Float,val rotation:Float=0f):Shape{
 override fun createOutline(size:Size,layoutDirection:LayoutDirection,density:Density):Outline{
  val path=Path();val r=size.minDimension/2
  repeat(120){i->val a=i*2*PI/120;val wave=cos(a*4)*(1f-state.coerceIn(0f,1f))+cos(a*8)*state.coerceIn(0f,1f);val d=r*(1-depth+depth*wave);val theta=a+rotation;val x=(size.width/2+d*cos(theta)).toFloat();val y=(size.height/2+d*sin(theta)).toFloat();if(i==0)path.moveTo(x,y)else path.lineTo(x,y)}
  path.close();return Outline.Generic(path)
 }
}

@Composable internal fun ExpressiveHome(store:UiStore,tunnel:()->Unit,connect:()->Unit,servers:()->Unit,add:(()->Unit)?){
 val c=MaterialTheme.colorScheme;val runtime=LocalVpnRuntime.current;val preview=LocalHomePreview.current
 val state=if(preview)LocalHomePreviewState.current else runtime.state
 val active=state=="connected";val busy=state=="connecting"||state=="stopping";val reduced=LocalLook.current.reduced
 val motion:FiniteAnimationSpec<Float> = if(reduced)snap()else spring(.82f,380f)
 val depth by animateFloatAsState(if(active)0f else if(busy).12f else .075f,motion,label="Power morph")
 val wave by animateFloatAsState(if(busy)1f else 0f,motion,label="Power lobes")
 val rotation=if((active||busy)&&!reduced&&!preview){val transition=rememberInfiniteTransition(label="Halo");transition.animateFloat(0f,(2*PI).toFloat(),infiniteRepeatable(tween(if(busy)3000 else 24000,easing=LinearEasing)),label="Halo rotation").value}else 0f
 val ink by animateColorAsState(if(active)c.onPrimary else if(busy)c.onTertiary else c.onPrimaryContainer,label="Power ink")
 val fill by animateColorAsState(if(active)c.primary else if(busy)c.tertiary else c.primaryContainer,label="Power fill")
 val rates by VpnStatus.rates.collectAsState();val latency by VpnStatus.latency.collectAsState()
 val selected=if(preview)Server("preview","Амстердам","nl","Подписка","VLESS · REALITY",42)else demoServers.firstOrNull{it.id==store.selected}
 fun mb(value:Long?)=if(!active)"0"else value?.let{String.format(java.util.Locale.ROOT,"%.1f",it*8/1_000_000.0)}?:"—"
 Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal=16.dp).padding(bottom=16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
  Row(Modifier.fillMaxWidth().heightIn(min=60.dp),verticalAlignment=Alignment.CenterVertically){Box(Modifier.weight(1f)){ProductSwitcher(store,size=28)};IconButton(tunnel){Icon(Icons.Outlined.AltRoute,L10n.text("Маршрутизация"))};if(add!=null)FilledTonalIconButton(add){Icon(Icons.Outlined.Add,L10n.text("Добавить подписку"))}}
  BoxWithConstraints(Modifier.fillMaxWidth(),contentAlignment=Alignment.Center){
   val diameter=minOf(maxWidth,258.dp)
   Box(Modifier.size(diameter).background(if(active)c.primaryContainer else if(busy)c.tertiaryContainer else c.surfaceContainer,ExpressiveShape(if(active).055f else depth,wave,rotation)))
   val shape=ExpressiveShape(depth,wave)
   Column(Modifier.size(diameter*.77f).clip(shape).background(fill).clickable(enabled=state!="stopping",role=Role.Button,onClick=connect),verticalArrangement=Arrangement.Center,horizontalAlignment=Alignment.CenterHorizontally){
    Icon(if(active)Icons.Outlined.Lock else if(busy)Icons.Outlined.Close else Icons.Outlined.PowerSettingsNew,null,Modifier.size(50.dp),ink)
    LocalizedText(if(active)"Отключить"else if(busy)"Отмена"else"Подключить",style=MaterialTheme.typography.titleMedium,color=ink)
   }
  }
  Column(Modifier.fillMaxWidth(),horizontalAlignment=Alignment.CenterHorizontally){
   Text(if(active)runtime.elapsed.removePrefix("00:") else "00:00",style=MaterialTheme.typography.displayMedium,fontWeight=FontWeight.ExtraBold)
   LocalizedText(if(active)"Подключено"else if(busy)runtime.stage else "Не подключено",style=MaterialTheme.typography.bodyMedium,color=c.onSurfaceVariant)
  }
  if(store.product=="SDP")DpiSelectedStrategy(store,servers)else{
   Surface(onClick=servers,shape=RoundedCornerShape(25.dp),color=c.surfaceContainer){
    ListItem(headlineContent={LocalizedText(selected?.name?:"Выбрать сервер",maxLines=2)},supportingContent=selected?.let{{LocalizedText(it.protocol)}},leadingContent={selected?.let{Flag(it.flag)}?:Icon(Icons.Outlined.Public,null)},trailingContent={Icon(Icons.Outlined.ChevronRight,null)},colors=ListItemDefaults.colors(containerColor=Color.Transparent))
   }
   Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
    ExpressiveMetric(Icons.Outlined.Speed,(latency?.takeIf{active&&it>=0}?:selected?.let{runtime.pings[it.id]})?.toString()?:"—","Пинг, мс",c.surfaceContainerHigh,c.onSurface,Modifier.weight(1f))
    ExpressiveMetric(Icons.Outlined.ArrowDownward,mb(rates?.first),"Мбит/с",c.secondaryContainer,c.onSecondaryContainer,Modifier.weight(1f),RoundedCornerShape(topStart=34.dp,topEnd=34.dp,bottomStart=16.dp,bottomEnd=16.dp))
    ExpressiveMetric(Icons.Outlined.ArrowUpward,mb(rates?.second),"Мбит/с",c.tertiaryContainer,c.onTertiaryContainer,Modifier.weight(1f))
   }
   HomeProxyConnections(store)
  }
 }
}

@Composable private fun ExpressiveMetric(icon:androidx.compose.ui.graphics.vector.ImageVector,value:String,label:String,fill:Color,ink:Color,modifier:Modifier,shape:Shape=RoundedCornerShape(24.dp)){
 Column(modifier.clip(shape).background(fill).padding(12.dp),verticalArrangement=Arrangement.spacedBy(3.dp)){
  Icon(icon,null,Modifier.size(20.dp),ink);Text(value,style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold,color=ink,maxLines=1);LocalizedText(label,style=MaterialTheme.typography.labelSmall,color=ink,maxLines=1)
 }
}

@Composable internal fun ExpressiveSegment(title:String,options:List<Pair<String,String>>,selected:String,onChoose:(String)->Unit){
 val c=MaterialTheme.colorScheme
 LocalizedText(title,style=MaterialTheme.typography.labelLarge,color=c.primary,fontWeight=FontWeight.SemiBold)
 Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(3.dp)){
  options.forEachIndexed{i,(id,label)->
   val active=selected==id
   val fill by animateColorAsState(if(active)c.primary else c.surfaceContainerHigh,label="Segment color")
   val outer=if(active)24.dp else 9.dp
   Surface(onClick={onChoose(id)},modifier=Modifier.weight(1f).heightIn(min=48.dp),shape=RoundedCornerShape(topStart=if(i==0)24.dp else outer,topEnd=if(i==options.lastIndex)24.dp else outer,bottomStart=if(i==0)24.dp else outer,bottomEnd=if(i==options.lastIndex)24.dp else outer),color=fill,contentColor=if(active)c.onPrimary else c.onSurface){Box(Modifier.padding(horizontal=4.dp,vertical=9.dp),contentAlignment=Alignment.Center){LocalizedText(label,style=MaterialTheme.typography.labelMedium)}}
  }
 }
}

@Composable internal fun ExpressiveAuto(name:String?,ping:Int?,running:Boolean,onClick:()->Unit){
 val c=MaterialTheme.colorScheme
 Surface(onClick=onClick,modifier=Modifier.fillMaxWidth().padding(vertical=8.dp),shape=RoundedCornerShape(32.dp),color=c.primary,contentColor=c.onPrimary){
  Row(Modifier.padding(17.dp),horizontalArrangement=Arrangement.spacedBy(12.dp),verticalAlignment=Alignment.CenterVertically){
   Icon(Icons.Outlined.FlashOn,null,Modifier.size(28.dp));Column(Modifier.weight(1f)){LocalizedText("Самый быстрый",style=MaterialTheme.typography.titleMedium);LocalizedText(if(running)"Проверяем серверы…"else name?:"Запустить проверку пинга",style=MaterialTheme.typography.bodySmall,maxLines=2)}
   Text(ping?.let{"$it мс"}?:"—",style=MaterialTheme.typography.titleLarge,maxLines=1)
  }
 }
}
