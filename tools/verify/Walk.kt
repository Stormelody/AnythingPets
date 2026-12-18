package com.ikuka.tide.content
import kotlin.math.abs
private fun Pet.until(condition:()->Boolean){
    repeat(90*25){
        if(condition())return
        step(1/90f)
        check(swim.x.isFinite() && swim.y.isFinite() && swim.z.isFinite())
    }
    error("Stalled at $mood / ${life.hint} / ${life.cm}")
}
fun main(){
    val ctx=android.content.Context()
    val home=Nursery(ctx)
    repeat(36){run->
        home.choose(true,true)
        with(home.pet){
            check(catalog && life.cm==30)
            begin()
            repeat(100){step(.016f)}
            check(mood==Mood.NAP)
            touch();touch()
            until{mood==Mood.ROAM}
            repeat(14*run){step(.016f)}
            life.lesson=Cue.WAVE
            repeat(3){
                life.signal(Cue.WAVE)
                repeat(80){step(.016f)}
                check(mood==Mood.ROAM)
                life.reward()
                repeat(53){step(.016f)}
            }
            life.signal(Cue.WAVE)
            until{settled}
            check(life.g.recall)
            touch();repeat(20){step(.016f)};touch()
            check(life.touched)
            until{mood==Mood.ROAM}
            windowTrip()
            until{life.knocking}
            life.greet()
            until{mood==Mood.ROAM}
            song()
            repeat(3){until{life.waiting};touch();touch()}
            check(life.finish && life.power==100 && life.cm==150)
            silence();life.magic(Spell.DEEP,false)
            until{mood==Mood.ROAM}
            repeat(350){step(.016f)}
            check(abs(length-1.5f)<.001f)
            life.clearSpell()
            action(Mood.EAT);action(Mood.EAT);until{mood==Mood.ROAM}
            check(life.tasted)
        }
        home.choose(false)
        check(home.pet.life.cm==30 && home.pet.catalog)
        home.choose(true)
        check(home.pet.life.cm==150 && !home.pet.catalog && home.pet.life.chorus)
    }
    println("36 complete simulated runs: adoption, wake, lessons, recall, pat, help, song, deep, meal, profile recovery")
}
