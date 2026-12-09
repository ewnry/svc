package dev.mobilevpn.preview
import android.content.Context
import kotlinx.coroutines.*
import java.io.File
import java.util.concurrent.TimeUnit
object QuicProbe{
 suspend fun check(context:Context):DpiResult=withContext(Dispatchers.IO){
  val bin=File(context.applicationInfo.nativeLibraryDir,"libsvc-quic.so")
  if(!bin.isFile)return@withContext DpiResult(0,2,null,"Не найден компонент проверки HTTP/3",protocol="HTTP/3")
  val started=android.os.SystemClock.elapsedRealtime();var count=0
  for(url in listOf("https://www.google.com/generate_204","https://cloudflare-quic.com/")){
   currentCoroutineContext().ensureActive()
   val process=ProcessBuilder(bin.absolutePath,url).redirectErrorStream(true).start()
   try{val completed=runInterruptible{process.waitFor(7,TimeUnit.SECONDS)};if(completed&&process.exitValue()==0){val output=process.inputStream.bufferedReader().use{it.readText().take(4096)};if(output.lines().any{it.matches(Regex("HTTP/3 [23][0-9][0-9]"))})count++}}catch(e:CancellationException){throw e}finally{process.destroyForcibly()}
  }
  DpiResult(count,2,if(count>0)(android.os.SystemClock.elapsedRealtime()-started)/count else null,protocol="HTTP/3")
 }
}
