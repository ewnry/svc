package dev.ewnry.svc

import androidx.compose.material.icons.outlined.Language

import android.app.LocaleManager
import android.content.Context
import android.os.LocaleList
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import org.json.JSONObject

object L10n{
 private lateinit var context:Context
 @Volatile private var language="ru"
 fun init(context:Context){this.context=context.applicationContext;refresh(context)}
 fun refresh(context:Context){val chosen=context.getSystemService(LocaleManager::class.java).applicationLocales;language=if(chosen.isEmpty)android.content.res.Resources.getSystem().configuration.locales[0].language else chosen[0].language}
 val english:Boolean get()=language!="ru"
 private val dictionary by lazy{
  val obj=JSONObject(context.assets.open("strings-en.json").bufferedReader().use{it.readText()})
  obj.keys().asSequence().associateWith{obj.getString(it)}
 }
 private data class Template(val regex:Regex,val english:String)
 private val templates by lazy{dictionary.entries.filter{it.key.contains("{0}")}.map{(ru,en)->
  val parts=Regex("\\{\\d+\\}").split(ru)
  Template(Regex("^"+parts.joinToString("(.*?)"){Regex.escape(it)}+"$",RegexOption.DOT_MATCHES_ALL),en)
 }}
 private val cache=object:android.util.LruCache<String,String>(1200){}
 fun text(value:String):String{
  if(!english||value.none{it in 'А'..'я'||it=='Ё'||it=='ё'})return value
  dictionary[value]?.let{return it}
  cache.get(value)?.let{return it}
  if(value.contains('\n'))return value.lines().joinToString("\n"){text(it)}.also{cache.put(value,it)}
  if(value.startsWith("• "))return ("• "+text(value.removePrefix("• "))).also{cache.put(value,it)}
  val result=templates.firstNotNullOfOrNull{entry->entry.regex.matchEntire(value)?.let{match->
   var translated=entry.english
   for(i in 1 until match.groupValues.size)translated=translated.replace("{${i-1}}",text(match.groupValues[i]))
   translated
  }}?:value
  cache.put(value,result);return result
 }
}

/** Localizes app copy at the rendering boundary; stored routing identifiers stay stable. */
@Composable fun LocalizedText(
 text:String,modifier:Modifier=Modifier,color:Color=Color.Unspecified,fontSize:TextUnit=TextUnit.Unspecified,
 fontStyle:FontStyle?=null,fontWeight:FontWeight?=null,fontFamily:FontFamily?=null,letterSpacing:TextUnit=TextUnit.Unspecified,
 textDecoration:TextDecoration?=null,textAlign:TextAlign?=null,lineHeight:TextUnit=TextUnit.Unspecified,
 overflow:TextOverflow=TextOverflow.Clip,softWrap:Boolean=true,maxLines:Int=Int.MAX_VALUE,minLines:Int=1,
 onTextLayout:((TextLayoutResult)->Unit)?=null,style:TextStyle=LocalTextStyle.current
){
 val locale=LocalConfiguration.current.locales[0]
 val translated=remember(text,locale){L10n.text(text)}
 androidx.compose.material3.Text(text=translated,modifier=modifier,color=color,fontSize=fontSize,fontStyle=fontStyle,fontWeight=fontWeight,fontFamily=fontFamily,letterSpacing=letterSpacing,textDecoration=textDecoration,textAlign=textAlign,lineHeight=lineHeight,overflow=overflow,softWrap=softWrap,maxLines=maxLines,minLines=minLines,onTextLayout=onTextLayout,style=style)
}

@Composable fun LanguageSettings(){Panel{LanguageChoiceRow()}}

@Composable internal fun LanguageChoiceRow(){
 val context=LocalContext.current;val manager=context.getSystemService(LocaleManager::class.java)
 val current=manager.applicationLocales.let{if(it.isEmpty)"system"else it[0].language}
 SettingChoice("Язык",icon=androidx.compose.material.icons.Icons.Outlined.Language,options=listOf("system" to "Как в системе","ru" to "Русский","en" to "English"),selected=current){language->manager.applicationLocales=if(language=="system")LocaleList.getEmptyLocaleList()else LocaleList.forLanguageTags(language);L10n.refresh(context)}
}
