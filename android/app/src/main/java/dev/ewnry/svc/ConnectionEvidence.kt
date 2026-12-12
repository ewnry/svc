package dev.ewnry.svc

import android.os.ParcelFileDescriptor
import org.json.JSONObject

/** Error text is inspected in memory, never retained, logged or shown verbatim. */
internal object ConnectionEvidence{
 private var read:ParcelFileDescriptor?=null
 private var write:ParcelFileDescriptor?=null
 private var generation=0L
 private var collecting=true
 private var issue:ConnectionIssue?=null
 @Synchronized fun begin(){issue=null;collecting=true}
 @Synchronized fun finish(){collecting=false;issue=null}
 @Synchronized fun best(fallback:ConnectionIssue)=issue?:fallback
 @Synchronized private fun accept(line:String,token:Long){
  if(token!=generation||!collecting)return
  val found=ConnectionIssue.from(Exception(line),"evidence")
  if(found.title=="Не удалось запустить профиль")return
  fun priority(value:ConnectionIssue)=when(value.title){"Сервер не отвечает"->1;"Соединение закрыто без ответа"->2;else->3}
  if(issue==null||priority(found)>=priority(issue!!))issue=found
 }
 @Synchronized fun configure(source:String):String{
  close();begin()
  val pipe=ParcelFileDescriptor.createPipe();read=pipe[0];write=pipe[1];val token=generation
  val input=ParcelFileDescriptor.AutoCloseInputStream(pipe[0])
  Thread({try{input.use{stream->val buffer=ByteArray(2048);val line=StringBuilder();var overflow=false
   while(true){val count=stream.read(buffer);if(count<0)break
    for(i in 0 until count){val c=(buffer[i].toInt()and 255).toChar();if(c==10.toChar()){if(!overflow)accept(line.toString(),token);line.setLength(0);overflow=false}else if(!overflow){if(line.length<4096)line.append(c)else{line.setLength(0);overflow=true}}}
   }
  }}catch(_:java.io.IOException){}},"svc-connect-evidence").apply{isDaemon=true;start()}
  val config=JSONObject(source);val log=config.optJSONObject("log")?:JSONObject().put("access","none")
  log.put("error","/proc/self/fd/${pipe[1].fd}").put("loglevel","info").put("dnsLog",false);config.put("log",log)
  return config.toString()
 }
 @Synchronized fun close(){generation++;runCatching{write?.close()};write=null;runCatching{read?.close()};read=null;issue=null;collecting=false}
}
