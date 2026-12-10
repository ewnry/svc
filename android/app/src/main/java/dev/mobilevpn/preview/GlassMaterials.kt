package dev.mobilevpn.preview

import kotlin.math.*

data class GlassMaterial(val id:String,val title:String,val detail:String,val blur:Float,val tint:Float,val refraction:Float,val bevel:Float,val dome:Boolean=false,val chroma:Float=0f,val fresnel:Float=.5f,val specular:Float=.02f)
object GlassMaterials{
 val all=listOf(
  GlassMaterial("clear","Прозрачный","Тонкая линза",.5f,.08f,20f,12f,chroma=.025f,fresnel=.3f),
  GlassMaterial("blur","Мягкий","Плавная выпуклая поверхность",5f,.16f,18f,18f,chroma=.035f,fresnel=.65f),
  GlassMaterial("crystal","Кристалл","Чёткие края и цветные отражения",0f,.05f,28f,11f,chroma=.17f,fresnel=1f,specular=.035f),
  GlassMaterial("lens","Линза","Увеличение под стеклом",.5f,.05f,24f,10f,dome=true,chroma=.025f,fresnel=.2f,specular=0f),
  GlassMaterial("depth","Глубина","Широкая объёмная линза",3f,.11f,26f,40f,dome=true,fresnel=.95f,specular=.01f),
  GlassMaterial("frosted","Матовый","Мягкая матовая поверхность",18f,.34f,7f,25f,fresnel=.15f,specular=0f)
 )
 fun get(id:String)=all.firstOrNull{it.id==id.lowercase()}?:all[1]
 // Fine control near zero: 7% becomes 0.2 dp, not a multi-pixel blur.
 fun blurFromProgress(value:Float)=40f*value.coerceIn(0f,1f).pow(2.2f)
 fun blurProgress(radius:Float)=(radius.coerceIn(0f,40f)/40f).pow(1f/2.2f)
}
