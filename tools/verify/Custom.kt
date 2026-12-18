package com.ikuka.tide.content

fun main(){
    val r=PalmReader()
    fun hand(t:Float,x:Float=0f,y:Float=0f,g:Float?=null,side:Int=1)=r.sample(t,side,x,y,g)
    check(hand(0f)==null && hand(.09f,.025f,.01f)==null)
    check(hand(.2f,y=.13f)==StrokeKey.LIFT)
    check(hand(.5f,y=.33f)==null && hand(.6f,y=.12f)==null)
    check(hand(.99f,y=.27f)==StrokeKey.LIFT)
    check(hand(1.4f,x=-.18f,y=.27f)==StrokeKey.LEFT)
    check(hand(1.7f,x=.01f,y=.27f)==StrokeKey.RIGHT)
    check(hand(2f,g=.3f)==null && hand(2.2f,g=.08f)==StrokeKey.CLAP)
    check(hand(2.7f,g=.07f)==null && hand(3f,x=.55f,side=-1)==null)
    check(hand(3.4f,x=.9f,side=1)==null)
    val ctx=android.content.Context()
    val db=ctx.getSharedPreferences("companion",0)
    db.edit().putBoolean("admitted",true).putBoolean("met",true).apply()
    val k=Cue.WAVE
    val p=Pet(ctx,db,false)
    with(p){
        val l=life
        val s=l.signals
        startLesson(k,true)
        bind();check(l.recording)
        stroke(StrokeKey.LEFT);stroke(StrokeKey.CLAP)
        bind();check(!l.recording && s.code(k)=="24" && l.interaction==0)
        check(!s.bind(Cue.CLAP,"24") && !s.bind(Cue.CLAP,"2") && !s.bind(Cue.CLAP,"243"))
        check(s.bind(Cue.CLAP,"23"))
        check(!s.bind(k,"") && !s.bind(k,"555") && !s.bind(k,"11111"))
        check(s.chance(k,15,10,false)<s.chance(k,15,75,false))
        check(s.chance(k,15,55,false)<s.chance(k,65,55,false))
        l.happy=17;l.g.brain=12
        roll={99}
        fun repeatAction(){stroke(StrokeKey.LEFT);stroke(StrokeKey.CLAP)}
        repeat(2){
            repeatAction()
            check(mood==Mood.ROAM && l.interaction==0 && l.learn[k]==0 && l.feedback.contains("心情"))
            repeat(55){step(.016f)}
        }
        check(l.odds(k)==100)
        roll={0}
        repeat(3){i->
            repeatAction()
            check(mood==Mood.COME && l.interaction==10*i)
            repeat(1200){step(.016f)}
            check(mood==Mood.ROAM && l.learn[k]==i+1 && l.interaction==10*(i+1))
        }
        l.g.brain=0;l.happy=0;roll={99}
        check(l.odds(k)==100)
        repeatAction();repeat(1250){step(.016f)}
        check(l.interaction==40 && l.learn[k]==3)
        startLesson(k,true);repeatAction();bind();check(l.learn[k]==3)
        startLesson(k,true);stroke(StrokeKey.RIGHT);bind()
        check(l.learn[k]==0 && l.interaction==40 && s.code(Cue.CLAP)=="23")
        release()
    }
    val restored=Pet(ctx,db,false)
    check(restored.life.signals.code(k)=="3" && restored.life.learn[k]==0 && restored.life.interaction==40)
    println("Custom mappings: strokes, jitter, hand changes, conflicts, mood, intelligence, refusal, mastery, new gesture and restart passed")
}
