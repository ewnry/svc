package dev.mobilevpn.preview

object DnsAddress{
 fun normalize(value:String):String{
  val v=value.trim();require(v.isNotEmpty()){"Укажите адрес DNS в настройках: IP или https://…/dns-query"}
  if(v.matches(Regex("[0-9.]+"))){val parts=v.split('.');require(parts.size==4&&parts.all{it.toIntOrNull() in 0..255}){"Неверный IP-адрес DNS"};return v}
  if(v.contains(':')&&!v.contains("//")){require(v.matches(Regex("[0-9a-fA-F:]+"))&&java.net.InetAddress.getByName(v) is java.net.Inet6Address){"Неверный IPv6-адрес DNS"};return v}
  val uri=runCatching{java.net.URI(v)}.getOrNull();require(uri?.scheme=="https"&&!uri.host.isNullOrBlank()&&uri.userInfo==null){"DNS: укажите IP или HTTPS-адрес DNS-over-HTTPS"};return v
 }
}
