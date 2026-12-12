@file:OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
package dev.ewnry.svc

import android.graphics.Typeface
import androidx.compose.ui.text.font.*
import java.io.File
import java.io.RandomAccessFile

// Read only the sfnt table directory and fvar axes; no dependence on file names or extensions.
internal fun variableWeightRange(file:File):ClosedFloatingPointRange<Float>?=runCatching{
 RandomAccessFile(file,"r").use{input->
  require(input.length()>=12)
  input.seek(4);val tables=input.readUnsignedShort();require(tables in 1..256)
  require(12L+tables*16L<=input.length())
  var offset=-1L;var length=0L
  repeat(tables){index->
   input.seek(12L+index*16L)
   val tag=input.readInt();input.readInt()
   val start=input.readInt().toLong() and 0xffffffffL
   val size=input.readInt().toLong() and 0xffffffffL
   if(tag==0x66766172){offset=start;length=size} // fvar
  }
  if(offset<0)return@use null
  require(length>=16&&offset+length<=input.length())
  input.seek(offset);require(input.readUnsignedShort()==1);input.readUnsignedShort()
  val axisOffset=input.readUnsignedShort();input.readUnsignedShort()
  val axisCount=input.readUnsignedShort();val axisSize=input.readUnsignedShort()
  require(axisOffset>=16&&axisCount<=64&&axisSize>=20&&axisOffset.toLong()+axisCount*axisSize.toLong()<=length)
  var range:ClosedFloatingPointRange<Float>?=null
  repeat(axisCount){index->
   input.seek(offset+axisOffset+index*axisSize.toLong())
   val tag=input.readInt();val min=input.readInt()/65536f;val default=input.readInt()/65536f;val max=input.readInt()/65536f
   if(tag==0x77676874){ // wght
    require(min.isFinite()&&max.isFinite()&&min>=1&&max<=1000&&min<=default&&default<=max)
    range=min..max
   }
  }
  range
 }
}.getOrNull()

internal fun userFontFamily(file:File):FontFamily{
 val range=variableWeightRange(file)
 if(range==null)return FontFamily(Typeface.createFromFile(file))
 return FontFamily((100..900 step 100).map{weight->
  Font(file,weight=FontWeight(weight),variationSettings=FontVariation.Settings(FontVariation.weight(weight.toFloat().coerceIn(range).toInt())))
 })
}
