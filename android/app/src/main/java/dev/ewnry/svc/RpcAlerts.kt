package dev.ewnry.svc

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.backdrops.LayerBackdrop

internal data class RpcModalEntry(val key:Any,val backdrop:LayerBackdrop?,val cache:GlassRenderCache?,val dismiss:()->Unit,val sheet:Boolean=false,val wide:Boolean=false,val content:@Composable ()->Unit)
internal class RpcModalState{
 private val stack=mutableListOf<RpcModalEntry>();var entry by mutableStateOf<RpcModalEntry?>(null);var open by mutableStateOf(false)
 fun show(value:RpcModalEntry){stack.removeAll{it.key===value.key};stack.add(value);entry=value;open=true}
 fun remove(key:Any){stack.removeAll{it.key===key};val top=stack.lastOrNull();if(top!=null){entry=top;open=true}else open=false}
}
internal val LocalRpcModal=staticCompositionLocalOf<RpcModalState?>{null}

@Composable internal fun RpcAlert(title:String,message:String="",confirmLabel:String,onDismiss:()->Unit,onConfirm:()->Unit,cancelLabel:String="Отмена",destructive:Boolean=false,enabled:Boolean=true,inputValue:String?=null,onValueChange:(String)->Unit={},placeholder:String="Введите значение",multiline:Boolean=false,error:String="",alternativeLabel:String?=null,onAlternative:(()->Unit)?=null,wide:Boolean=false){
 if(!LocalRpcLook.current.glassy){AlertDialog(onDismissRequest=onDismiss,title={LocalizedText(title)},text={Column(verticalArrangement=Arrangement.spacedBy(12.dp)){if(message.isNotBlank())LocalizedText(message);if(inputValue!=null)OutlinedTextField(inputValue,onValueChange,Modifier.fillMaxWidth(),placeholder={LocalizedText(placeholder)},singleLine=!multiline,minLines=if(multiline)3 else 1,isError=error.isNotEmpty());if(error.isNotEmpty())LocalizedText(error,color=MaterialTheme.colorScheme.error);if(alternativeLabel!=null)TextButton(onClick={onAlternative?.invoke()}){LocalizedText(alternativeLabel)}}},confirmButton={TextButton(onClick=onConfirm,enabled=enabled){LocalizedText(confirmLabel)}},dismissButton={TextButton(onClick=onDismiss){LocalizedText(cancelLabel)}});return}
 val host=LocalRpcModal.current?:return;val key=remember{Any()};val dismiss by rememberUpdatedState(onDismiss)
 val backdrop=LocalModalBackdrop.current?:LocalBackdrop.current;val cache=LocalGlassRenderCache.current?.takeIf{it.original===backdrop}
 val content by rememberUpdatedState<@Composable ()->Unit>({CupertinoAlertCard(title,message,confirmLabel,onDismiss,onConfirm,cancelLabel,destructive,enabled,inputValue,onValueChange,placeholder,multiline,error,alternativeLabel,onAlternative,wide)})
 DisposableEffect(key,host){host.show(RpcModalEntry(key,backdrop,cache,{dismiss()},wide=wide,content={content()}));onDispose{host.remove(key)}}
}

