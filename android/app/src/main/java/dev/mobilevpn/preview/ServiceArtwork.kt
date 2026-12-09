package dev.mobilevpn.preview

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Public
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp

@Composable internal fun ServiceArtwork(resource:String,modifier:Modifier=Modifier.size(36.dp)){
 val context=LocalContext.current
 val id=remember(resource){context.resources.getIdentifier(resource,"drawable",context.packageName)}
 if(id!=0)Image(painterResource(id),null,modifier.clip(RoundedCornerShape(9.dp)))else VIcon(Icons.Outlined.Public,null,modifier)
}
