package com.ikuka.tide.content

fun main(){
    val ctx=android.content.Context()
    val slot=ctx.getSharedPreferences("expedition",0)
    val other=ctx.getSharedPreferences("companion",0)
    slot.edit().putBoolean("admitted",true).putBoolean("met",true).putInt("meals",1).apply()
    slot.edit().putInt("obeyClap",1).putInt("cueCLAP",3).apply()
    val p=Pet(ctx,slot,true)
    p.startLesson(Cue.WAVE,true)
    p.stroke(StrokeKey.LEFT);p.stroke(StrokeKey.RIGHT);p.bind()
    p.roll={0}
    p.stroke(StrokeKey.LEFT);p.stroke(StrokeKey.RIGHT)
    repeat(700){p.step(.02f)}
    check(p.life.learn[Cue.WAVE]==1 && p.mood==Mood.ROAM)
    p.finishTour()
    check(p.canResume)
    p.release()
    val resumed=Pet(ctx,slot,true)
    check(!resumed.guided && resumed.canResume)
    resumed.resumeTour()
    check(resumed.guided && resumed.targetCue==Cue.WAVE && resumed.life.learn[Cue.WAVE]==1)
    resumed.release()
    val back=Pet(ctx,slot,true)
    check(back.guided && back.life.learn[Cue.WAVE]==1)
    val song=back.duet
    song.answer(0,10f);song.answer(1,12.25f);song.answer(2,15.75f)
    val expected=Rhythm(2250,3500)
    check(song.saved==expected)
    check(kotlin.math.abs(expected.at(2)-5.75f)<.00001f)
    song.answer(0,16f);song.answer(1,21f)
    check(Duet(slot).saved==expected && Duet(other).saved==null)
    check(!Pet(ctx,other,false).canResume)
    back.finishTour()
    val size=back.life.cm
    back.replay()
    val played=mutableListOf<Int>()
    repeat(800){frame->
        back.step(.02f)
        if(back.sung>played.size)played.add(frame*20)
    }
    check(played.size==3)
    for(i in 1..2) check(kotlin.math.abs((played[i]-played[0])-expected.at(i)*1000)<21)
    println("Playback times at 50 Hz in ms: $played")
    check(!back.replaying && back.life.cm==size && back.life.learn[Cue.WAVE]==1)
    back.replay();back.stopReplay()
    check(!back.replaying && back.mood==Mood.ROAM)
    println("Resume, motion binding, save isolation, rhythm timing, interruption and no extra growth OK")
}