@Composable internal fun RpcModalHost(host:RpcModalState){
 val transition=remember{MutableTransitionState(false)};transition.targetState=host.open
 val reduced=LocalRpcLook.current.reduceMotion;val animation=updateTransition(transition,label="alert")
 val alpha by animation.animateFloat(transitionSpec={if(reduced)snap()else tween(220)},label="alert opacity"){if(it)1f else 0f}
 val scale by animation.animateFloat(transitionSpec={if(reduced)snap()else tween(240,easing=FastOutSlowInEasing)},label="alert scale"){if(it)1f else .94f}
 LaunchedEffect(transition.currentState,transition.targetState){if(!transition.currentState&&!transition.targetState&&!host.open)host.entry=null}
 val entry=host.entry?:return;if(!transition.currentState&&!transition.targetState)return
 val arrival=remember(entry.key){Animatable(if(reduced)1f else 0f)}
 LaunchedEffect(entry.key,reduced){if(reduced)arrival.snapTo(1f)else arrival.animateTo(1f,tween(260,easing=FastOutSlowInEasing))}
 BackHandler{entry.dismiss()}
 Box(Modifier.fillMaxSize()){
  Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha=.3f*alpha)).clickable(remember{MutableInteractionSource()},null){entry.dismiss()})
  Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.union(WindowInsets.ime)).padding(horizontal=if(entry.sheet)8.dp else 20.dp,vertical=8.dp),contentAlignment=if(entry.sheet)Alignment.BottomCenter else Alignment.Center){
   CompositionLocalProvider(LocalBackdrop provides entry.backdrop,LocalGlassRenderCache provides entry.cache){
    Box(Modifier.widthIn(max=if(entry.sheet)520.dp else if(entry.wide)360.dp else 300.dp).fillMaxWidth().heightIn(max=LocalConfiguration.current.screenHeightDp.dp*.82f).graphicsLayer{this.alpha=alpha*arrival.value;scaleX=if(entry.sheet)1f else scale;scaleY=if(entry.sheet)1f else scale;translationY=if(entry.sheet)48.dp.toPx()*(1f-minOf(alpha,arrival.value))else 0f}.semantics{paneTitle="Диалог"}){entry.content()}
   }
  }
 }
}

@Composable private fun AlertAction(label:String,onClick:()->Unit,modifier:Modifier=Modifier,primary:Boolean=false,destructive:Boolean=false,enabled:Boolean=true){
 val colors=MaterialTheme.colorScheme;val interaction=remember{MutableInteractionSource()};val pressed by interaction.collectIsPressedAsState()
 val background=if(primary)colors.primary else colors.onSurface.copy(alpha=.075f)
 val foreground=if(destructive)Color(0xFFFF453A)else if(primary)colors.onPrimary else colors.primary
 Box(modifier.heightIn(min=48.dp).glassClip(RoundedCornerShape(24.dp)).glassBackground(background.copy(alpha=if(!enabled).12f else if(primary)if(pressed).75f else 1f else if(pressed).13f else .075f)).clickable(interaction,null,enabled=enabled,onClick=onClick).padding(horizontal=12.dp,vertical=11.dp),contentAlignment=Alignment.Center){
  LocalizedText(label,color=if(enabled)foreground else colors.onSurface.copy(alpha=.3f),fontFamily=GlassFont,fontSize=17.sp,lineHeight=22.sp,fontWeight=if(primary)FontWeight.SemiBold else FontWeight.Normal,textAlign=TextAlign.Center,maxLines=3,softWrap=true,overflow=androidx.compose.ui.text.style.TextOverflow.Ellipsis)
 }
}

