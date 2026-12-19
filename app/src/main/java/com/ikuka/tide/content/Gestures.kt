package com.ikuka.tide.content

import kotlin.math.*
import androidx.compose.runtime.*

/** Discrete strokes, never raw joint positions, are kept in the pet's save slot. */
internal enum class StrokeKey(val digit:Char,val title:String){
    LIFT('1',"上抬"), LEFT('2',"左挥"), RIGHT('3',"右挥"), CLAP('4',"拍手")
}
internal fun caption(s:String)=s.map{d->StrokeKey.entries.first{it.digit==d}.title}.joinToString(" · ")
internal const val MASTERY=3

/** One palm moves across the viewer's horizontal/vertical axes. With two
 * palms present only open→closed counts, so a clap never emits a lateral swipe. */
internal class PalmReader {
    private var hand=0
    private var open=false
    private var startX=0f
    private var startY=0f
    private var peak=0f
    private var last=-3f
    private var previous:StrokeKey?=null
    fun clear(){hand=0;open=false;previous=null;last=-3f}
    fun sample(t:Float,side:Int,x:Float,y:Float,gap:Float?):StrokeKey?{
        if(!x.isFinite() || !y.isFinite() || side==0){clear();return null}
        if(gap!=null){
            hand=0;previous=null
            if(gap>.225f)open=true
            if(open && gap<.11f && t-last>.32f){open=false;last=t;return StrokeKey.CLAP}
            return null
        }
        open=false
        if(hand!=side){
            hand=side;startX=x;startY=y;previous=null;peak=y
            return null
        }
        if(previous==StrokeKey.LIFT){
            peak=max(peak,y)
            if(peak-y>.075f){previous=null;startY=y;startX=x}
        }
        startY=min(startY,y)
        val dx=x-startX
        val dy=y-startY
        if(t-last<.21f)return null
        val step=when{
            dy>.115f && dy>=abs(dx) && previous!=StrokeKey.LIFT -> StrokeKey.LIFT
            dx<-.145f && previous!=StrokeKey.LEFT -> StrokeKey.LEFT
            dx>.145f && previous!=StrokeKey.RIGHT -> StrokeKey.RIGHT
            else -> {
                if(previous==StrokeKey.LEFT)startX=min(x,startX)
                if(previous==StrokeKey.RIGHT)startX=max(x,startX)
                return null
            }
        }
        previous=step;last=t;peak=y;startX=x;startY=y
        return step
    }
}

internal class Signals(private val db:android.content.SharedPreferences){
    val patterns=mutableStateMapOf<Cue,String>()
    val skills=mutableStateMapOf<Cue,Int>()
    private val misses=mutableStateMapOf<Cue,Int>()
    val basics=listOf(Cue.WAVE,Cue.CLAP)
    val tasks=basics+Cue.ROLL
    val known get()=tasks.filter{code(it).isNotEmpty()}
    init {
        for(k in tasks){
            val old=when(k){Cue.WAVE->"obeyWave";Cue.CLAP->"obeyClap";Cue.ROLL->"obeyRoll"}
            val count=db.getInt(old,0)
            val default=if(count==0 || k==Cue.ROLL)0 else if(k==Cue.WAVE)11 else 4
            patterns[k]=db.getInt("motion"+k.name,default).toString().takeIf{valid(it)}?:""
            skills[k]=if(code(k).isEmpty())0 else db.getInt("success"+k.name,count).coerceIn(0,MASTERY)
            misses[k]=db.getInt("miss"+k.name,0).coerceIn(0,2)
        }
    }
    fun save(ed:android.content.SharedPreferences.Editor){
        for(k in tasks)ed.putInt("motion"+k.name,code(k).toIntOrNull()?:0)
            .putInt("success"+k.name,skills[k]?:0).putInt("miss"+k.name,misses[k]?:0)
    }
    fun code(k:Cue)=patterns[k].orEmpty()
    fun name(k:Cue)=caption(code(k)).ifEmpty{"待录制"}
    fun valid(s:String)=s.length in 1..4 && s.all{it in '1'..'4'}
    fun conflict(k:Cue,s:String)=tasks.firstOrNull{it!=k && code(it).isNotEmpty() &&
        (s.startsWith(code(it)) || code(it).startsWith(s))}
    fun bind(k:Cue,s:String):Boolean{
        if(k !in tasks || !valid(s) || conflict(k,s)!=null)return false
        if(code(k)!=s){patterns[k]=s;skills[k]=0;misses[k]=0}
        return true
    }
    fun chance(k:Cue,brain:Int,happy:Int,fast:Boolean):Int{
        val n=skills[k]?:0
        val failed=misses[k]?:0
        if(n>=MASTERY || failed>=(if(fast)1 else 2))return 100
        return (8+brain*2/3+happy/2+n*14+failed*20).coerceIn(12,96)
    }
    fun refused(k:Cue){misses[k]=(misses[k]?:0)+1}
    fun arrived(k:Cue){misses[k]=0;skills[k]=minOf(MASTERY,(skills[k]?:0)+1)}
}
