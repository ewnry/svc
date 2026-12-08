package dev.mobilevpn.preview;

import android.app.*;
import android.content.*;
import android.net.*;
import android.os.*;
import android.service.notification.StatusBarNotification;
import java.io.File;

public final class PackagedRootRunner extends Instrumentation {
 @Override public void onCreate(Bundle args){super.onCreate(args);start();}
 private Notification active(Context c){for(StatusBarNotification n:c.getSystemService(NotificationManager.class).getActiveNotifications())if(n.getId()==1)return n.getNotification();return null;}
 @Override public void onStart(){
  Context c=getTargetContext();Bundle out=new Bundle();SharedPreferences p=c.getSharedPreferences("ui-preview",0);String old=p.getString("backend","Обычный");
  try{
   if((c.getApplicationInfo().flags&android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE)!=0)throw new IllegalStateException("Debuggable APK");
   p.edit().putString("backend","Root").commit();
   c.startForegroundService(new Intent().setClassName(c.getPackageName(),"dev.mobilevpn.preview.SvcVpnService").setAction("dev.mobilevpn.preview.START"));
   long until=SystemClock.elapsedRealtime()+65000;Notification n=null;
   while(SystemClock.elapsedRealtime()<until){n=active(c);if(n!=null&&n.actions!=null&&n.actions.length==2)break;SystemClock.sleep(200);}
   if(n==null||n.actions==null||n.actions.length!=2)throw new IllegalStateException("Root failed to connect");
   ConnectivityManager cm=c.getSystemService(ConnectivityManager.class);
   for(Network network:cm.getAllNetworks()){NetworkCapabilities cap=cm.getNetworkCapabilities(network);if(cap!=null&&cap.hasTransport(NetworkCapabilities.TRANSPORT_VPN))throw new IllegalStateException("Android VPN transport created");}
   n.actions[0].actionIntent.send();until=SystemClock.elapsedRealtime()+12000;
   while(SystemClock.elapsedRealtime()<until){n=active(c);if(n==null||n.actions==null||n.actions.length<2)break;SystemClock.sleep(100);}
   if(n!=null&&n.actions!=null&&n.actions.length==2)throw new IllegalStateException("Root disconnect failed");
   out.putString("stream","PASS release root: optimized APK connected without Android VPN transport; notification disconnect");
  }catch(Throwable e){out.putString("stream","FAIL release root: "+e.getClass().getSimpleName()+": "+e.getMessage());}
  finally{c.startService(new Intent().setClassName(c.getPackageName(),"dev.mobilevpn.preview.SvcVpnService").setAction("dev.mobilevpn.preview.STOP"));SystemClock.sleep(1500);p.edit().putString("backend",old).commit();}
  c.getSharedPreferences("vpn-diagnostics",0).edit().putString("packaged-root-test",out.getString("stream")).commit();finish(-1,out);
 }
}
