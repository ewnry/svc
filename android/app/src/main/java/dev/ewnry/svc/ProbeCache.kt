package dev.ewnry.svc

import android.os.SystemClock
import kotlinx.coroutines.flow.MutableStateFlow

internal data class CachedProbe(val millis:Int?,val failure:String?,val report:String?,val measuredAt:Long)
internal object ProbeCache{
 const val TTL=300_000L
 val values=MutableStateFlow<Map<String,CachedProbe>>(emptyMap())
 @Synchronized fun put(id:String,result:ProbeResult,now:Long=SystemClock.elapsedRealtime()){
  val next=values.value.filterValues{now-it.measuredAt in 0 until TTL}.toMutableMap()
  next.remove(id);next[id]=CachedProbe(result.millis,result.failure,result.report,now)
  while(next.size>3000)next.remove(next.keys.first())
  values.value=next
 }
 @Synchronized fun expire(now:Long=SystemClock.elapsedRealtime()){values.value=values.value.filterValues{now-it.measuredAt in 0 until TTL}}
 @Synchronized fun remove(ids:Set<String>){values.value=values.value-ids}
 @Synchronized fun remap(ids:Map<String,String>){values.value=values.value.entries.associate{(id,value)->(ids[id]?:id) to value}}
}
