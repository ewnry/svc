package dev.mobilevpn.preview

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Composable fun AboutSettings(){
 val context=LocalContext.current
 val version=context.packageManager.getPackageInfo(context.packageName,0).versionName.orEmpty()
 fun open(url:String){runCatching{context.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(url)))}}
 Column(verticalArrangement=Arrangement.spacedBy(20.dp)){
  Column(Modifier.padding(horizontal=16.dp,vertical=12.dp)){
   Txt("SVC",size=32,bold=true)
   Txt("Simple VPN Client",Modifier.padding(top=6.dp),size=15,secondary=true)
   Txt(version,Modifier.padding(top=8.dp),size=13,secondary=true)
  }
  Panel{
   SettingRow("Telegram",subtitle="@altwinnery",icon=Icons.Outlined.Link,onClick={open("https://t.me/altwinnery")})
   Sep()
   SettingRow("GitHub",subtitle="ewnry/svc",icon=Icons.Outlined.OpenInNew,onClick={open("https://github.com/ewnry/svc")})
  }
 }
}
