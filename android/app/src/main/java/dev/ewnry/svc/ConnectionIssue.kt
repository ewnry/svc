package dev.ewnry.svc

import kotlinx.coroutines.*
import java.util.Locale

internal data class ConnectionIssue(val title:String,val detail:String,val retryable:Boolean=true){
 fun display()="$title\n$detail"
 companion object{
  fun from(error:Throwable?,phase:String):ConnectionIssue{
   val text=generateSequence(error){it.cause}.take(8).joinToString(" "){it.javaClass.simpleName+" "+it.message.orEmpty()}.lowercase(Locale.ROOT)
   fun has(vararg words:String)=words.any(text::contains)
   return when{
    has("address already in use","eaddrinuse")->ConnectionIssue("Порт занят","Отключите другой локальный прокси или измените порт раздачи.",false)
    has("permission denied","operation not permitted","eacces")->ConnectionIssue("Нет разрешения на подключение","Проверьте разрешения SVC в Android.",false)
    has("no such host","unknownhost","name resolution","failed to lookup","no address associated")->ConnectionIssue("Не найден адрес сервера","DNS не смог определить адрес. Проверьте адрес сервера и DNS.")
    has("network is unreachable","no route to host","network unreachable")->ConnectionIssue("Нет маршрута к серверу","Проверьте доступ телефона к сети.")
    has("connection refused","econnrefused")->ConnectionIssue("Сервер отклонил соединение","Указанный порт не принимает подключения. Проверьте адрес и порт.")
    has("authentication failed","authentication failure","invalid password","unauthorized","407 proxy","status code 407")->ConnectionIssue("Сервер отклонил авторизацию","Проверьте ключ, логин и пароль.",false)
    has("certificate","x509:")->ConnectionIssue("Не удалось проверить сертификат","Проверьте SNI, адрес сервера и дату на телефоне. Проверку сертификата не отключали.",false)
    has("first record does not look like a tls handshake","malformed http response","invalid response version","invalid socks version","invalid socks response","unexpected protocol","invalid response header")->ConnectionIssue("Некорректный ответ сервера","Ответ не соответствует выбранному протоколу. Проверьте протокол, порт и TLS.")
    has("connection reset","broken pipe","unexpected eof")||Regex("(?:^|[^a-z])eof(?:$|[^a-z])").containsMatchIn(text)->ConnectionIssue("Соединение закрыто без ответа","Соединение оборвалось до корректного ответа. Причиной могут быть сервер, настройки протокола или сеть.")
    has("tls handshake","handshake failure","handshake failed","reality verification")->ConnectionIssue("Не удалось согласовать защищённое соединение","Проверьте SNI, ключи и настройки TLS или REALITY.")
    has("invalid uuid","invalid character","failed to parse","unknown config","unknown protocol","unknown transport","unsupported protocol","invalid config","failed to load","failed to build","invalid public key","empty publickey","invalid shortid","geosite","geoip","no such file")->ConnectionIssue("Ошибка профиля","Ядро не приняло настройки. Проверьте протокол, ключи и файлы правил.",false)
    has("timeout","timed out","deadline exceeded")->ConnectionIssue("Сервер не отвечает","Не получен ответ за отведённое время. Возможны недоступность сервера или блокировка в сети.")
    phase=="probe"->ConnectionIssue("Нет ответа через сервер","Проверочные сайты не ответили через этот профиль. Попробуйте другой сервер или проверьте DNS.")
    else->ConnectionIssue("Не удалось запустить профиль","Ядро не сообщило распознаваемую причину. Подробности сохранены в диагностике.",false)
   }
  }
 }
}
internal class ConnectionFailure(val issue:ConnectionIssue,cause:Throwable?):Exception(issue.display(),cause)

/** Three application-level attempts; native Xray may retry internally too. */
internal suspend fun <T> retryConnection(phase:String,onAttempt:(Int)->Unit={},block:suspend (Int)->T):T{
 var last:Throwable?=null
 repeat(3){index->
  currentCoroutineContext().ensureActive();onAttempt(index+1)
  try{return block(index+1)}catch(e:CancellationException){throw e}catch(e:Exception){
   last=e;val issue=if(e is ConnectionFailure)e.issue else ConnectionIssue.from(e,phase)
   if(!issue.retryable||index==2)throw ConnectionFailure(issue,e)
   delay(650L*(index+1))
  }
 }
 throw ConnectionFailure(ConnectionIssue.from(last,phase),last)
}

internal fun connectionErrorTitle(message:String)=message.substringBefore('\n').takeIf{message.contains('\n')&&it in setOf("Порт занят","Нет разрешения на подключение","Не найден адрес сервера","Нет маршрута к серверу","Сервер отклонил соединение","Сервер отклонил авторизацию","Не удалось проверить сертификат","Некорректный ответ сервера","Соединение закрыто без ответа","Не удалось согласовать защищённое соединение","Ошибка профиля","Сервер не отвечает","Нет ответа через сервер","Не удалось запустить профиль")}
