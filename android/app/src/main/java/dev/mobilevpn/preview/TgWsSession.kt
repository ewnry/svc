package dev.mobilevpn.preview

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.*
import java.io.File
import java.net.*
import java.security.SecureRandom
import java.util.concurrent.TimeUnit

class TgWsSession(private val context:Context):AutoCloseable{
 private var child:java.lang.Process?=null
 suspend fun open()=withContext(Dispatchers.IO){
  ServerSocket().use{it.reuseAddress=true;it.bind(InetSocketAddress("127.0.0.1",PORT),1)}
  val script=synchronized(TgWsSession::class.java){File(context.filesDir,"tgws-session-v1.sh").apply{if(!exists())writeText(context.assets.open("dpi-session.sh").bufferedReader().use{it.readText()}.replace("\r\n","\n"))}}
  val process=ProcessBuilder(listOf("/system/bin/sh",script.absolutePath,binary(context).absolutePath)+arguments(PORT,secret(context))).redirectErrorStream(true).redirectOutput(File("/dev/null")).start();child=process
  try{withTimeout(25000){while(true){ensureActive();check(process.isAlive){"TG WS не запустился"};if(runCatching{Socket().use{it.connect(InetSocketAddress("127.0.0.1",PORT),150)}}.isSuccess)break;delay(100)}}}catch(e:Throwable){close();throw e}
 }
 suspend fun awaitClosed()=withContext(Dispatchers.IO){child?.waitFor()}
 override fun close(){val p=child;child=null;runCatching{p?.outputStream?.apply{write("STOP\n".toByteArray());flush();close()}};if(p!=null&&!p.waitFor(2000,TimeUnit.MILLISECONDS)){p.destroy();if(!p.waitFor(500,TimeUnit.MILLISECONDS))p.destroyForcibly()}}
 companion object{
  const val PORT=21443
  private fun randomSecret()=ByteArray(16).apply{SecureRandom().nextBytes(this)}.joinToString(""){"%02x".format(it)}
  @Synchronized private fun secret(context:Context):String{
   val prefs=context.getSharedPreferences("tgws",0)
   return prefs.getString("secret",null)?.takeIf{it.matches(Regex("[0-9a-f]{32}"))}?:randomSecret().also{prefs.edit().putString("secret",it).commit()}
  }
  fun link(context:Context):Uri=Uri.Builder().scheme("tg").authority("proxy").appendQueryParameter("server","127.0.0.1").appendQueryParameter("port",PORT.toString()).appendQueryParameter("secret","dd"+secret(context)).build()
  private fun binary(context:Context)=File(context.applicationInfo.nativeLibraryDir,"libsvc-tgws.so").also{check(it.isFile){"Не найден компонент TG WS"};check(java.security.MessageDigest.getInstance("SHA-256").digest(it.readBytes()).joinToString(""){"%02x".format(it)}=="630c2dd540cbd925069f00389dab21947587bd683dc3b8c798d0f6deff7dd03a"){"Повреждён компонент TG WS"}}
  private fun arguments(port:Int,secret:String)=listOf("--host","127.0.0.1","--link-ip","127.0.0.1","--port",port.toString(),"--secret","dd"+secret,"--default-domains","--dc-ip","2:149.154.167.220","--dc-ip","4:149.154.167.220","--cf-balance","--quiet")
  suspend fun check(context:Context):DpiResult=withContext(Dispatchers.IO){
   val output=File.createTempFile("tgws-check-",".log",context.cacheDir);var process:java.lang.Process?=null
   val start=android.os.SystemClock.elapsedRealtime()
   try{
    val p=ProcessBuilder(listOf(binary(context).absolutePath)+arguments(0,randomSecret())+listOf("--check-listener","--handshake-timeout","5","--ws-connect-timeout","4","--cf-connect-timeout","4","--upstream-connect-timeout","4","--tcp-fallback-timeout","3")).redirectErrorStream(true).redirectOutput(output).start();process=p
    val cleanup=CoroutineScope(currentCoroutineContext()).launch(start=CoroutineStart.UNDISPATCHED){try{awaitCancellation()}finally{p.destroy()}}
    try{
     val finished=runInterruptible{p.waitFor(90,TimeUnit.SECONDS)}
     val report=if(finished)output.readText().takeLast(24000)else ""
     val listener=report.substringAfter("Own listener (end-to-end MTProto probe):","").substringBefore("Result:")
     context.getSharedPreferences("vpn-diagnostics",0).edit().putString("tgws-check-detail",if(!finished)"Check timed out"else listener.lines().filter{it.contains("[FAIL]")||it.contains("[OK")}.joinToString(" ").take(400)).commit()
     val passed=finished&&Regex("\\[\\s*OK\\s*\\]").containsMatchIn(listener)
     DpiResult(if(passed)1 else 0,1,if(passed)android.os.SystemClock.elapsedRealtime()-start else null,if(passed)null else "Нет ответа Telegram",protocol="MTProto")
    }finally{cleanup.cancel()}
   }catch(e:CancellationException){throw e}catch(_:Exception){DpiResult(0,1,null,"Не удалось проверить TG WS",protocol="MTProto")}
   finally{process?.let{if(it.isAlive){it.destroy();if(!it.waitFor(1000,TimeUnit.MILLISECONDS))it.destroyForcibly()}};output.delete()}
  }
 }
}
