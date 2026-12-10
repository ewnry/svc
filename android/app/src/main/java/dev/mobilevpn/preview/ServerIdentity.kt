package dev.mobilevpn.preview

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import kotlinx.coroutines.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

@Composable fun ServerIdentity(server:Server,modifier:Modifier=Modifier,selected:Boolean=false,showSource:Boolean=false,compact:Boolean=false,onSelect:()->Unit={}){
 val choose by rememberUpdatedState(onSelect)
 var held by remember{mutableStateOf(false)}
 val moving=held&&!LocalLook.current.reduced
 Column(modifier){
  val motion=if(moving)Modifier.basicMarquee(iterations=Int.MAX_VALUE,initialDelayMillis=350,repeatDelayMillis=900)else Modifier
  androidx.compose.material3.Text(server.name,Modifier.fillMaxWidth().pointerInput(server.id){
   detectTapGestures(onTap={choose()},onLongPress={},onPress={
    coroutineScope{val reveal=launch{delay(300);held=true};try{tryAwaitRelease()}finally{reveal.cancel();held=false}}
   })
  }.then(motion),fontSize=(if(compact)13 else 14).sp,lineHeight=(if(compact)17 else 19).sp,fontFamily=if(LocalLook.current.glass)GlassFont else null,fontWeight=if(selected)FontWeight.SemiBold else FontWeight.Normal,color=MaterialTheme.colorScheme.onSurface,maxLines=1,softWrap=false,overflow=if(moving)TextOverflow.Clip else TextOverflow.Ellipsis)
  Txt(if(showSource)server.source else server.protocol,size=11,secondary=true,maxLines=1)
 }
}
