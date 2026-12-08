package dev.mobilevpn.preview

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

object SecureLinks{
 fun delete(context:Context,name:String){context.getSharedPreferences("subscription-links",Context.MODE_PRIVATE).edit().remove(name).apply()}
 fun load(context:Context,name:String):String?{
  val token=context.getSharedPreferences("subscription-links",Context.MODE_PRIVATE).getString(name,null)?:return null
  val parts=token.split(":",limit=2);require(parts.size==2)
  val key=KeyStore.getInstance("AndroidKeyStore").apply{load(null)}.getKey("mobilevpn-preview-links",null) as SecretKey
  val cipher=Cipher.getInstance("AES/GCM/NoPadding").apply{init(Cipher.DECRYPT_MODE,key,javax.crypto.spec.GCMParameterSpec(128,Base64.decode(parts[0],Base64.NO_WRAP)))}
  return String(cipher.doFinal(Base64.decode(parts[1],Base64.NO_WRAP)),Charsets.UTF_8)
 }

 fun save(context:Context,name:String,url:String){
  val alias="mobilevpn-preview-links";val store=KeyStore.getInstance("AndroidKeyStore").apply{load(null)}
  val key=(store.getKey(alias,null) as? SecretKey)?:KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore").apply{init(KeyGenParameterSpec.Builder(alias,KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build())}.generateKey()
  val cipher=Cipher.getInstance("AES/GCM/NoPadding").apply{init(Cipher.ENCRYPT_MODE,key)}
  val encrypted=cipher.doFinal(url.toByteArray(Charsets.UTF_8));val token=Base64.encodeToString(cipher.iv,Base64.NO_WRAP)+":"+Base64.encodeToString(encrypted,Base64.NO_WRAP)
  context.getSharedPreferences("subscription-links",Context.MODE_PRIVATE).edit().putString(name,token).apply()
 }
}
