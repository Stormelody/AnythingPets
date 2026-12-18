package com.ikuka.tide.content

// Deliberately interrupt travel, issue commands when unavailable and spam
// both input paths. No direct calls to the scoring function in this suite.
fun main(){
    val ctx=android.content.Context()
    val db=ctx.getSharedPreferences("companion",0)
    db.edit().putBoolean("admitted",true).putBoolean("met",true)
        .putInt("motionCLAP",4).putInt("motionWAVE",1)
        .putInt("successCLAP",3).putInt("successWAVE",3).putInt("hunger",6).apply()
    fun Pet.until(done:()->Boolean){
        repeat(1900){if(done())return;step(.016f)}
        error("Stalled: $mood / ${life.hint}")
    }
    val before=Pet(ctx,db,false)
    before.stroke(StrokeKey.CLAP)
    check(before.mood==Mood.ROAM && before.life.interaction==0)
    before.stroke(StrokeKey.LIFT)
    before.step(.016f)
    check(!before.settled && before.life.interaction==0)
    before.release()
    val p=Pet(ctx,db,false)
    with(p){
        check(life.interaction==0)
        action(Mood.COME)
        until{mood==Mood.ROAM}
        check(life.interaction==0)
        life.hunger=70
        action(Mood.EAT)
        until{mood==Mood.ROAM}
        check(life.interaction==0)
        stroke(StrokeKey.CLAP)
        repeat(99){stroke(StrokeKey.CLAP);stroke(StrokeKey.LIFT)}
        check(life.interaction==0)
        until{settled}
        check(life.interaction==10)
        until{mood==Mood.ROAM}
        life.g.sick=true
        stroke(StrokeKey.LIFT)
        check(mood==Mood.ROAM && life.interaction==10)
        life.g.sick=false
        repeat(5){index->
            stroke(StrokeKey.LIFT)
            repeat(99){stroke(StrokeKey.CLAP);stroke(StrokeKey.LIFT)}
            until{settled}
            check(life.calls==index+1 && life.interaction==(index+2)*10)
            until{mood==Mood.ROAM}
        }
        song()
        repeat(3){until{life.waiting};touch()}
        check(life.interaction==60)
        release()
    }
    check(Pet(ctx,db,false).life.interaction==60)
    check(Pet(ctx,ctx.getSharedPreferences("expedition",0),true).life.interaction==0)
    println("Command tests passed: interrupted, full, sick, direct actions, duplicate commands, song, repeated orders, restart and slot isolation")
}
