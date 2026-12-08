package dev.mobilevpn.preview

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable fun SettingValueBadge(value:String){
 val shape=RoundedCornerShape(if(LocalLook.current.glass)8.dp else 10.dp)
 val surface=if(LocalLook.current.glass)Modifier.rpcChrome(shape,refract=false)else Modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest,shape)
 Box(Modifier.widthIn(max=148.dp).then(surface).padding(horizontal=9.dp,vertical=5.dp)){
  Txt(value,size=13,secondary=true,maxLines=1)
 }
}
