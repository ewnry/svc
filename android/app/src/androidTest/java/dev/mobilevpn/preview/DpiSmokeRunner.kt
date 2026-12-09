package dev.mobilevpn.preview
import android.app.Instrumentation
import android.os.*
import kotlinx.coroutines.*
import org.json.*
class DpiSmokeRunner:Instrumentation(){
 override fun onCreate(args:Bundle?){super.onCreate(args);start()}
 override fun onStart(){val out=Bundle();val log=mutableListOf<String>()
  try{runBlocking{
   val c=targetContext;val store=UiStore(c,false);val all=DpiCatalog.all(c);check(all.isNotEmpty());log.add("Catalog: ${all.size}")
   val baseline=DpiStrategy("smoke","Smoke", "Test",listOf("-s2"))
   var succeeded=0
   for(s in listOf(baseline)+all.take(5)){
    val r=DpiChecks.check(c,s);log.add("${s.name}: ${r.passed}/${r.total} ${r.error.orEmpty()}");if(r.passed>0)succeeded++
   }
   check(succeeded>0){"No working strategies: "+c.getSharedPreferences("vpn-diagnostics",0).getString("dpi-check-error","")}
  };out.putString("stream","PASS native DPI lifecycle; "+log.joinToString("; "))
  }catch(e:Throwable){out.putString("stream","FAIL ${e.javaClass.simpleName}: ${e.message?.take(160)}; "+log.joinToString("; "))}
  targetContext.getSharedPreferences("vpn-diagnostics",0).edit().putString("dpi-smoke",out.getString("stream")).commit();finish(-1,out)
 }
}
