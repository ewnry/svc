package dev.mobilevpn.preview

import okhttp3.*
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.dnsoverhttps.DnsOverHttps
import java.net.InetAddress
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

object SubscriptionHttp{
 private val bootstrap=OkHttpClient.Builder().connectTimeout(15,TimeUnit.SECONDS).readTimeout(20,TimeUnit.SECONDS).build()
 private fun resolver(url:String,ips:List<String>)=DnsOverHttps.Builder().client(bootstrap).url(url.toHttpUrl()).bootstrapDnsHosts(ips.map{InetAddress.getByName(it)}).includeIPv6(true).build()
 private val resolvers by lazy{listOf(resolver("https://cloudflare-dns.com/dns-query",listOf("1.1.1.1","1.0.0.1")),resolver("https://dns.google/dns-query",listOf("8.8.8.8","8.8.4.4")))}
 private val dns=object:Dns{override fun lookup(hostname:String):List<InetAddress>{
  return try{Dns.SYSTEM.lookup(hostname)}catch(original:UnknownHostException){
   var found:List<InetAddress>?=null
   for(r in resolvers){try{val addresses=r.lookup(hostname);if(addresses.isNotEmpty()){found=addresses;break}}catch(_:Exception){}}
   found?:throw original
  }
 }}
 val client:OkHttpClient=bootstrap.newBuilder().dns(dns).followRedirects(false).followSslRedirects(false).readTimeout(45,TimeUnit.SECONDS).build()
}
