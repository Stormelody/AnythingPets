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
            val steps=listOf(Cue.WAVE to StrokeKey.CLAP,Cue.CLAP to StrokeKey.LIFT)
            roll={if(run%2==0)99 else 0}
            val order=if(run%3==0)steps else steps.reversed()
            for((k,key) in order){
                startLesson(k,true)
                stroke(key)
                bind()
                check(life.signals.code(k)==key.digit.toString())
                val old=life.interaction
                stroke(StrokeKey.LEFT)
                check(mood==Mood.ROAM && life.interaction==old)
                repeat(3){i->
                    stroke(key)
                    if(mood==Mood.ROAM){
                        check(life.interaction==old+i*10 && life.odds(k)==100)
                        repeat(65){step(.016f)}
                        stroke(key)
                    }
                    check(mood==(if(k==Cue.CLAP)Mood.EAT else Mood.COME))
                    check(life.interaction==old+i*10)
                    until{settled}
                    check(life.learn[k]==i+1 && life.interaction==old+(i+1)*10)
                    if(!canPat)until{mood==Mood.ROAM}
                }
            }
            check(life.calls==3 && life.mealsOnCue==3 && life.g.recall && canPat)
            val wasNear=settled
            touch();repeat(if(run==0)900 else 20){step(.016f)}
            check(firstPat && !life.touched && (!wasNear || settled))
            touch()
            check(life.touched)
            until{mood==Mood.ROAM}
            windowTrip()
            until{life.knocking}
            if(run==0){ repeat(1200){step(.016f)};check(life.knocking) }
            stroke(StrokeKey.LIFT)
            check(life.knocking && life.interaction==60 && !life.showAnswer && life.feedback.contains("开饭"))
            val startX=swim.x
            val startZ=swim.z
            stroke(StrokeKey.CLAP)
            check(life.windowCalls==0 && life.interaction==60)
            repeat(36){step(.016f)}
            check(life.interaction==60 && !settled)
            until{settled}
            check(kotlin.math.hypot(swim.x-startX,swim.z-startZ)>.85f)
            check(life.windowCalls==1 && life.interaction==70 && tested)
            until{mood==Mood.ROAM}
            song()
            until{life.waiting}
            until{!life.waiting}
            check(!life.waiting && life.beats==0)
            repeat(3){until{life.waiting};touch();touch()}
            check(life.finish && life.power==100 && life.cm==150 && life.interaction==70)
            silence();life.magic(Spell.DEEP,false)
            until{mood==Mood.ROAM}
            repeat(350){step(.016f)}
            check(abs(length-1.5f)<.001f)
            finishTour()
            if(run==0){
                replay()
                for(i in 1..3){
                    until{sung==i}
                    check(expression.act==listOf(Act.LOW,Act.HIGH,Act.TRILL)[i-1])
                }
                until{!replaying}
                check(farewell && life.beats==3)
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
        check(home.pet.life.cm==150 && !home.pet.catalog && home.pet.life.chorus && home.pet.life.interaction==70)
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
