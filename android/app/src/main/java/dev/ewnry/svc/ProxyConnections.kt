package dev.ewnry.svc

import android.os.ParcelFileDescriptor
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.MutableStateFlow
import org.json.JSONObject

/** Observed accepted proxy requests in this session, NOT an online-device inventory. */
internal data class ProxyPeer(val address:String,val protocols:Set<String>,val requests:Long,val lastSeen:Long)
internal object ProxyConnections {
 val peers=MutableStateFlow<List<ProxyPeer>>(emptyList())
 private val entries=LinkedHashMap<String,ProxyPeer>()
 private var reader:ParcelFileDescriptor?=null
 private var writer:ParcelFileDescriptor?=null
 private var generation=0L
 private val accepted=Regex("""(?:^|\s)from (?:tcp:|udp:)?(\d{1,3}(?:\.\d{1,3}){3}):\d+ accepted \S+ \[svc-lan-(http|socks)(?:\s|->|>>|\])""")
 @Synchronized fun record(line:String,session:Long=generation){
  if(session!=generation)return
  if(Regex("""\[svc-lan-(?:http|socks)\s+(?:->|>>)\s+svc-lan-deny_*\]""").containsMatchIn(line))return
  val match=accepted.find(line)?:return
  val address=match.groupValues[1];if(address.split('.').any{it.toIntOrNull() !in 0..255})return
  val protocol=if(match.groupValues[2]=="http")"HTTP"else"SOCKS5"
  val old=entries.remove(address)
  entries[address]=ProxyPeer(address,(old?.protocols?:emptySet())+protocol,(old?.requests?:0L)+1,System.currentTimeMillis())
  while(entries.size>32)entries.remove(entries.keys.first())
  peers.value=entries.values.reversed()
 }
 /** Anonymous pipe: no browsing destinations or access-log files persist to disk. */
 @Synchronized fun open(source:String):String{
  close()
  val pipe=ParcelFileDescriptor.createPipe();reader=pipe[0];writer=pipe[1]
  val session=generation
  val input=ParcelFileDescriptor.AutoCloseInputStream(pipe[0])
  Thread({
   try{input.use{stream->
    val buffer=ByteArray(2048);val line=StringBuilder();var oversize=false
    while(true){val count=stream.read(buffer);if(count<0)break
     for(i in 0 until count){val c=(buffer[i].toInt() and 255).toChar()
      if(c=='\n'){if(!oversize)record(line.toString(),session);line.setLength(0);oversize=false}
      else if(!oversize){if(line.length<4096)line.append(c)else{oversize=true;line.setLength(0)}}
     }
    }
   }}catch(_:java.io.IOException){}
  },"svc-proxy-events").apply{isDaemon=true;start()}
  val config=JSONObject(source)
  // Xray's loglevel=none disables access too. Keep errors disabled separately.
  config.put("log",JSONObject().put("access","/proc/self/fd/${pipe[1].fd}").put("error","none").put("loglevel","error").put("dnsLog",false))
  return config.toString()
 }
 @Synchronized fun close(){
  generation++;entries.clear();peers.value=emptyList()
  runCatching{writer?.close()};writer=null
  runCatching{reader?.close()};reader=null
 }
}

@Composable internal fun HomeProxyConnections(store:UiStore){
 if(store.product!="SVC"||LocalHomePreview.current||!LanSharing.enabled(store))return
 val peers by ProxyConnections.peers.collectAsState()
 var expanded by remember{mutableStateOf(false)}
 var accessRevision by remember{mutableIntStateOf(0)}
 val blocked=remember(accessRevision){LanPeerAccess.blocked(store)}
 var ban by remember{mutableStateOf<String?>(null)}
 val visiblePeers=peers.filterNot{it.address in blocked}
 val names=remember{mutableStateMapOf<String,String>()}
 val addresses=peers.map{it.address}.sorted()
 LaunchedEffect(expanded,addresses){
  if(addresses.isEmpty())names.clear()
  if(expanded) for(address in addresses.filterNot(names::containsKey)){
   val name=kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO){
    runCatching{
     val ip=java.net.InetAddress.getByName(address)
     if(!ip.isSiteLocalAddress)"" else ip.canonicalHostName.trimEnd('.').takeIf{it!=address&&it.length<=253&&it.matches(Regex("[A-Za-z0-9._-]+"))}.orEmpty()
    }.getOrDefault("")
   }
   if(names.size>=32)names.remove(names.keys.first())
   names[address]=name
  }
 }
 Column(Modifier.fillMaxWidth().padding(horizontal=24.dp).padding(top=8.dp)){
  Panel{SettingRow("Прокси",value="${visiblePeers.size} IP",icon=Icons.Outlined.Devices,onClick={expanded=true})}
 }
 if(expanded)RpcSheet("Подключения к прокси",{expanded=false}){
  Txt("За текущую сессию"
,size=13,secondary=true)
  if(visiblePeers.isEmpty()&&blocked.isEmpty())Txt("Подключений пока нет",size=15,secondary=true)
  if(visiblePeers.isNotEmpty())Panel{visiblePeers.forEachIndexed{index,peer->
   if(index>0)Sep()
   val time=android.text.format.DateFormat.getTimeFormat(store.appContext).format(java.util.Date(peer.lastSeen))
   val name=names[peer.address].orEmpty()
   val detail="${peer.protocols.sorted().joinToString(" · ")} · ${peer.requests}"
   SettingRow(name.ifBlank{peer.address},subtitle=if(name.isBlank())detail else "${peer.address} · $detail",value=time,trailing={
    if(LocalLook.current.glass)GIconButton(Icons.Outlined.Block,"Заблокировать IP",{ban=peer.address},chrome=false)
    else androidx.compose.material3.IconButton(onClick={ban=peer.address}){VIcon(Icons.Outlined.Block,"Заблокировать IP")}
   })
  }}
  if(blocked.isNotEmpty()){
   Txt("Заблокированные IP",size=13,secondary=true)
   Panel{blocked.sorted().forEachIndexed{index,address->
    if(index>0)Sep()
    SettingRow(address,value="Разблокировать",onClick={LanPeerAccess.set(store,address,false);accessRevision++})
   }}
  }
 }
 ban?.let{address->RpcAlert("Заблокировать IP?",message="$address. Интернет через прокси будет заблокирован. SVC и остальные клиенты ненадолго переподключатся.",wide=true,confirmLabel="Заблокировать",destructive=true,onDismiss={ban=null},onConfirm={
  if(!LanPeerAccess.set(store,address,true))android.widget.Toast.makeText(store.appContext,L10n.text("Список блокировок заполнен"),android.widget.Toast.LENGTH_SHORT).show()
  accessRevision++;ban=null
 })}

}
