package dev.mobilevpn.preview

class SvcApplication:android.app.Application(){
 override fun onCreate(){super.onCreate();NetworkAccess.observe(this);go.Seq.setContext(this);libv2ray.Libv2ray.initCoreEnv(filesDir.absolutePath,"")}
}
