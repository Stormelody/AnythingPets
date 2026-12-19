package com.ikuka.tide.content

fun main(){
    val ctx=android.content.Context()
    val db=ctx.getSharedPreferences("companion",0)
    db.edit().putBoolean("admitted",true).putBoolean("met",true)
        .putInt("obeyClap",3).putInt("obeyWave",4).putInt("motionCLAP",12)
        .putInt("motionWAVE",4).putInt("successWAVE",3).putInt("successCLAP",3).apply()
    fun Pet.until(ready:()->Boolean){
        repeat(1500){if(ready())return;step(.02f)}
        error("Stalled at $mood / ${life.feedback}")
    }
    with(Pet(ctx,db,false)){
        val l=life
        check(l.interaction==70 && l.signals.known.size==2 && l.learn[Cue.ROLL]==0)
        startLesson(Cue.ROLL,true)
        stroke(StrokeKey.LEFT);stroke(StrokeKey.RIGHT);stroke(StrokeKey.LIFT);bind()
        check(!l.recording && l.signals.code(Cue.ROLL)=="231")
        l.comfort(training=true)
        check(!l.touched)
        openOrders()
        check(l.freeOrders && training==null)
        stroke(StrokeKey.LEFT,tracked=true)
        repeat(120){step(.02f)}
        check(l.input.isEmpty() && l.interaction==70)
        stroke(StrokeKey.LEFT,tracked=true)
        stroke(StrokeKey.RIGHT)
        repeat(120){step(.02f)}
        stroke(StrokeKey.CLAP)
        check(l.input=="23" && l.calls==4 && l.interaction==70)
        roll={0}
        stroke(StrokeKey.LIFT)
        until{turning}
        repeat(70){step(.02f)}
        check(expression.spiral < -3f && expression.lag>0 && l.interaction==70)
        release()
    }
    with(Pet(ctx,db,false)){
        val l=life
        check(!l.freeOrders && l.interaction==70 && l.rolls==0)
        openOrders()
        fun turn(){stroke(StrokeKey.LEFT);stroke(StrokeKey.RIGHT);stroke(StrokeKey.LIFT)}
        l.happy=15;l.g.brain=10;roll={99}
        repeat(2){
            turn()
            check(l.retrying && l.interaction==70 && l.rolls==0 && l.feedback.contains("心情"))
            turn()
            check(l.input.isEmpty())
            until{!l.retrying}
        }
        check(l.odds(Cue.ROLL)==100)
        repeat(4){i->
            if(i==1)roll={0}
            if(i==3){l.g.brain=10;l.happy=14;roll={99}}
            val brain=l.g.brain
            turn()
            check(mood==Mood.ROLL)
            until{turning}
            repeat(125){turn();step(.02f)}
            check(l.rolls==i && l.interaction==70+i*10)
            until{mood==Mood.ROAM}
            check(l.g.brain==brain+2 && l.rolls==i+1 && l.interaction==80+i*10)
            check(l.calls==4 && l.mealsOnCue==3 && l.windowCalls==0)
        }
        stroke(StrokeKey.CLAP)
        until{mood==Mood.ROAM}
        l.hunger=70
        stroke(StrokeKey.LIFT);stroke(StrokeKey.LEFT)
        until{mood==Mood.ROAM}
        check(l.calls==5 && l.mealsOnCue==4 && l.interaction==130 && l.freeOrders)
        l.cancel()
        windowTrip()
        until{l.knocking}
        openOrders()
        check(!l.freeOrders && l.knocking && !l.showAnswer && training==Cue.WAVE)
        stroke(StrokeKey.LEFT)
        check(l.knocking && l.interaction==130 && mood==Mood.ROAM)
        l.cancel()
        l.endTrip()
        startLesson(Cue.ROLL,true)
        stroke(StrokeKey.RIGHT);bind()
        check(l.learn[Cue.ROLL]==0 && !l.freeOrders && l.interaction==130)
        roll={0};stroke(StrokeKey.RIGHT)
        until{turning}
        repeat(70){step(.02f)}
        check(expression.spiral>3f && expression.lag<0)
        until{mood==Mood.ROAM}
        release()
    }
    val saved=Pet(ctx,db,false).life
    check(saved.interaction==140 && saved.rolls==5 && saved.signals.code(Cue.ROLL)=="3")
    check(Pet(ctx,ctx.getSharedPreferences("expedition",0),true).life.rolls==0)
    println("Free orders: 2.1 migration, tap recovery, hand timeout, refusal, both spin directions, delayed reward, interruption, mastery, replay and profiles passed")
}
