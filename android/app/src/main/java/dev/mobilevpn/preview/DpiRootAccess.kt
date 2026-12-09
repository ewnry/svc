package dev.mobilevpn.preview

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

internal object DpiRootAccess {
 var granted by mutableStateOf(false)
  private set

 suspend fun verify():Boolean {
  val result=withContext(Dispatchers.IO){
   for(path in listOf("su","/system/bin/su","/system/xbin/su","/debug_ramdisk/su")){
    val process=try{ProcessBuilder(path,"-c","id -u").redirectErrorStream(true).start()}catch(_:java.io.IOException){continue}
    return@withContext runCatching{
          try{process.waitFor(20,TimeUnit.SECONDS)&&process.exitValue()==0&&process.inputStream.bufferedReader().readText().trim()=="0"}
     finally{if(process.isAlive)process.destroyForcibly()}
    }.getOrDefault(false)
   }
   false
  }
  granted=result
  return result
 }
}
