package dev.ewnry.svc

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*

// Cupertino Icons 2.0.0 (MIT), separate from Material's icon family.
// Values checked against the bundled MIT Cupertino font; not Apple SF Symbols.
internal val cupertinoSymbols=mapOf(
    "Add" to 0xf489,
    "AltRoute" to 0xf4e8,
    "Apps" to 0xf804,
    "ArrowBack" to 0xf3d2,
    "ArrowDownward" to 0xf35d,
    "ArrowUpward" to 0xf366,
    "BatteryFull" to 0xf113,
    "Block" to 0xf727,
    "Cancel" to 0xf36e,
    "Check" to 0xf3fd,
    "ChevronLeft" to 0xf3d2,
    "ChevronRight" to 0xf3d3,
    "Close" to 0xf404,
    "Code" to 0xf5dd,
    "Computer" to 0xf625,
    "ContentPaste" to 0xf632,
    "CreateNewFolder" to 0xf678,
    "DeleteOutline" to 0xf4c4,
    "Description" to 0xf638,
    "Devices" to 0xf8cd,
    "Dns" to 0xf872,
    "Done" to 0xf3fd,
    "Edit" to 0xf37e,
    "ExpandLess" to 0xf5e5,
    "ExpandMore" to 0xf5d5,
    "FlashlightOff" to 0xf6df,
    "FlashlightOn" to 0xf6dd,
    "FolderOpen" to 0xf434,
    "FormatColorReset" to 0xf8d8,
    "HelpOutline" to 0xf78f,
    "Home" to 0xf447,
    "Info" to 0xf44c,
    "Keyboard" to 0xf6d1,
    "Language" to 0xf68d,
    "Link" to 0xf6e5,
    "List" to 0xf6e8,
    "MoreHoriz" to 0xf46a,
    "MoreVert" to 0xf8da,
    "NetworkCheck" to 0xf7f5,
    "Notifications" to 0xf3e1,
    "OpenInNew" to 0xf539,
    "Palette" to 0xf72e,
    "PhoneAndroid" to 0xf8cf,
    "PhotoLibrary" to 0xf76a,
    "PowerSettingsNew" to 0xf785,
    "Public" to 0xf68d,
    "QrCodeScanner" to 0xf78d,
    "Refresh" to 0xf49a,
    "Save" to 0xf8dd,
    "Search" to 0xf4a5,
    "Settings" to 0xf43c,
    "Sort" to 0xf906,
    "StarOutline" to 0xf81f,
    "Stop" to 0xf82b,
    "SwapVert" to 0xf51f,
    "TextFields" to 0xf85c,
    "Tune" to 0xf7dc,
    "VpnKey" to 0xf6fe,
    "Wallpaper" to 0xf767,
    "Wifi" to 0xf89b,
    "WifiTethering" to 0xf4dc
)
private val filledSymbols=mapOf(
    "Apps" to 0xf805,
    "ContentPaste" to 0xf633,
    "DeleteOutline" to 0xf4c5,
    "Description" to 0xf639,
    "Dns" to 0xf873,
    "FlashlightOff" to 0xf6e0,
    "FlashlightOn" to 0xf6de,
    "FolderOpen" to 0xf435,
    "FormatColorReset" to 0xf8d9,
    "HelpOutline" to 0xf790,
    "Home" to 0xf6ca,
    "Notifications" to 0xf3e2,
    "OpenInNew" to 0xf53a,
    "Palette" to 0xf72f,
    "Settings" to 0xf43d,
    "StarOutline" to 0xf822,
    "VpnKey" to 0xf6ff,
    "Wallpaper" to 0xf768
)
@Composable fun GSymbol(imageVector:ImageVector,contentDescription:String?,modifier:Modifier=Modifier,tint:Color=MaterialTheme.colorScheme.onSurface,filled:Boolean=false){
    val name=imageVector.name.substringAfterLast('.')
    val code=if(filled)filledSymbols[name]?:cupertinoSymbols[name] else cupertinoSymbols[name]
    val text=remember(code){String(Character.toChars(code?:0xf78f))}
    val context=androidx.compose.ui.platform.LocalContext.current
    val typeface=remember(context){androidx.core.content.res.ResourcesCompat.getFont(context,R.font.cupertino)}
    androidx.compose.foundation.Canvas(modifier.size(24.dp).clearAndSetSemantics{if(contentDescription!=null){this.contentDescription=L10n.text(contentDescription);role=Role.Image}}.then(Modifier.drawWithCache{
        val paint=android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply{this.typeface=typeface;textSize=minOf(size.width,size.height);color=tint.toArgb()}
        val path=android.graphics.Path();paint.getTextPath(text,0,text.length,0f,0f,path)
        val bounds=android.graphics.RectF();path.computeBounds(bounds,true)
        val x=(size.width-bounds.width())/2f-bounds.left;val y=(size.height-bounds.height())/2f-bounds.top
        onDrawBehind{drawIntoCanvas{canvas->canvas.nativeCanvas.save();canvas.nativeCanvas.translate(x,y);canvas.nativeCanvas.drawPath(path,paint);canvas.nativeCanvas.restore()}}
    })){}
}


