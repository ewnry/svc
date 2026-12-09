package dev.mobilevpn.preview

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp

@Composable fun DpiCheckSettings(store:UiStore,back:()->Unit){
 var selected by remember{mutableStateOf(DpiSites.selected(store).map{it.id}.toSet())}
 androidx.activity.compose.BackHandler(onBack=back)
 Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal=20.dp),verticalArrangement=Arrangement.spacedBy(16.dp)){
  PageHeader("Проверка",back=back)
  for(control in listOf(false,true)){
   Txt(if(control)"Обычный доступ"else"Сервисы",size=13,secondary=true)
   Panel{DpiSites.all.filter{it.control==control}.forEachIndexed{i,site->
    if(i>0)Sep()
    DpiSiteRow(site.id,site.name){AppSwitch(site.id in selected,{enabled->
     val next=if(enabled)selected+site.id else selected-site.id
     if(next.isNotEmpty()){selected=next;DpiSites.save(store,next)}
    },enabled=site.id !in selected||selected.size>1)}
   }}
  }
  Txt("Проверяются веб-страницы. Работа видео, приложений и звонков проверяется отдельно.",size=13,secondary=true,maxLines=4)
  Action("По умолчанию",Modifier.fillMaxWidth()){selected=DpiSites.all.filter{it.default}.map{it.id}.toSet();DpiSites.save(store,selected)}
  Spacer(Modifier.height(12.dp))
 }
}

@Composable fun DpiCheckReport(result:DpiResult){
 if(result.sites.isEmpty()){Txt(result.error?:"${result.protocol} · ${result.passed}/${result.total}",size=15,maxLines=4);return}
 for(control in listOf(false,true)){
  val sites=result.sites.filter{it.control==control}
  if(sites.isNotEmpty()){
   Txt(if(control)"Обычный доступ"else"Сервисы",size=13,secondary=true)
   sites.forEach{site->DpiSiteRow(site.id,site.name){
    if(site.millis!=null)Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){Txt("${site.millis} мс",size=13,secondary=true);VIcon(Icons.Outlined.Check,null,Modifier.size(18.dp))}
    else Txt(site.failure?:"Нет ответа",size=13,secondary=true,maxLines=1)
   }}
  }
 }
}

@Composable private fun DpiSiteRow(id:String,name:String,trailing:@Composable ()->Unit){
 val resource=when(id){"youtube"->"service_www_youtube_com";"discord"->"service_discord_com";"telegram"->"service_telegram_org";"instagram"->"service_www_instagram_com";"x"->"service_twitter_com";"reddit"->"service_www_reddit_com";"vk"->"service_vk_com";"yandex"->"service_www_yandex_ru";"wikipedia"->"service_www_wikipedia_org";"google"->"service_www_google_com";"github"->"service_github_com";else->""}
 val glass=LocalLook.current.glass
 Row(Modifier.fillMaxWidth().heightIn(min=if(glass)52.dp else 64.dp).padding(horizontal=16.dp,vertical=if(glass)10.dp else 12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
  ServiceArtwork(resource,Modifier.size(30.dp))
  if(glass)GText(name,Modifier.weight(1f))else Txt(name,Modifier.weight(1f),maxLines=2)
  trailing()
 }
}