@Composable private fun CupertinoAlertCard(title:String,message:String,confirmLabel:String,onDismiss:()->Unit,onConfirm:()->Unit,cancelLabel:String,destructive:Boolean,enabled:Boolean,inputValue:String?,onValueChange:(String)->Unit,placeholder:String,multiline:Boolean,error:String,alternativeLabel:String?,onAlternative:(()->Unit)?,wide:Boolean){
 val colors=MaterialTheme.colorScheme;val look=LocalRpcLook.current;val clipboard=LocalClipboardManager.current
 val focus=remember{FocusRequester()};val manager=LocalFocusManager.current;val keyboard=LocalSoftwareKeyboardController.current
 LaunchedEffect(inputValue!=null){if(inputValue!=null){withFrameNanos{};focus.requestFocus();keyboard?.show()}}
 DisposableEffect(Unit){onDispose{manager.clearFocus();keyboard?.hide()}}
 CompositionLocalProvider(LocalRpcLook provides look.copy(tint=if(look.dark).84f else .9f)){
  Column(Modifier.fillMaxWidth().rpcChrome(RoundedCornerShape(32.dp)).glassClip(RoundedCornerShape(32.dp)).clickable(remember{MutableInteractionSource()},null){}.verticalScroll(rememberScrollState()).padding(14.dp),horizontalAlignment=Alignment.CenterHorizontally){
   LocalizedText(title,Modifier.fillMaxWidth().padding(horizontal=8.dp).padding(top=8.dp,bottom=if(message.isNotBlank())6.dp else 16.dp),fontFamily=GlassFont,fontSize=17.sp,fontWeight=FontWeight.SemiBold,lineHeight=22.sp,color=colors.onSurface,textAlign=TextAlign.Center)
   if(message.isNotBlank())LocalizedText(message,Modifier.fillMaxWidth().padding(horizontal=6.dp).padding(bottom=16.dp),fontFamily=GlassFont,fontSize=17.sp,lineHeight=22.sp,color=colors.onSurface,textAlign=TextAlign.Center)
   if(inputValue!=null){
    Row(Modifier.fillMaxWidth().glassClip(RoundedCornerShape(12.dp)).glassBackground(if(look.dark)Color.Black.copy(alpha=.18f)else Color.White.copy(alpha=.65f)).glassBorder(.5.dp,colors.onSurface.copy(alpha=.12f),RoundedCornerShape(12.dp)).heightIn(min=40.dp).padding(start=12.dp,end=4.dp),verticalAlignment=Alignment.CenterVertically){
     BasicTextField(inputValue,onValueChange,Modifier.weight(1f).padding(vertical=10.dp).heightIn(max=if(multiline)104.dp else 30.dp).focusRequester(focus),singleLine=!multiline,maxLines=if(multiline)5 else 1,textStyle=TextStyle(fontFamily=GlassFont,fontSize=15.sp,lineHeight=20.sp,color=colors.onSurface),cursorBrush=SolidColor(colors.primary),keyboardOptions=KeyboardOptions(imeAction=if(multiline)ImeAction.Default else ImeAction.Done),keyboardActions=KeyboardActions(onDone={if(enabled)onConfirm()}),decorationBox={field->if(inputValue.isEmpty())LocalizedText(placeholder,fontFamily=GlassFont,fontSize=15.sp,color=colors.onSurfaceVariant);field()})
     if(!multiline)IconButton(onClick={clipboard.getText()?.text?.let{onValueChange(it)}},Modifier.size(32.dp)){GSymbol(Icons.Outlined.ContentPaste,"Вставить",Modifier.size(17.dp),tint=colors.primary)}
    }
    if(error.isNotBlank())LocalizedText(error,Modifier.fillMaxWidth().padding(top=8.dp),fontFamily=GlassFont,fontSize=12.sp,lineHeight=16.sp,color=colors.error,textAlign=TextAlign.Center)
    Spacer(Modifier.height(16.dp))
   }
   if(alternativeLabel!=null){Box(Modifier.fillMaxWidth().heightIn(min=36.dp).clickable{onAlternative?.invoke()},contentAlignment=Alignment.Center){LocalizedText(alternativeLabel,fontFamily=GlassFont,fontSize=14.sp,color=colors.primary)};Spacer(Modifier.height(8.dp))}
   if(wide)Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(8.dp)){
    AlertAction(confirmLabel,onConfirm,Modifier.fillMaxWidth(),primary=!destructive,destructive=destructive,enabled=enabled)
    AlertAction(cancelLabel,onDismiss,Modifier.fillMaxWidth())
   }else Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
    AlertAction(cancelLabel,onDismiss,Modifier.weight(1f))
    AlertAction(confirmLabel,onConfirm,Modifier.weight(1f),primary=!destructive,destructive=destructive,enabled=enabled)
   }
  }
 }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable internal fun RpcSheet(title:String,onDismiss:()->Unit,content:@Composable ColumnScope.()->Unit){
 if(!LocalRpcLook.current.glassy){ModalBottomSheet(onDismissRequest=onDismiss){Column(Modifier.fillMaxWidth().heightIn(max=520.dp)){Row(Modifier.fillMaxWidth().padding(start=24.dp,end=12.dp),verticalAlignment=Alignment.CenterVertically){LocalizedText(title,Modifier.weight(1f),style=MaterialTheme.typography.titleLarge);IconButton(onClick=onDismiss){Icon(Icons.Outlined.Close,"Закрыть")}};Column(Modifier.weight(1f,fill=false).verticalScroll(rememberScrollState()).padding(24.dp),verticalArrangement=Arrangement.spacedBy(14.dp),content=content)}};return}
 val host=LocalRpcModal.current?:return;val key=remember{Any()};val dismiss by rememberUpdatedState(onDismiss);val body by rememberUpdatedState(content)
 val source=LocalModalBackdrop.current?:LocalBackdrop.current;val cache=LocalGlassRenderCache.current?.takeIf{it.original===source}
 DisposableEffect(key,host){host.show(RpcModalEntry(key,source,cache,{dismiss()},sheet=true,content={
  val look=LocalRpcLook.current
  CompositionLocalProvider(LocalRpcLook provides look.copy(tint=if(look.dark).64f else .82f)){
   Column(Modifier.fillMaxWidth().rpcChrome(RoundedCornerShape(32.dp)).glassClip(RoundedCornerShape(32.dp)).clickable(remember{MutableInteractionSource()},null){}){
    Box(Modifier.fillMaxWidth().padding(top=8.dp),contentAlignment=Alignment.Center){Box(Modifier.size(36.dp,5.dp).glassBackground(MaterialTheme.colorScheme.onSurface.copy(alpha=.22f),RoundedCornerShape(3.dp)))}
    Row(Modifier.fillMaxWidth().heightIn(min=64.dp).padding(start=24.dp,end=12.dp),verticalAlignment=Alignment.CenterVertically){GText(title,Modifier.weight(1f).padding(end=8.dp),size=22,weight=FontWeight.SemiBold,maxLines=2);GIconButton(Icons.Outlined.Close,"Закрыть",{dismiss()},chrome=true)}
    Column(Modifier.weight(1f,fill=false).verticalScroll(rememberScrollState()).padding(start=18.dp,end=18.dp,bottom=20.dp),verticalArrangement=Arrangement.spacedBy(12.dp),content={body()})
   }
  }
 }));onDispose{host.remove(key)}}
}



