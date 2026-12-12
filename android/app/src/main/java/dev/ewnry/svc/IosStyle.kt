package dev.ewnry.svc

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

// Independently implemented visual roles; no Apple assets or fonts are embedded.
internal fun iosLineHeight(size:Int):Int=when(size){
    11->13;12->16;13->18;15->20;16->21;17->22;20->25;22->28;28->34;34->41;else->size+5
}

@Composable internal fun Modifier.iosGroupedSurface():Modifier{
    return rpcChrome(RoundedCornerShape(24.dp))
}

@Composable internal fun IosSettingsIcon(icon:ImageVector,destructive:Boolean=false){
    val color=if(destructive)Color(0xFFFF453A)else when(icon.name.substringAfterLast('.')){
        "Palette","Brush","ColorLens"->Color(0xFFAF52DE)
        "PowerSettingsNew","VpnKey","Security","Shield","VerifiedUser"->Color(0xFF34C759)
        "Language","Public","Dns","AltRoute","Route","NetworkCheck","Wifi"->Color(0xFF007AFF)
        "Notifications","Favorite","Block","Delete","DeleteOutline"->Color(0xFFFF3B30)
        "Folder","FolderOpen","Description","ContentPaste"->Color(0xFFFF9500)
        "Info","HelpOutline","PhoneAndroid","Devices"->Color(0xFF5856D6)
        else->Color(0xFF8E8E93)
    }
    Box(Modifier.size(30.dp).glassBackground(color,RoundedCornerShape(8.dp)),contentAlignment=Alignment.Center){
        GSymbol(icon,null,Modifier.size(19.dp),tint=Color.White)
    }
}
