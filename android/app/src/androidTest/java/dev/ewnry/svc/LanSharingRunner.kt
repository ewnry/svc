package dev.ewnry.svc
import android.app.Instrumentation
import android.os.Bundle
import libv2ray.*
import org.json.*
import java.net.Socket
import java.net.InetAddress
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.io.File

class LanSharingRunner:Instrumentation(){
 override fun onCreate(arguments:Bundle?){super.onCreate(arguments);start()}
 override fun onStart(){
  val result=Bundle();var controller:CoreController?=null
  val local=InetAddress.getByName("127.0.0.1")
  val eol=13.toChar().toString()+10.toChar()
  fun request(vararg lines:String)=lines.joinToString(eol)+eol+eol
  try{
   check(targetContext.packageName=="dev.ewnry.svc.materialaudit")
   uiAutomation.serviceInfo=uiAutomation.serviceInfo.apply{flags=flags or android.accessibilityservice.AccessibilityServiceInfo.FLAG_INCLUDE_NOT_IMPORTANT_VIEWS or android.accessibilityservice.AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS or android.accessibilityservice.AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS}
   val store=UiStore(targetContext,false)
   store.text("backend","Обычный");store.text("lanShare","true");store.text("lanAutoRoot","true")
   check(LanSharing.autoRoot(store)&&store.rootedTransport)
   store.text("connectionOutput","proxy");check(!LanSharing.autoRoot(store))
   store.text("connectionOutput","tun");store.text("lanShare","false");check(!LanSharing.autoRoot(store)&&!store.rootedTransport)
   val base=JSONObject().put("log",JSONObject().put("loglevel","none")).put("inbounds",JSONArray()).put("outbounds",JSONArray().put(JSONObject().put("tag","direct").put("protocol","freedom"))).toString()
   val testPassword="isolated-test-password"
   val config=ProxyConnections.open(LanSharing.addInbounds(base,"127.0.0.1",true,testPassword))
   check(JSONObject(config).getJSONArray("inbounds").length()==2)
   Libv2ray.initCoreEnv(targetContext.filesDir.path,"")
   controller=Libv2ray.newCoreController(object:CoreCallbackHandler{override fun startup()=0L;override fun shutdown()=0L;override fun onEmitStatus(code:Long,status:String)=0L})
   val manualFields=mapOf("host" to "127.0.0.1","port" to "10809","user" to "svc","password" to testPassword,"security" to "tls","network" to "tcp","method" to "aes-256-gcm")
   for(protocol in listOf("HTTP","HTTPS","SOCKS5","VLESS","VMess","Trojan","Shadowsocks","Hysteria2")){
    val fields=if(protocol in listOf("VLESS","VMess"))manualFields+("password" to "11111111-1111-4111-8111-111111111111")else manualFields
    try{controller.startLoop(manualServer(protocol,fields),-1);check(controller.isRunning)}catch(t:Throwable){throw IllegalStateException("Manual config failed: $protocol",t)}finally{controller.stopLoop()}
   }
   val uuid="11111111-1111-4111-8111-111111111111"
   fun b64(x:String)=android.util.Base64.encodeToString(x.toByteArray(),android.util.Base64.NO_WRAP)
   val vm=b64(JSONObject().put("add","127.0.0.1").put("port",443).put("id",uuid).toString())
   val ss=b64("aes-256-gcm:isolated-test-password")
   val keys=listOf("vless://$uuid@127.0.0.1:443?security=tls&type=ws&path=%2Fsvc#Test","trojan://abc@127.0.0.1:443","hy2://abc@127.0.0.1:443","ss://$ss@127.0.0.1:443","vmess://$vm","socks5://svc:abc@127.0.0.1:10810","http://svc:abc@127.0.0.1:10809","https://svc:abc@127.0.0.1:443")
   for(key in keys){try{controller.startLoop(serverKey(key),-1);check(controller.isRunning)}finally{controller.stopLoop()}}
   check(runCatching{serverKey("vless://bad@localhost:443")}.isFailure)
   check(runCatching{serverKey(keys.joinToString(10.toChar().toString()))}.isFailure)
   controller.startLoop(config,-1);check(controller.isRunning)
   Socket(local,10810).use{s->s.soTimeout=3000;s.getOutputStream().write(byteArrayOf(5,1,0));check(s.getInputStream().readNBytes(2).contentEquals(byteArrayOf(5,(-1).toByte())))}
   Socket(local,10810).use{s->s.soTimeout=3000;s.getOutputStream().write(byteArrayOf(5,1,2));check(s.getInputStream().readNBytes(2).contentEquals(byteArrayOf(5,2)))}
   Socket(local,10809).use{s->s.soTimeout=3000;s.getOutputStream().write(request("CONNECT example.com:443 HTTP/1.1","Host: example.com:443").toByteArray());check(s.getInputStream().bufferedReader().readLine().contains("407"))}
   val target=java.net.ServerSocket(0,1,local)
   val port=target.localPort
   val responder=Thread{target.use{it.accept().use{client->client.soTimeout=3000;val reader=client.getInputStream().bufferedReader();while(reader.readLine()?.isNotEmpty()==true){};client.getOutputStream().write((request("HTTP/1.1 200 OK","Content-Length: 2","Connection: close")+"OK").toByteArray())}}}
   responder.start()
   Socket(local,10809).use{s->
    s.soTimeout=5000
    val credentials=android.util.Base64.encodeToString("svc:$testPassword".toByteArray(),android.util.Base64.NO_WRAP)
    s.getOutputStream().write(request("GET http://127.0.0.1:$port/ HTTP/1.1","Host: 127.0.0.1:$port","Proxy-Authorization: Basic $credentials","Connection: close").toByteArray())
    check(s.getInputStream().bufferedReader().readLine().contains("200"))
   };responder.join(3000);target.close()
   val socksTarget=java.net.ServerSocket(0,1,local)
   val socksPort=socksTarget.localPort
   val socksResponder=Thread{socksTarget.use{it.accept().use{client->client.soTimeout=3000;val reader=client.getInputStream().bufferedReader();while(reader.readLine()?.isNotEmpty()==true){};client.getOutputStream().write((request("HTTP/1.1 200 OK","Content-Length: 2","Connection: close")+"OK").toByteArray())}}}
   socksResponder.start()
   Socket(local,10810).use{s->
    s.soTimeout=5000;val output=s.getOutputStream();val input=s.getInputStream()
    output.write(byteArrayOf(5,1,2));check(input.readNBytes(2).contentEquals(byteArrayOf(5,2)))
    output.write(byteArrayOf(1,3)+"svc".toByteArray()+byteArrayOf(testPassword.length.toByte())+testPassword.toByteArray())
    check(input.readNBytes(2).contentEquals(byteArrayOf(1,0)))
    output.write(byteArrayOf(5,1,0,1,127,0,0,1,(socksPort shr 8).toByte(),socksPort.toByte()))
    val reply=input.readNBytes(10);check(reply.size==10&&reply[1].toInt()==0)
    output.write(request("GET / HTTP/1.1","Host: localhost","Connection: close").toByteArray());check(input.bufferedReader().readLine().contains("200"))
   };socksResponder.join(3000);socksTarget.close()
   repeat(30){if(ProxyConnections.peers.value.singleOrNull()?.requests!=2L)Thread.sleep(100)}
   check(ProxyConnections.peers.value.single().let{it.address=="127.0.0.1"&&it.protocols==setOf("HTTP","SOCKS5")&&it.requests==2L}){"Real core access events were not received: ${ProxyConnections.peers.value}"}
   ProxyConnections.record("from 10.0.0.2:1234 rejected tcp:example.org:443 [svc-lan-http -> direct]")
   ProxyConnections.record("from 10.0.0.2:1234 accepted tcp:example.org:443 [svc-tun -> direct]")
   check(ProxyConnections.peers.value.size==1)
   store.text("lanAutoRoot","false");store.text("design","material");store.text("theme","light")
   val activity=startActivitySync(android.content.Intent(targetContext,MainActivity::class.java).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) as MainActivity
   runOnMainSync{activity.setShowWhenLocked(true);activity.setTurnScreenOn(true);activity.window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)}
   val redraw=mutableIntStateOf(0)
   runOnMainSync{activity.setContent{key(redraw.intValue){AppDesign(store){Column(Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(20.dp)){PageHeader("Раздача VPN");LanSharingSettings(store)}}}}}
   waitForIdleSync();Thread.sleep(1000)
   fun capture(name:String){uiAutomation.takeScreenshot()?.let{image->File(targetContext.filesDir,name).outputStream().use{image.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};image.recycle()}}
   capture("lan-simple-off.png")
   runOnMainSync{store.text("lanShare","true");redraw.intValue++};waitForIdleSync();Thread.sleep(1000);capture("lan-simple-on.png")
   runOnMainSync{store.text("design","glassy");store.text("theme","dark");redraw.intValue++};waitForIdleSync();Thread.sleep(1000);capture("lan-simple-glassy.png")
   fun findText(root:android.view.accessibility.AccessibilityNodeInfo?,text:String):android.view.accessibility.AccessibilityNodeInfo?{
    if(root==null)return null
    if(root.text?.toString()?.contains(text)==true||root.contentDescription?.toString()?.contains(text)==true)return root
    for(i in 0 until root.childCount){findText(root.getChild(i),text)?.let{return it}}
    return null
   }
   fun clickText(text:String){
    uiAutomation.clearCache()
    var found:android.view.accessibility.AccessibilityNodeInfo?=null
    repeat(10){if(found==null){found=findText(uiAutomation.rootInActiveWindow,text);if(found==null)Thread.sleep(200)}}
    if(found==null){
     fun describe(node:android.view.accessibility.AccessibilityNodeInfo?,depth:Int=0):String{if(node==null||depth>20)return "";return " ".repeat(depth)+node.className+" text="+node.text+" desc="+node.contentDescription+" children="+node.childCount+10.toChar()+(0 until node.childCount).joinToString(""){describe(node.getChild(it),depth+1)}}
     File(targetContext.filesDir,"ui-tree.txt").writeText(describe(uiAutomation.rootInActiveWindow))
    }
    var node=found?:error("Missing UI action: $text")
    while(!node.isClickable&&node.parent!=null)node=node.parent
    check(node.performAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_CLICK))
    waitForIdleSync();Thread.sleep(2200);uiAutomation.clearCache()
   }
   clickText("Как подключить устройство");capture("lan-glassy-help.png")
   check(findText(uiAutomation.rootInActiveWindow,"Подключение устройства")!=null)
   runOnMainSync{redraw.intValue++};waitForIdleSync();Thread.sleep(2200);uiAutomation.clearCache()
   runOnMainSync{activity.setContent{AppDesign(store){Column(Modifier.fillMaxSize().statusBarsPadding().padding(20.dp)){PageHeader("SVC");Spacer(Modifier.weight(1f));HomeProxyConnections(store)}}}};waitForIdleSync();Thread.sleep(1000)
   capture("lan-glassy-home.png");clickText("Прокси");capture("lan-glassy-peers.png")
   uiAutomation.clearCache()
   check(findText(uiAutomation.rootInActiveWindow,"127.0.0.1")!=null){"Proxy peer row missing from accessibility tree"}
   runOnMainSync{activity.setContent{AppDesign(store){val scope=rememberCoroutineScope();val runtime=remember{VpnRuntime(scope,targetContext,store)};CompositionLocalProvider(LocalVpnRuntime provides runtime){ManualServerForm(store,{},"vless://$uuid@127.0.0.1:443?security=tls")}}}};waitForIdleSync();Thread.sleep(2200);uiAutomation.clearCache()
   check(findText(uiAutomation.rootInActiveWindow,"Ссылка на сервер")!=null)
   clickText("Вручную");clickText("Протокол")
   uiAutomation.clearCache()
   val option=findText(uiAutomation.rootInActiveWindow,"VLESS")?:error("Protocol menu missing above sheet")
   val bounds=android.graphics.Rect();option.getBoundsInScreen(bounds)
   val now=android.os.SystemClock.uptimeMillis()
   for(action in listOf(android.view.MotionEvent.ACTION_DOWN,android.view.MotionEvent.ACTION_UP)){
    val event=android.view.MotionEvent.obtain(now,android.os.SystemClock.uptimeMillis(),action,bounds.exactCenterX(),bounds.exactCenterY(),0)
    event.source=android.view.InputDevice.SOURCE_TOUCHSCREEN;check(uiAutomation.injectInputEvent(event,true));event.recycle()
   }
   waitForIdleSync();Thread.sleep(1200);uiAutomation.clearCache()
   check(findText(uiAutomation.rootInActiveWindow,"UUID")!=null){"Menu touch did not select VLESS above modal"}
   capture("manual-vless-key-form.png")
   runOnMainSync{activity.finish()}
   result.putString("result","PASS: manual link UI and physical protocol-menu touch above Glassy sheet, 8 single-line keys, invalid and multiline rejection, automatic root selection/proxy-only fallback, HTTP407, SOCKS authentication and authenticated HTTP/SOCKS5 forwarding, real in-memory proxy events and Glassy help/peers UI; no root/firewall changes")
   finish(-1,result)
  }catch(t:Throwable){result.putString("error",t.stackTraceToString());finish(0,result)}finally{runCatching{controller?.stopLoop()};ProxyConnections.close()}
 }
}
