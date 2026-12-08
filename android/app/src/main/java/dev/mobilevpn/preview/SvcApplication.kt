package dev.mobilevpn.preview

class SvcApplication:android.app.Application(){
 override fun onCreate(){super.onCreate();L10n.init(this);NetworkAccess.observe(this);go.Seq.setContext(this);libv2ray.Libv2ray.initCoreEnv(filesDir.absolutePath,"")}
 override fun onConfigurationChanged(config:android.content.res.Configuration){super.onConfigurationChanged(config);L10n.refresh(this)}
}
