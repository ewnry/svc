package dev.ewnry.svc
import android.app.Instrumentation
import android.os.Bundle
import kotlinx.coroutines.*
import libv2ray.*
import org.json.*
import java.net.*

class ConnectionIssuesRunner:Instrumentation(){
 override fun onCreate(arguments:Bundle?){super.onCreate(arguments);start()}
 override fun onStart(){val result=Bundle();try{runBlocking{
  check(targetContext.packageName=="dev.ewnry.svc.materialaudit")
  val samples=mapOf("connection refused" to "Сервер отклонил соединение","context deadline exceeded" to "Сервер не отвечает","invalid UUID" to "Ошибка профиля","first record does not look like a TLS handshake" to "Некорректный ответ сервера","unexpected EOF" to "Соединение закрыто без ответа","authentication failed" to "Сервер отклонил авторизацию","x509: certificate expired" to "Не удалось проверить сертификат")
  samples.forEach{(text,title)->check(ConnectionIssue.from(Exception(text),"probe").title==title)}
  var count=0
  val exhausted=runCatching{retryConnection("probe"){count++;throw SocketTimeoutException("timed out")}}.exceptionOrNull()
  check(count==3&&exhausted is ConnectionFailure&&exhausted.issue.title=="Сервер не отвечает")
  count=0;check(retryConnection("probe"){count++;if(count<3)throw SocketTimeoutException("timed out");42}==42&&count==3)
  count=0;runCatching{retryConnection("core"){count++;throw Exception("failed to parse invalid UUID")}};check(count==1)
  count=0;val canceled=runCatching{retryConnection("probe"){count++;throw CancellationException()}}.exceptionOrNull();check(canceled is CancellationException&&count==1)
  Libv2ray.initCoreEnv(targetContext.filesDir.path,"")
  val controller=Libv2ray.newCoreController(object:CoreCallbackHandler{override fun startup()=0L;override fun shutdown()=0L;override fun onEmitStatus(code:Long,status:String)=0L})
  val port=ServerSocket(0,1,InetAddress.getByName("127.0.0.1")).use{it.localPort}
  val config=manualServer("SOCKS5",mapOf("host" to "127.0.0.1","port" to port.toString()))
  controller.startLoop(ConnectionEvidence.configure(config),-1)
  try{
   val failure=runCatching{retryConnection("probe"){controller.measureDelay("https://example.invalid/")}}.exceptionOrNull()
   check(failure is ConnectionFailure){"Real refused core probe did not report failure"}
   Thread.sleep(400);result.putString("realCoreClassification",ConnectionEvidence.best(failure.issue).title)
  }finally{controller.stopLoop();ConnectionEvidence.close()}
  check(connectionErrorTitle(ConnectionIssue.from(Exception("connection refused"),"probe").display())=="Сервер отклонил соединение")
  result.putString("result","PASS: 3 attempts, third-attempt success, no retries for invalid profile/cancel, error categories and real core failure")
 };finish(-1,result)}catch(t:Throwable){result.putString("error",t.stackTraceToString());finish(0,result)}}
}
