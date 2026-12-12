package dev.ewnry.svc

import androidx.compose.animation.core.*
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import java.math.BigDecimal
import java.math.RoundingMode

fun formatTraffic(bytes:Long):String{
 val units=if(L10n.english)listOf("B","KB","MB","GB","TB","PB","EB")else listOf("Б","КБ","МБ","ГБ","ТБ","ПБ","ЭБ")
 var value=BigDecimal.valueOf(bytes.coerceAtLeast(0));var unit=0
 val thousand=BigDecimal.valueOf(1000)
 while(value>=thousand&&unit<units.lastIndex){value=value.divide(thousand);unit++}
 val number=value.setScale(if(unit==0)0 else 2,RoundingMode.DOWN).stripTrailingZeros().toPlainString().let{if(L10n.english)it else it.replace('.',',')}
 return "$number ${units[unit]}"
}
fun daysRemaining(expires:Long,now:Long=System.currentTimeMillis()):Long{
 val remaining=(expires-now).coerceAtLeast(0)
 return remaining/86400000+if(remaining%86400000>0)1 else 0
}
fun allowanceFraction(subscription:Subscription,now:Long):Float?{
 val total=subscription.limitBytes?.takeIf{it>0}
 if(total!=null&&subscription.usedBytes!=null)return (1.0-subscription.usedBytes.coerceAtLeast(0).toDouble()/total).coerceIn(0.0,1.0).toFloat()
 if(total!=null)return null
 val expiry=subscription.expiresAt?:return null
 val start=subscription.trackedFrom?:return null
 if(expiry<=now)return 0f
 if(expiry<=start)return 0f
 return ((expiry-now).toDouble()/(expiry-start)).coerceIn(0.0,1.0).toFloat()
}
@Composable fun SubscriptionAllowance(subscription:Subscription?,serverCount:Int){
 var now by remember{mutableLongStateOf(System.currentTimeMillis())}
 LaunchedEffect(subscription?.name){while(true){now=System.currentTimeMillis();delay(60_000)}}
 Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(12.dp)){
  Txt(subscription?.expiresAt?.let{"Осталось ${daysRemaining(it,now)} дн."}?:"Подписка",Modifier.weight(1f),size=13,bold=true)
  Txt("$serverCount серверов",size=12,secondary=true)
 }
 subscription?:return
 val total=subscription.limitBytes?.takeIf{it>0};val used=subscription.usedBytes
 if(total!=null){
  Txt(if(used!=null)"Потрачено ${formatTraffic(used)} из ${formatTraffic(total)}"else"Лимит трафика: ${formatTraffic(total)}",Modifier.fillMaxWidth(),size=12,secondary=true,maxLines=2)
 }
 val fraction=allowanceFraction(subscription,now)?:return
 val progress by animateFloatAsState(fraction,if(LocalLook.current.reduced)snap()else tween(400),label="subscription remaining")
 val color=if(fraction<=.1f)MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
 val description=if(total!=null)"Остаток трафика"else"Срок с момента добавления или продления"
 if(LocalLook.current.glass){
  Box(Modifier.fillMaxWidth().padding(top=3.dp).height(5.dp).semantics{contentDescription=L10n.text(description);progressBarRangeInfo=ProgressBarRangeInfo(fraction,0f..1f)}.glassBackground(MaterialTheme.colorScheme.onSurface.copy(alpha=.12f),CircleShape)){
   if(progress>0)Box(Modifier.fillMaxWidth(progress.coerceIn(0f,1f)).fillMaxHeight().glassBackground(color,CircleShape))
  }
 }else LinearProgressIndicator(progress={progress},modifier=Modifier.fillMaxWidth().padding(top=3.dp).semantics{contentDescription=L10n.text(description)},color=color)
}

@Composable internal fun GlassSubscriptionSummary(subscription:Subscription?,serverCount:Int,compact:Boolean,onExpand:()->Unit){
 var now by remember{mutableLongStateOf(System.currentTimeMillis())}
 LaunchedEffect(subscription?.name){while(true){now=System.currentTimeMillis();delay(60_000)}}
 val reduced=LocalLook.current.reduced
 Panel(Modifier.fillMaxWidth()){
  androidx.compose.animation.AnimatedContent(compact,transitionSpec={
   if(reduced)androidx.compose.animation.fadeIn(tween(0)) togetherWith androidx.compose.animation.fadeOut(tween(0))
   else androidx.compose.animation.fadeIn(tween(180,delayMillis=50)) togetherWith androidx.compose.animation.fadeOut(tween(110))
  },label="subscription compact summary"){folded->
   Column(Modifier.fillMaxWidth().then(if(folded)Modifier.clickable(onClick=onExpand)else Modifier).padding(horizontal=14.dp,vertical=if(folded)10.dp else 12.dp),verticalArrangement=Arrangement.spacedBy(5.dp)){
    if(!folded)SubscriptionAllowance(subscription,serverCount)
    else{
     Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp),verticalAlignment=Alignment.CenterVertically){
      Txt(subscription?.expiresAt?.let{"${daysRemaining(it,now)} дн."}?:"Подписка",Modifier.weight(1f),size=13,bold=true)
      val total=subscription?.limitBytes?.takeIf{it>0};val used=subscription?.usedBytes
      Txt(when{total!=null&&used!=null->"${formatTraffic(used)} / ${formatTraffic(total)}";total!=null->formatTraffic(total);used!=null->formatTraffic(used);else->"Трафик не указан"},size=12,secondary=true,maxLines=1)
     }
    }
   }
  }
 }
}
