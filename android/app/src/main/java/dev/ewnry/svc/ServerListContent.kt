package dev.ewnry.svc
import androidx.compose.ui.graphics.vector.ImageVector
internal data class ServerListContent(
 val folders:List<Pair<String,String>>,val collection:String,val choose:(String)->Unit,
 val sort:String,val sortOptions:List<String>,val searchHint:String,
 val actionIcon:ImageVector,val actionLabel:String,val checkLabel:String,
 val running:Boolean,val done:Int,val total:Int
)
