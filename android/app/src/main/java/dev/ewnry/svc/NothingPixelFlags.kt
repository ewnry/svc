package dev.ewnry.svc

import android.content.Context

internal object NothingPixelFlags {
 private val aliases=mapOf("uk" to "gb","el" to "gr","fx" to "fr","tp" to "tl","su" to "ru")
 @Volatile private var cached:Map<String,IntArray>?=null
 fun all(context:Context):Map<String,IntArray> = cached ?: synchronized(this){
  cached ?: context.assets.open("nothing-pixel-flags.json").bufferedReader().use{reader->
   val json=org.json.JSONObject(reader.readText())
   json.keys().asSequence().associateWith{key->
    val data=json.getString(key)
    require(data.length==147)
    IntArray(49){i->val hex=data.substring(i*3,i*3+3);if(hex.all{it in '0'..'2'})0xFF4A4A4E.toInt() else 0xFF000000.toInt() or (hex[0].digitToInt(16)*17 shl 16) or (hex[1].digitToInt(16)*17 shl 8) or (hex[2].digitToInt(16)*17)}
   }.also{cached=it}
  }
 }
 fun get(context:Context,code:String):IntArray?=all(context)[aliases[code]?:code]
}
