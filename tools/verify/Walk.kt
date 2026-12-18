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
            meet()
            check(!catalog && !life.admitted && kotlin.math.hypot(swim.x,swim.z)<2f)
            touch()
            check(mood==Mood.NAP)
            val initial=life.hunger
            life.reroll()
            val second=life.hunger
            check(initial!=second && life.rolled)
            life.reroll()
            check(life.hunger==second)
            begin()
            life.reroll()
            check(life.admitted && life.hunger==second)
            repeat(100){step(.016f)}
            check(mood==Mood.NAP)
            touch();touch()
            until{mood==Mood.ROAM}
            repeat(14*run){step(.016f)}
            check(!canGesture(Cue.WAVE))
            action(Mood.EAT)
            until{mood==Mood.ROAM}
            check(teachingWave && life.tasted && !canGesture(Cue.CLAP))
            wave()
            check(life.responded && !canGesture(Cue.WAVE))
            repeat(515){step(.016f)}
            life.reward()
            check(life.learn[Cue.WAVE]==0 && !life.responded)
            repeat(3){
                wave()
                repeat(80){step(.016f)}
                check(mood==Mood.ROAM)
                life.reward()
                repeat(53){step(.016f)}
            }
            wave()
            until{settled}
            check(life.g.recall && canGesture(Cue.RUB) && !canGesture(Cue.WAVE))
            touch();repeat(20){step(.016f)};touch()
            check(life.touched)
            until{mood==Mood.ROAM}
            windowTrip()
            until{life.knocking}
            check(Cue.entries.none { canGesture(it) })
            life.greet()
            until{mood==Mood.ROAM}
            song()
            until{life.waiting}
            until{!life.waiting}
            check(!canGesture(Cue.CLAP) && life.beats==0)
            repeat(3){until{life.waiting};check(canGesture(Cue.CLAP));touch();touch()}
            check(life.finish && life.power==100 && life.cm==150)
            silence();life.magic(Spell.DEEP,false)
            until{mood==Mood.ROAM}
            repeat(350){step(.016f)}
            check(abs(length-1.5f)<.001f)
            finishTour()
            if(run==0){
                repeat(4000){step(.016f)}
                check(farewell && life.visit==null && !invite && !life.knocking)
            }
            farewell=false
            action(Mood.EAT);action(Mood.EAT);until{mood==Mood.ROAM}
            check(life.tasted)
        }
        home.choose(false)
        check(home.pet.life.cm==30 && home.pet.catalog)
        home.choose(true)
        check(home.pet.life.cm==150 && !home.pet.catalog && home.pet.life.chorus)
    }
    variations(ctx)
    println("36 complete simulated runs: adoption, wake, lessons, recall, pat, help, song, deep, meal, profile recovery")
}

// Tapping twice repeatedly should not just restart the same idle loop.
private fun variations(ctx:android.content.Context){
    val home=Nursery(ctx)
    home.choose(true,true)
    with(home.pet){
        begin();touch();until{mood==Mood.ROAM}
        finishTour()
        val pats=mutableListOf<Act>()
        val calls=mutableListOf<Act>()
        val spots=mutableListOf<Act>()
        val songs=mutableListOf<Act>()
        var height=0f
        var bank=0f
        var look=0f
        fun observe(n:Int){
            repeat(n){
                step(.016f)
                with(expression){
                    height=maxOf(height,abs(lift))
                    bank=maxOf(bank,abs(this.bank))
                    look=maxOf(look,abs(bend))
                    check(arrayOf(lift,bend,nod,front,bank,fan,spiral).all{it.isFinite()})
                }
            }
        }
        repeat(3){
            action(Mood.COME);until{settled}
            calls+=expression.act
            observe(97)
            touch();observe(30);touch();observe(6)
            pats+=expression.act
            observe(140)
            until{mood==Mood.ROAM}
        }
        life.hunger=70
        repeat(2){
            action(Mood.EAT);until{settled}
            spots+=expression.act
            until{mood==Mood.ROAM}
        }
        song()
        repeat(3){
            until{life.waiting};songs+=expression.act;observe(65);touch()
        }
        println("Motion samples: $calls $pats $spots $songs. Max lift=$height bank=$bank bend=$look")
        check(calls.toSet()==setOf(Act.BRAKE,Act.TURN_CHEEK,Act.PRESENT))
        check(pats.toSet().size==3 && calls.toSet().size==3 && spots.toSet().size==2 && songs.toSet().size==3)
        check(height>.05f && bank>.8f && look>.2f)
    }
}
