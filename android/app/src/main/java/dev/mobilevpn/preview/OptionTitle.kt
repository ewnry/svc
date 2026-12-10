package dev.mobilevpn.preview

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

fun optionQualifier(label:String):Pair<String,String>?=when(label){
 "SVC · VPN"->"SVC" to "VPN"
 "SDP · DPI"->"SDP" to "DPI"
 "Скрытый · Root"->"Скрытый" to "Root"
 "Прокси · GET"->"Прокси" to "GET"
 "Прокси · HEAD"->"Прокси" to "HEAD"
 "Cloudflare Security"->"Cloudflare" to "Защита"
 "Cloudflare Family"->"Cloudflare" to "Семейный"
 "Quad9"->"Quad9" to "DNSSEC"
 "Cloudflare · DoH"->"Cloudflare" to "DoH"
 "Google · запасной"->"Google" to "Запасной"
 "Happ · по умолчанию"->"Happ" to "По умолчанию"
 "Системный · автоматически"->"Системный" to "Автоматически"
 "Google · DoH"->"Google" to "DoH"
 else->null
}

@Composable fun OptionTitle(label:String,modifier:Modifier=Modifier){
 val parts=optionQualifier(label)
 if(parts==null){Txt(label,modifier,size=17,maxLines=2);return}
 Row(modifier,verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(7.dp)){
  Txt(parts.first,Modifier.weight(1f,fill=false),size=17,maxLines=2)
  Txt(parts.second,Modifier.glassBackground(MaterialTheme.colorScheme.onSurface.copy(alpha=if(LocalLook.current.glass).08f else .07f),RoundedCornerShape(5.dp)).padding(horizontal=6.dp,vertical=3.dp),size=11,secondary=true,maxLines=1)
 }
}
