package com.ikuka.tide.content
import android.content.SharedPreferences
internal class Inputs(val pet:Pet)
fun main(){
    var t=100000000L
    val sim=SharedPreferences()
    with(Life(sim,0,true){t}){
        reroll();val a=g.brain;reroll();check(g.brain==a)
        admit()
        lesson=Cue.WAVE;signal(Cue.WAVE);tick(8.1f,false);reward()
        check(learn[Cue.WAVE]==0)
        repeat(3){signal(Cue.WAVE);reward();reward()}
        check(learn[Cue.WAVE]==3 && cm==90 && lesson==null)
        var action:Mood?=null
        perform={action=it};signal(Cue.WAVE);check(action==Mood.COME)
        recalled();check(cm==110)
        head();tick(.2f,false);head();comfort();check(cm==125)
        marks[Place.WINDOW]=Point(.3f,.1f,-1.7f)
        go(Place.WINDOW);onSite=true;discover(Place.WINDOW);tick(2f,true);check(knocking)
        greet();greet();check(g.windows==1 && !knocking)
        sing();sing();check(cm==150 && power==100 && chorus)
        magic(Spell.DEEP,false);check(spell==Spell.DEEP);clearSpell()
        magic(Spell.POOL,false);check(spell==null && page==2)
        magic(Spell.SEA,true);tick(12.1f,true);check(spell==null)
        println("Expedition: recall, pat, window, song -> $cm cm, power=$power")
    }
    with(Life(sim,0,true){t}){
        check(admitted && rolled && cm==150 && g.windows==1 && learn[Cue.WAVE]==3 && marks.isEmpty())
        lesson=Cue.CLAP;repeat(3){signal(Cue.CLAP);reward()};var action:Mood?=null
        perform={action=it};signal(Cue.CLAP);check(action==Mood.EAT)
    }
    for(n in 1..3){
        val db=SharedPreferences()
        val days=listOf(0,30,20,14)[n]
        for(day in 1..days){
            with(Life(db,0,false){t}){
                if(day==1)admit()
                check(cm<150)
                meal()
                if(n>1)comfort()
                if(n>2)slept()
                val before=g.millimetres
                repeat(20){meal()}
                check(g.millimetres==before)
                if(day==days) check(cm==150)
            }
            t+=86400000L
        }
        println("$n care types: adult in $days care days")
    }
    val db=SharedPreferences()
    with(Life(db,0,false){t}){admit();hunger=99;g.hp=80;save()}
    t+=86400000L*8
    with(Life(db,0,false){t}){
        check(g.hp==32 && g.sick && cm==30);slept();check(!g.sick)
        val mm=g.millimetres
        t-=86400000L*9
        slept();check(g.millimetres==mm)
    }
    println("Persistence, expiration, double claims, both cues, illness and offline cap passed")
}
