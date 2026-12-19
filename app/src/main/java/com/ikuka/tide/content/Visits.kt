package com.ikuka.tide.content

import android.content.SharedPreferences
import androidx.compose.runtime.*
import kotlin.math.*

internal enum class Wish(val reply:String,val cue:Cue?=null){
    CHEEK("摸摸它"), DUET("一起唱"), FOOD("喂一点"),
    TURN("陪它翻身",Cue.ROLL), RETURN("叫它过来",Cue.WAVE), MEAL("陪它开饭",Cue.CLAP)
}
internal data class Visit(val wish:Wish,val reason:String,val distance:Float,val patience:Float)

// Keep only experiences from the current binding. Invitations never call
// Life.completed: practice still needs a matching input and a finished action.
internal class Visits(private val db:SharedPreferences){
    private val practice=mutableStateMapOf<Cue,Int>()
    private val skipped=mutableMapOf<Wish,Int>()
    private val responses=mutableStateMapOf<Wish,Int>()
    private var previous=Wish.entries.getOrNull(db.getInt("lastWish",-1))
    private var recent by mutableStateOf(Cue.entries.getOrNull(db.getInt("recentCue",-1)))
    private var idle=0f
    private var rest=0f
    private var misses=0
    var offer by mutableStateOf<Visit?>(null)
        private set
    var watching by mutableStateOf(false)
        private set
    private var look=0f
    private var expected:Wish?=null
    val waitingFor get()=expected?.cue
    var answered by mutableIntStateOf(db.getInt("answers",0))
        private set
    init{
        for(c in Cue.entries)practice[c]=db.getInt("practice"+c.name,0).coerceIn(0,20)
        for(w in Wish.entries)responses[w]=db.getInt("reply"+w.name,0).coerceIn(0,6)
    }
    fun save(ed:SharedPreferences.Editor){
        ed.putInt("lastWish",previous?.ordinal?:-1).putInt("recentCue",recent?.ordinal?:-1).putInt("answers",answered)
        for(c in Cue.entries)ed.putInt("practice"+c.name,practice[c]?:0)
        for(w in Wish.entries)ed.putInt("reply"+w.name,responses[w]?:0)
    }
    fun replaced(c:Cue){
        practice[c]=0
        if(recent==c)recent=null
        Wish.entries.firstOrNull{it.cue==c}?.let{responses[it]=0}
        expected=null
    }
    fun trained(c:Cue){
        recent=c
        practice[c]=min(20,(practice[c]?:0)+1)
        Wish.entries.firstOrNull{it.cue==c}?.let{responded(it)}
    }
    fun responded(w:Wish){
        if(expected!=w)return
        responses[w]=min(6,(responses[w]?:0)+1)
        answered++;misses=0;expected=null
    }
    fun forgetReply(){expected=null}
    private fun count(l:Life,c:Cue)=max(practice[c]?:0,l.learn[c]?:0)
    fun favorite(l:Life)=l.signals.known.filter{count(l,it)>0}.maxByOrNull{
        count(l,it)+(if(it==recent)2 else 0)
    }
    fun plan(l:Life):Visit{
        val style=l.g.style
        val energy=l.energy
        val wantFood=l.hunger>=75
        val gentle=l.happy<46 || energy<42
        val scores=linkedMapOf(Wish.CHEEK to (39+style*2+l.g.bond/10),
            Wish.DUET to ((if(l.chorus)49 else 32)+max(0,l.happy-60)/3-abs(style)))
        for(w in listOf(Wish.TURN,Wish.RETURN,Wish.MEAL)){
            val c=w.cue!!
            if(l.signals.code(c).isEmpty() || count(l,c)==0)continue
            if(c==Cue.CLAP && l.hunger<55)continue
            val play=when(c){
                Cue.ROLL->if(l.happy>=65)27-style else 2
                Cue.WAVE->if(style<=-5)26 else 10
                Cue.CLAP->l.hunger-35
            }
            scores[w]=27+play+min(15,count(l,c)*3)+(if(recent==c)16 else 0)
        }
        val w=when{
            wantFood->if(l.learn[Cue.CLAP]==MASTERY)Wish.MEAL else Wish.FOOD
            gentle->Wish.CHEEK
            else->scores.keys.filter{it!=previous}.maxByOrNull{
                scores.getValue(it)+3*(responses[it]?:0)+9*(skipped[it]?:0)
            }!!
        }
        val c=w.cue
        val reason=when(w){
            Wish.CHEEK->when{gentle->"它今天有点蔫，把脸颊轻轻贴了过来";style>=5->"它又把脸颊凑过来了，想让你摸摸";else->"它在你手边停下了，想蹭一蹭"}
            Wish.DUET->if(l.chorus)"它哼起了熟悉的调子，等你接下一声" else "听，它在试着和你对唱"
            Wish.FOOD->"它饿了，张着嘴来找你"
            Wish.MEAL->"它饿了，等你做那个开饭的动作"
            Wish.TURN,Wish.RETURN->when{
                l.learn[c]==MASTERY->if(w==Wish.TURN)"它侧了侧身，想再玩一次翻身" else "它在远处回头，等你叫它过来"
                else->"上次练的「${c!!.result}」还没学会，陪它再试试"
            }
        }
        val distance=when(w){Wish.RETURN->1.24f;Wish.TURN->.99f;else->.83f}-
            .003f*l.g.bond.coerceAtMost(60)-.004f*style
        return Visit(w,reason,distance.coerceIn(.65f,1.32f),if(l.fast)14f else 19f+style*.23f)
    }
    fun step(l:Life,dt:Float,ready:Boolean):Boolean{
        if(!ready){idle=0f;watching=false;look=0f;return false}
        rest=max(0f,rest-dt)
        if(rest>0f)return false
        idle+=dt
        val delay=when{
            l.hunger>=75->5f
            l.fast->10f-l.g.style*.16f
            else->28f-l.g.style*.5f+l.vigilant*.12f
        }
        if(idle<delay)return false
        watching=true
        look+=dt
        if(look<1.15f-l.g.style*.017f)return false
        offer=plan(l)
        previous=offer!!.wish
        for(w in Wish.entries)skipped[w]=if(previous==w)0 else min(6,(skipped[w]?:0)+1)
        l.save()
        watching=false;idle=0f;look=0f
        return true
    }
    fun finish(l:Life,accepted:Boolean){
        val w=offer?.wish?:return
        offer=null
        expected=if(accepted)w else null
        if(!accepted)misses=min(3,misses+1)
        rest=if(accepted){if(l.fast)18f else 48f}
            else (if(l.fast)30f else 70f)*misses
        l.nextTrip=max(l.nextTrip,12f)
    }
}
