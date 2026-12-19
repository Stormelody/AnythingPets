package com.ikuka.tide.content

import kotlin.math.*

private fun Pet.waitFor(seconds:Int=45,done:()->Boolean){
    repeat(60*seconds){
        if(done())return
        step(1f/60)
    }
    error("timeout $mood ${life.hint} ${invitation?.wish}")
}

fun main(){
    val ctx=android.content.Context()
    fun pet(key:String,style:Int=0,happy:Int=80,hunger:Int=40):Pet{
        val slot=ctx.getSharedPreferences(key,0)
        slot.edit().putBoolean("admitted",true).putBoolean("met",true)
            .putBoolean("completed",true).putInt("style",style).putInt("brain",45)
            .putInt("bond",60).putInt("hp",92).putInt("happy",happy).putInt("hunger",hunger).apply()
        return Pet(ctx,slot,true).apply{roll={0}}
    }
    fun Pet.approach(w:Wish){
        waitFor{life.visits.watching}
        check(expression.act==Act.NOTICE)
        waitFor{invite}
        check(invitation?.wish==w){"${invitation?.wish} expected $w"}
        waitFor{settled}
        check(life.hint.isNotEmpty())
    }
    with(pet("cling",style=13)){
        approach(Wish.CHEEK)
        check(expression.act==Act.PRESS)
        val moodBefore=life.happy
        touch()
        check(!invite && life.touched && life.happy>moodBefore)
        check(life.visits.answered==1 && life.interaction==0)
        waitFor{mood==Mood.ROAM}
        waitFor{invite}
        check(invitation?.wish!=Wish.CHEEK)
        later()
        check(!invite && mood==Mood.ROAM)
        repeat(1850){step(1f/60)}
        check(!invite)
        release()
    }
    with(pet("memory",-10)){
        startLesson(Cue.ROLL,true)
        stroke(StrokeKey.RIGHT);bind()
        stroke(StrokeKey.RIGHT)
        waitFor{life.rolls==1}
        life.cancel()
        release()
    }
    with(Pet(ctx,ctx.getSharedPreferences("memory",0),true)){
        roll={0}
        approach(Wish.TURN)
        check(expression.act==Act.OFFER && life.interaction==10)
        check(canInput)
        val at=Site(swim.x,swim.y,swim.z)
        reply()
        repeat(420){step(1f/60)}
        check(abs(swim.x-at.x)<.002f && abs(swim.z-at.z)<.002f && life.visits.answered==0)
        stroke(StrokeKey.RIGHT,tracked=true)
        check(!invite && mood==Mood.ROLL && life.visits.answered==0)
        waitFor(3){life.rolls==2}
        check(life.visits.answered==1 && life.interaction==20)
        startLesson(Cue.ROLL,true)
        stroke(StrokeKey.LEFT);bind()
        check(life.visits.favorite(life)==null && life.visits.plan(life).wish!=Wish.TURN)
        release()
    }
    with(Pet(ctx,ctx.getSharedPreferences("memory",0),true)){
        check(life.visits.answered==1 && life.visits.favorite(life)==null)
    }
    with(pet("shy",-7,29)){
        approach(Wish.CHEEK)
        waitFor{checkingIn}
        check(expression.act==Act.ASK)
        waitFor{!invite}
        check(life.visits.answered==0 && life.interaction==0 && !life.touched && life.happy==29)
    }
    with(pet("hungry",hunger=86)){
        approach(Wish.FOOD)
        reply()
        waitFor{mood==Mood.ROAM}
        check(life.hunger==60 && life.interaction==0 && life.visits.answered==1)
    }
    with(pet("duet")){
        life.chorus=true
        approach(Wish.DUET)
        reply()
        repeat(3){waitFor{life.waiting};touch()}
        check(life.finish && life.visits.answered==1 && life.interaction==0)
    }
    with(pet("offline")){
        check(life.visits.answered==0)
        fun pause(){repeat(1850){step(1f/60);check(!invite && !life.visits.watching)}}
        life.folded=false;pause()
        life.folded=true;life.quiet=true;pause()
        life.quiet=false;life.g.sick=true;pause()
        life.g.sick=false;startLesson(Cue.WAVE,true);pause()
        stroke(StrokeKey.RIGHT);bind();pause()
        openOrders();pause()
        life.cancel();life.input="1";pause()
        life.clearInput();guided=true;pause()
    }
    with(pet("choice")){
        val l=life
        check(l.signals.bind(Cue.WAVE,"1") && l.signals.bind(Cue.CLAP,"2") && l.signals.bind(Cue.ROLL,"3"))
        for(c in l.signals.tasks)repeat(3){l.signals.arrived(c)}
        l.g.style=-11
        check(l.visits.plan(l).wish==Wish.TURN)
        l.visits.trained(Cue.WAVE)
        check(l.visits.plan(l).wish==Wish.RETURN)
        l.hunger=89
        approach(Wish.MEAL)
        check(canInput && l.interaction==0)
        stroke(StrokeKey.LEFT,tracked=true)
        waitFor{l.mealsOnCue==1}
        check(l.visits.answered==1 && l.interaction==10)
    }
    println("Invitations passed: six wishes, personality, mood, delayed replies, memory, ignored visit, refusal cooldown, rebind, double scoring and protected activities")
}
