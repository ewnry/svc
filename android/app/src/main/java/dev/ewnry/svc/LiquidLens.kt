package dev.ewnry.svc

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.SystemClock
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.ui.unit.LayoutDirection
import com.kyant.backdrop.BackdropEffectScope
import com.kyant.backdrop.effects.effect

private class LensFrame(var effect:RenderEffect,var time:Long=0L,var geometry:Int=0,var parameters:Int=0)
private val lensFrames=object:android.util.LruCache<RuntimeShader,LensFrame>(96){}

// Android adaptation of ybouane/liquidglass FS_GLASS (MIT), pinned in bundled notices.
// Analytic bevel normals replace five distance/height samples per pixel.
internal fun BackdropEffectScope.svcLiquidLens(refractionHeight:Float,refractionAmount:Float,depthEffect:Boolean=true,chromaticAberration:Boolean=false,material:GlassMaterial=GlassMaterials.get("blur"),optimization:Int=0){
 if(refractionHeight<=0f||refractionAmount<=0f)return
 val corners=shape as? CornerBasedShape?:return
 val limit=size.minDimension*.5f
 val ltr=layoutDirection==LayoutDirection.Ltr
 val radii=floatArrayOf((if(ltr)corners.topStart else corners.topEnd).toPx(size,this),(if(ltr)corners.topEnd else corners.topStart).toPx(size,this),(if(ltr)corners.bottomEnd else corners.bottomStart).toPx(size,this),(if(ltr)corners.bottomStart else corners.bottomEnd).toPx(size,this)).map{it.coerceAtMost(limit)}.toFloatArray()
 val shader=obtainRuntimeShader("svc-liquidglass-v1",LiquidLensShader)
 val frame=lensFrames.get(shader)?:LensFrame(RenderEffect.createRuntimeShaderEffect(shader,"content")).also{lensFrames.put(shader,it)}
 val now=SystemClock.uptimeMillis();val geometry=31*size.hashCode()+radii.contentHashCode()+31*material.hashCode()+optimization
 val parameters = listOf(refractionHeight, refractionAmount, padding, chromaticAberration, depthEffect).hashCode()
 if(frame.time>0&&geometry==frame.geometry&&parameters==frame.parameters){effect(frame.effect);return}
 val interval=when(optimization){2->33L;3->50L;else->0L}
 if(frame.time>0&&geometry==frame.geometry&&now-frame.time<interval){effect(frame.effect);return}
 frame.geometry=geometry;frame.parameters=parameters;frame.time=now
 shader.setFloatUniform("size",size.width,size.height)
 shader.setFloatUniform("inset",padding)
 shader.setFloatUniform("radii",radii)
 shader.setFloatUniform("bevel",refractionHeight.coerceAtLeast(.5f))
 shader.setFloatUniform("amount",refractionAmount)
 shader.setFloatUniform("dispersion",if(chromaticAberration&&optimization==0)material.chroma else 0f)
 shader.setFloatUniform("dome",if(material.dome)1f else 0f)
 shader.setFloatUniform("strength",refractionAmount/(20f*density))
 shader.setFloatUniform("fresnel",if(optimization==0)material.fresnel else 0f)
 shader.setFloatUniform("specular",if(optimization==0)material.specular else 0f)
 shader.setFloatUniform("quality",optimization.toFloat())
 shader.setFloatUniform("depth",if(depthEffect)1f else 0f)
 frame.effect=RenderEffect.createRuntimeShaderEffect(shader,"content")
 effect(frame.effect)
}

private const val LiquidLensShader="""
uniform shader content;
uniform float2 size;
uniform float inset;
uniform float4 radii;
uniform float bevel;
uniform float amount;
uniform float dispersion;
uniform float depth;
uniform float dome;
uniform float strength;
uniform float fresnel;
uniform float specular;
uniform float quality;
half4 main(float2 xy){
 float2 halfSize=size*.5;
 float2 p=xy-inset-halfSize;
 float r=p.x<0. ? (p.y<0. ? radii.x:radii.w):(p.y<0. ? radii.y:radii.z);
 float2 q=abs(p)-(halfSize-r);
 float2 outside=max(q,0.);
 float distance=length(outside)+min(max(q.x,q.y),0.)-r;
 float inside=max(-distance,0.);
 // The flat interior needs one texture sample and no lighting or dispersion.
 float2 magnified=xy-p*min(strength*.12,.22);
 if(inside>=bevel&&dome<.5)return content.eval(magnified);
 float2 direction;
 if(max(q.x,q.y)>0.)direction=sign(p)*outside/max(length(outside),.001);
 else direction=sign(p)*(q.x>q.y ? float2(1.,0.):float2(0.,1.));
 if(quality>=3.){
  float profile=1.-smoothstep(0.,bevel,inside);
  float2 offset=dome>.5 ? -p*strength*.30*smoothstep(0.,bevel,inside) : -direction*amount*profile*.35;
  return content.eval(xy+offset);
 }
 float d=clamp(inside,.75,bevel);
 float h=sqrt(max(d*(2.*bevel-d),.001));
 float slope=min((bevel-d)/h,3.);
 float2 hGrad=-direction*slope;
 float3 normal=normalize(float3(-hGrad,1.));
 float thickness=h/max(bevel,.001);
 // Entry + exit + travel through the biconvex bevel, as in FS_GLASS.
 float2 shift=hGrad*(.666667+.166667*thickness)*amount;
 float maxShift=min(amount*1.6,bevel*1.25);
 shift*=min(1.,maxShift/max(length(shift),.001));
 float edge=1.-smoothstep(0.,bevel,inside);
 float2 base=xy+(dome>.5 ? -p*strength*.35*smoothstep(0.,bevel,inside):shift+(magnified-xy)*smoothstep(0.,bevel,inside));
 half4 col=content.eval(base);
 if(dispersion>0. && edge>.015){
  float2 chroma=normal.xy*amount*dispersion*edge;
  col.r=content.eval(base+chroma).r;
  col.b=content.eval(base-chroma).b;
 }
 if(quality>0.)return col;
 float f=1.-abs(normal.z);float fres=f*f*f*f*fresnel;
 float light=dot(normal,normalize(float3(-.25,-.55,1.)));
 float spec=pow(max(light,0.),48.)*specular*edge;
 float rim=edge*.012+fres*.035*depth;
 col.rgb=mix(col.rgb,half3(col.a),fres*.1*depth)+half3((rim+spec)*col.a);
 return col;
}
"""