@Composable internal fun SubscriptionFormDialog(onDismiss:()->Unit,content:@Composable ColumnScope.()->Unit){
 if(LocalLook.current.nothing){NothingDialog("Новая подписка",onDismiss,content);return}
 if(!LocalRpcLook.current.glassy){
  AlertDialog(onDismissRequest=onDismiss,title={LocalizedText("Добавить подписку")},text={Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(12.dp),content=content)},confirmButton={});return
 }
 val host=LocalRpcModal.current?:return;val key=remember{Any()};val dismiss by rememberUpdatedState(onDismiss);val body by rememberUpdatedState(content)
 val source=LocalBackdrop.current;val cache=LocalGlassRenderCache.current?.takeIf{it.original===source}
 DisposableEffect(key,host){host.show(RpcModalEntry(key,source,cache,{dismiss()},content={
  val look=LocalRpcLook.current
  CompositionLocalProvider(LocalRpcLook provides look.copy(tint=if(look.dark).58f else .78f)){
   Column(Modifier.fillMaxWidth().rpcChrome(RoundedCornerShape(32.dp)).glassClip(RoundedCornerShape(32.dp)).clickable(remember{MutableInteractionSource()},null){}.verticalScroll(rememberScrollState()).padding(16.dp),verticalArrangement=Arrangement.spacedBy(14.dp),content={body()})
  }
 }));onDispose{host.remove(key)}}
}

@Composable internal fun SubscriptionFormActions(enabled:Boolean,onDismiss:()->Unit,onConfirm:()->Unit){
 Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
  if(LocalRpcLook.current.glassy){AlertAction("Отмена",onDismiss,Modifier.weight(1f));AlertAction("Добавить",onConfirm,Modifier.weight(1f),primary=true,enabled=enabled)}
  else if(LocalLook.current.nothing){NothingAction("Добавить",Modifier.fillMaxWidth(),enabled,onConfirm)}
  else{Spacer(Modifier.weight(1f));TextButton(onDismiss){LocalizedText("Отмена")};TextButton(onConfirm,enabled=enabled){LocalizedText("Добавить")}}
 }
}
