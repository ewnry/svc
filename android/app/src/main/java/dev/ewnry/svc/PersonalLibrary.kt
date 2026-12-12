package dev.ewnry.svc

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.RandomAccessFile
import java.util.UUID

internal data class PersonalAsset(val id:String,val name:String,val file:String,val kind:String)
internal object PersonalLibrary{
 private fun prefs(context:Context)=context.getSharedPreferences("svc-personal-library",0)
 @Synchronized fun items(context:Context,group:String):List<PersonalAsset> =runCatching{
  val a=JSONArray(prefs(context).getString(group,"[]"));List(a.length()){i->val o=a.getJSONObject(i);PersonalAsset(o.getString("id"),o.getString("name"),o.getString("file"),o.getString("kind"))}.filter{safe(it.file)&&File(context.filesDir,it.file).isFile}
 }.getOrDefault(emptyList())
 private fun safe(name:String)=Regex("(fonts|wallpapers)/[A-Za-z0-9_.-]+").matches(name)
 @Synchronized fun save(context:Context,group:String,items:List<PersonalAsset>){
  val a=JSONArray();items.forEach{v->require(safe(v.file));a.put(JSONObject().put("id",v.id).put("name",v.name).put("file",v.file).put("kind",v.kind))}
  check(prefs(context).edit().putString(group,a.toString()).commit())
 }
 @Synchronized fun add(context:Context,group:String,item:PersonalAsset){save(context,group,items(context,group)+item)}
 @Synchronized fun remove(context:Context,group:String,id:String){val old=items(context,group);save(context,group,old.filterNot{it.id==id});old.firstOrNull{it.id==id}?.let{File(context.filesDir,it.file).delete()}}
 fun displayName(context:Context,uri:Uri):String=runCatching{context.contentResolver.query(uri,arrayOf(OpenableColumns.DISPLAY_NAME),null,null,null)?.use{if(it.moveToFirst())it.getString(0)else null}}.getOrNull()?.take(160)?:"Файл"
 fun copy(context:Context,uri:Uri,group:String,limit:Int):File{
  val dir=File(context.filesDir,group).apply{mkdirs()};val temp=File(dir,"import-${UUID.randomUUID()}.tmp")
  try{context.contentResolver.openInputStream(uri).use{input->requireNotNull(input);temp.outputStream().use{output->
   val buffer=ByteArray(65536);var total=0L
   while(true){val n=input.read(buffer);if(n<0)break;total+=n;require(total<=limit);output.write(buffer,0,n)};require(total>0)
  }};return temp}catch(t:Throwable){temp.delete();throw t}
 }
 fun fontName(file:File,fallback:String):String=runCatching{
  RandomAccessFile(file,"r").use{f->
   f.seek(4);val count=f.readUnsignedShort();require(count in 1..256);var offset=-1L;var length=0L
   repeat(count){i->f.seek(12L+i*16);val tag=f.readInt();f.readInt();val start=f.readInt().toLong()and 0xffffffffL;val size=f.readInt().toLong()and 0xffffffffL;if(tag==0x6e616d65){offset=start;length=size}}
   require(offset>=0&&length>=6&&offset+length<=f.length());f.seek(offset+2);val records=f.readUnsignedShort();val strings=f.readUnsignedShort();require(records<=4096&&6L+records*12L<=length)
   var best="";var score=-1
   repeat(records){i->f.seek(offset+6+i*12L);val platform=f.readUnsignedShort();f.readUnsignedShort();val language=f.readUnsignedShort();val id=f.readUnsignedShort();val size=f.readUnsignedShort();val start=f.readUnsignedShort()
    if(id in listOf(1,4,16)&&size in 1..1024&&strings.toLong()+start+size<=length){val bytes=ByteArray(size);f.seek(offset+strings+start);f.readFully(bytes);val name=String(bytes,if(platform==0||platform==3)Charsets.UTF_16BE else Charsets.ISO_8859_1).trim().filterNot{it.isISOControl()};val rank=(if(id==4)30 else if(id==16)20 else 10)+(if(language==0x409)3 else 0)+(if(platform==3)2 else 0);if(name.isNotBlank()&&rank>score){best=name.take(120);score=rank}}
   };best.ifBlank{fallback.substringBeforeLast('.')}
  }
 }.getOrDefault(fallback.substringBeforeLast('.'))
}
