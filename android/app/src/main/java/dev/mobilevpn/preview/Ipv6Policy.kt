package dev.mobilevpn.preview

import androidx.compose.runtime.*

object Ipv6Policy{
 fun blocked(store:UiStore)=store.preference("routingIpv6","true")=="false"
 fun ipv4Blocked(store:UiStore)=store.preference("routingIpv4","true")=="false"
}
@Composable fun RoutingIpSettings(store:UiStore){
 var ipv4 by remember(store){mutableStateOf(!Ipv6Policy.ipv4Blocked(store))}
 var ipv6 by remember(store){mutableStateOf(!Ipv6Policy.blocked(store))}
 Panel{
  SettingRow("IPv4",trailing={AppSwitch(ipv4){value->if(value||ipv6){ipv4=value;store.text("routingIpv4",value.toString())}}})
  Sep()
  SettingRow("IPv6",trailing={AppSwitch(ipv6){value->if(value||ipv4){ipv6=value;store.text("routingIpv6",value.toString())}}})
 }
}
