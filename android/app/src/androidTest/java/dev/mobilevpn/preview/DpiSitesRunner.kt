package dev.mobilevpn.preview

import android.app.Instrumentation
import android.content.*
import android.os.Bundle
import kotlinx.coroutines.runBlocking
import java.net.*

class DpiSitesRunner:Instrumentation(){
 override fun onCreate(args:Bundle?){super.onCreate(args);start()}
 override fun onStart(){
  val c=targetContext;val out=Bundle();val log=mutableListOf<String>()
  try{
   val isolated=object:ContextWrapper(c){override fun getApplicationContext():Context=this;override fun getSharedPreferences(name:String,mode:Int)=super.getSharedPreferences("dpi-sites-check-$name",mode)}
   isolated.getSharedPreferences("ui-preview",0).edit().clear().commit()
   val store=UiStore(isolated,false)
   check(DpiSites.selected(store).size==8)
   DpiSites.save(store,setOf("telegram","yandex"))
   check(DpiSites.selected(UiStore(isolated,false)).map{it.id}.toSet()==setOf("telegram","yandex"))
   check(runCatching{DpiSites.save(store,emptySet())}.isFailure)
   val sites=DpiSites.all.filter{it.default}
   runBlocking{
    val baseline=DpiSites.check(c,sites=sites)
    check(baseline.sites.map{it.id}==sites.map{it.id})
    check(baseline.total==8&&baseline.passed==baseline.sites.count{it.millis!=null})
    log.add("direct ${baseline.passed}/8: "+baseline.sites.joinToString{it.id+":"+(it.failure?:"OK")})
    val session=DpiSession(c,DpiCatalog.all(c).first{it.name=="ByeByeDPI 002"})
    try{
     session.open()
     val result=session.check(UiStore(c,false),sites)
     check(result.total==8&&result.sites.size==8)
     check(result.passed==result.sites.count{it.millis!=null})
     check(result.sites.filter{it.control}.map{it.id}.toSet()==setOf("vk","yandex","google"))
     log.add("DPI ${result.passed}/8: "+result.sites.joinToString{it.id+":"+(it.failure?:"OK")})
    }finally{session.close()}
   }
   out.putString("stream","PASS saved selection, 8 named outcomes, separate controls; "+log.joinToString("; "))
  }catch(e:Throwable){out.putString("stream","FAIL ${e.javaClass.simpleName}: ${e.message?.take(180)}; "+log.joinToString("; "))}
  finish(0,out)
 }
}
