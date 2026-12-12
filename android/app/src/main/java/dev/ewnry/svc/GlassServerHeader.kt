package dev.ewnry.svc

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.compose.ui.input.nestedscroll.*

internal val serverHeaderModes=listOf("compact" to "Компактная","auto" to "Авто при прокрутке","expanded" to "Развёрнутая")
internal fun serverHeaderMode(store:UiStore)=store.preference("glassServerHeader","compact").takeIf{value->serverHeaderModes.any{it.first==value}}?:"compact"

// Scroll direction hysteresis; velocity also catches short, fast flicks.
internal class ServerHeaderMotion(mode:String="compact") {
 private val mode=mode.takeIf{value->serverHeaderModes.any{it.first==value}}?:"compact"
 var compact by mutableStateOf(this.mode=="compact");private set
 private var direction=0;private var distance=0f
 fun reset(){compact=mode=="compact";distance=0f;direction=0}
 fun expand(){compact=false;distance=0f;direction=0}
 fun scroll(deltaDp:Float){
  if(mode=="expanded"||!deltaDp.isFinite()||deltaDp==0f)return
  val sign=if(deltaDp>0)1 else -1
  if(mode=="compact"&&sign>0){distance=0f;direction=sign;return}
  if(sign!=direction){distance=0f;direction=sign}
  distance+=kotlin.math.abs(deltaDp)
  if(distance>=if(sign<0)32f else 20f){compact=sign<0;distance=0f}
 }
 fun fling(velocityDp:Float){
  if(mode=="expanded"||!velocityDp.isFinite()||kotlin.math.abs(velocityDp)<280f)return
  if(mode=="auto"||velocityDp<0){compact=velocityDp<0;distance=0f;direction=0}
 }
}

internal class ServerHeaderScrollConnection(private val header:ServerHeaderMotion,private val density:Float,private val enabled:()->Boolean):NestedScrollConnection{
 override fun onPostScroll(consumed:Offset,available:Offset,source:NestedScrollSource):Offset{
  if(enabled()){
   // Include consumed fling motion, not overscroll bounce. User pull-down can expand at the top.
   val dy=if(consumed.y!=0f)consumed.y else if(source==NestedScrollSource.UserInput&&available.y>0f)available.y else 0f
   header.scroll(dy/density)
  }
  return Offset.Zero
 }
 override suspend fun onPreFling(available:Velocity):Velocity{
  if(enabled())header.fling(available.y/density)
  return Velocity.Zero
 }
}

