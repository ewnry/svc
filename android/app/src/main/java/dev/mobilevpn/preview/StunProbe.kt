package dev.mobilevpn.preview
import kotlinx.coroutines.*
import java.net.*
import java.security.SecureRandom
object StunProbe{
 suspend fun check():DpiResult=withContext(Dispatchers.IO){
  val started=android.os.SystemClock.elapsedRealtime();var count=0
  for((host,port) in listOf("stun.l.google.com" to 19302,"stun.cloudflare.com" to 3478)){
   currentCoroutineContext().ensureActive()
   val socket=DatagramSocket();try{runInterruptible{
    socket.soTimeout=3000
    val query=ByteArray(20);query[1]=1;byteArrayOf(0x21,0x12,0xA4.toByte(),0x42).copyInto(query,4);val tx=ByteArray(12).also{SecureRandom().nextBytes(it)};tx.copyInto(query,8)
    val address=InetAddress.getByName(host);socket.connect(address,port);socket.send(DatagramPacket(query,query.size,address,port))
    val reply=DatagramPacket(ByteArray(1024),1024);socket.receive(reply);val data=reply.data
    if(reply.length>=20&&data[0]==1.toByte()&&data[1]==1.toByte()&&data.copyOfRange(4,8).contentEquals(query.copyOfRange(4,8))&&data.copyOfRange(8,20).contentEquals(tx))count++
   }}catch(e:CancellationException){throw e}catch(_:Exception){}finally{socket.close()}
  }
  DpiResult(count,2,if(count>0)(android.os.SystemClock.elapsedRealtime()-started)/count else null,protocol="STUN")
 }
}