@Composable internal fun GlassServerHeader(
 title:String,store:UiStore,folder:Folder?,query:String,onQuery:(String)->Unit,
 compact:Boolean,onExpand:()->Unit,reorder:Boolean,onSource:()->Unit,onEdit:()->Unit,
 onNewFolder:()->Unit,sortPicker:Boolean,onSort:()->Unit,onSortDismiss:()->Unit,
 onSortChoose:(String)->Unit,onReorder:()->Unit,onProbeSettings:()->Unit,
 onRefresh:()->Unit,onPing:()->Unit,serverCount:Int,content:ServerListContent?=null
){
 val look=LocalRpcLook.current;val runtime=LocalVpnRuntime.current
 val collapse by animateFloatAsState(if(compact)1f else 0f,if(look.reduceMotion)snap()else tween(320,easing=FastOutSlowInEasing),label="server header collapse")
 val density=LocalDensity.current
 var searchTop by remember{mutableFloatStateOf(0f)}
 val folderScroll=rememberScrollState()
 Box(Modifier.fillMaxWidth().padding(horizontal=20.dp)){
  Column(Modifier.fillMaxWidth()){
   Row(Modifier.fillMaxWidth().height(56.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.Start){
    Row(Modifier.weight(1f).glassClip(CircleShape).clickable(onClick=onSource).padding(vertical=10.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(4.dp)){
     GText(title,Modifier.weight(1f,fill=false),size=22,weight=FontWeight.SemiBold)
     GSymbol(Icons.Outlined.ExpandMore,null,Modifier.size(16.dp),tint=MaterialTheme.colorScheme.onSurfaceVariant)
    }
    if(folder!=null){Spacer(Modifier.width(8.dp));ServerHeaderAction(Icons.Outlined.Edit,"Изменить папку",false,onEdit)}
    Spacer(Modifier.width(8.dp))
    Box{
     ServerHeaderAction(if(reorder)Icons.Outlined.Done else Icons.Outlined.Sort,if(reorder)"Завершить порядок"else"Сортировка",false,onSort)
     RpcGlassMenu(sortPicker,onSortDismiss){
      (content?.sortOptions?:listOf("Мой порядок","По пингу","По названию")).forEach{option->GMenuItem(option,selected=(content?.sort?:store.sort)==option){onSortChoose(option)}}
      GMenuSeparator()
      if(content==null)GMenuItem("Изменить порядок",Icons.Outlined.SwapVert,onClick=onReorder)
      GMenuItem("Настройки проверки",Icons.Outlined.Tune,onClick=onProbeSettings)
     }
    }
    // Reserve room for the same action group as it moves into this row.
    Spacer(Modifier.width(104.dp*collapse))
   }
   Row(Modifier.fillMaxWidth().height(60.dp),verticalAlignment=Alignment.CenterVertically){
    Spacer(Modifier.width(52.dp*collapse))
    Row(Modifier.weight(1f).height(60.dp).folderEdgeFade(folderScroll).horizontalScroll(folderScroll).padding(top=4.dp,bottom=8.dp),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically){
    (content?.folders?:(listOf("all" to "Подписка","favorites" to "Избранное")+store.folders.map{it.id to it.name})).forEach{(id,name)->
     val selected=(content?.collection?:store.collection)==id
     val tint by animateColorAsState(if(selected)MaterialTheme.colorScheme.primary.copy(alpha=.18f)else MaterialTheme.colorScheme.onSurface.copy(alpha=.055f),if(look.reduceMotion)snap()else tween(180),label="folder selection")
     Box(Modifier.glassClip(CircleShape).glassBackground(tint,CircleShape).clickable{content?.choose?.invoke(id)?:store.text("collection",id)}.padding(horizontal=14.dp,vertical=10.dp)){
      GText(name,size=13,weight=if(selected)FontWeight.SemiBold else FontWeight.Medium,color=if(selected)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
     }
    }
    GIconButton(Icons.Outlined.CreateNewFolder,"Создать папку",onNewFolder,chrome=false)
    }
   }
   if(content==null&&store.collection=="all"&&query.isBlank()){
    GlassSubscriptionSummary(store.subscriptions.find{it.name==store.source},serverCount,compact,onExpand)
    Spacer(Modifier.height(8.dp))
   }
   Box(Modifier.fillMaxWidth().onGloballyPositioned{searchTop=it.positionInParent().y}.height(56.dp*(1f-collapse)))
   if((content?.running?:runtime.batchRunning)||(content?.done?:runtime.batchDone)>0){
    Row(Modifier.fillMaxWidth().padding(bottom=6.dp),verticalAlignment=Alignment.CenterVertically){
     GText("Проверено ${(content?.done?:runtime.batchDone)} из ${(content?.total?:runtime.batchTotal)}",Modifier.weight(1f),size=11,secondary=true)
     Box(Modifier.glassClip(CircleShape).clickable(onClick=onProbeSettings).padding(8.dp)){GText("Настроить",size=12,color=MaterialTheme.colorScheme.primary)}
    }
   }
  }
  BoxWithConstraints(Modifier.fillMaxWidth()){
   val width=(maxWidth-104.dp)*(1f-collapse)+44.dp*collapse
   Box(Modifier.width(width).graphicsLayer{
    translationY=searchTop*(1f-collapse)+62.dp.toPx()*collapse
   }){GSearch(query,onQuery,content?.searchHint?:"Найти сервер",compactProgress=collapse,onExpand=onExpand)}
  }
  Row(Modifier.align(Alignment.TopEnd).graphicsLayer{
   translationY=6.dp.toPx()*collapse+(searchTop+2.dp.toPx())*(1f-collapse)
  },horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically){
   ServerHeaderAction(content?.actionIcon?:Icons.Outlined.Refresh,content?.actionLabel?:"Обновить подписку",content==null&&runtime.refreshing==store.source,onRefresh)
   ServerHeaderAction(if((content?.running?:runtime.batchRunning))Icons.Outlined.Stop else Icons.Outlined.NetworkCheck,if((content?.running?:runtime.batchRunning))"Остановить проверку"else content?.checkLabel?:"Проверить все серверы",false,onPing)
  }
 }
}

@Composable private fun ServerHeaderAction(icon:androidx.compose.ui.graphics.vector.ImageVector,label:String,busy:Boolean,onClick:()->Unit){
 val interaction=remember{androidx.compose.foundation.interaction.MutableInteractionSource()}
 val pressed by interaction.collectIsPressedAsState()
 val scale by animateFloatAsState(if(pressed).94f else 1f,if(LocalRpcLook.current.reduceMotion)snap()else spring(.85f,800f),label="server action press")
 Box(Modifier.size(44.dp).graphicsLayer{scaleX=scale;scaleY=scale}.rpcChrome(CircleShape,clear=true).glassClip(CircleShape).clickable(interaction,null,onClick=onClick).semantics{contentDescription=L10n.text(label);role=Role.Button},contentAlignment=Alignment.Center){
  if(busy)AppActivityIndicator(Modifier.size(18.dp),strokeWidth=2.dp)else GSymbol(icon,null,Modifier.size(21.dp))
 }
}

@Composable internal fun GMenuSeparator(){
 Box(Modifier.fillMaxWidth().padding(horizontal=12.dp,vertical=6.dp).height(.5.dp).glassBackground(MaterialTheme.colorScheme.onSurface.copy(alpha=.12f)))
}

private fun Modifier.folderEdgeFade(state:ScrollState):Modifier=graphicsLayer{compositingStrategy=CompositingStrategy.Offscreen}.drawWithContent{
 drawContent()
 val edge=16.dp.toPx().coerceAtMost(size.width/3f)
 if(state.canScrollBackward)drawRect(Brush.horizontalGradient(listOf(Color.Transparent,Color.Black),0f,edge),size=Size(edge,size.height),blendMode=BlendMode.DstIn)
 if(state.canScrollForward)drawRect(Brush.horizontalGradient(listOf(Color.Black,Color.Transparent),size.width-edge,size.width),topLeft=Offset(size.width-edge,0f),size=Size(edge,size.height),blendMode=BlendMode.DstIn)
}
