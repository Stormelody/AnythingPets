package com.ikuka.tide.content

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.util.Log
import androidx.compose.runtime.*
import com.ikuka.tide.R
import kotlin.math.*

internal enum class Mood { NAP, WAKE, ROAM, COME, EAT, REST }
internal data class Pose(val x:Float, val y:Float, val z:Float, val yaw:Float, val pitch:Float, val roll:Float)
private fun ease(t:Float)=t.coerceIn(0f,1f).let {it*it*(3-2*it)}
internal class Nursery(private val ctx:Context){
    private val prefs=ctx.getSharedPreferences("profiles",0)
    var pet by mutableStateOf(load(prefs.getBoolean("fast",true)))
        private set
    var tracker=Inputs(pet)
    private fun slot(fast:Boolean)=ctx.getSharedPreferences(if(fast)"expedition" else "companion",0)
    private fun load(fast:Boolean)=Pet(ctx,slot(fast),fast)
    fun choose(fast:Boolean,clear:Boolean=false){
        if(fast==pet.life.fast && !clear)return
        pet.release()
        if(clear)slot(fast).edit().clear().apply()
        prefs.edit().putBoolean("fast",fast).apply()
        pet=load(fast)
        tracker=Inputs(pet)
    }
}
internal class Pet(context:Context,private val memory:android.content.SharedPreferences,fast:Boolean){
    private val sound=SoundPool.Builder().setMaxStreams(3).setAudioAttributes(
        AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).build()).build()
    private val call=sound.load(context,R.raw.call,1)
    private val close=sound.load(context,R.raw.nuzzle,1)
    private val drop=sound.load(context,R.raw.drop,1)
    private var feeds=memory.getInt("meals",0).coerceIn(0,24)
    val life=Life(memory,feeds,fast)
    var catalog by mutableStateOf(!life.admitted)
    var pageIndex by mutableIntStateOf(0)
    var confirm by mutableStateOf(false)
    var guided by mutableStateOf(fast && !memory.getBoolean("completed",false))
    var farewell by mutableStateOf(false)
    fun finishTour(){
        farewell=life.spell!=null
        if(life.singing)silence()
        life.clearSpell()
        life.cancel()
        guided=false
        life.folded=true
        memory.edit().putBoolean("completed",true).apply()
    }
    private var responding=false
    private var knockAt=0f
    fun windowTrip(){
        if(mood!=Mood.ROAM)return
        val pt=ahead(1.72f,.10f,.36f)
        life.apply{
            marks.putIfAbsent(Place.WINDOW,Point(pt.x,pt.y,pt.z))
            folded=true;quiet=false;go(Place.WINDOW)
        }
    }
    fun meet(){
        if(life.admitted){begin();return}
        val entry=ahead(kotlin.random.Random.nextInt(82,112)*.01f,.055f,kotlin.random.Random.nextInt(-17,12)*.01f)
        swim.x=entry.x;swim.y=entry.y;swim.z=entry.z
        catalog=false;life.folded=true
    }
    fun begin(){
        if(!life.admitted){
            if(catalog)meet()
            life.admit()
        }
        catalog=false;life.folded=true
    }
    private val known get()=feeds>=3 || life.learn[Cue.WAVE]==3
    private var previousPat=0f
    var bite=0f
    var bank=0f
    var breath=0f
    var roamingWide by mutableStateOf(false)
    private val adultSize get()=life.cm/100f
    var length=adultSize
    var mood by mutableStateOf(if(memory.getBoolean("met",false)) Mood.ROAM else Mood.NAP)
        private set
    private var clock=0f
    private var age=0f
    val swim=Swim(adultSize)
    private var arrivedAt=-1f
    private var target:Site?=null
    private var stop:Site?=null
    var handSite:Site?=null
    var faceYaw=0f
    var view=Site(0f,0f,0f)
    fun ahead(d:Float,y:Float,x:Float=0f)=Site(view.x+d*sin(faceYaw)+x*cos(faceYaw),view.y+y,view.z-d*cos(faceYaw)+x*sin(faceYaw))
    var settled by mutableStateOf(false)
    private var asked=false
    val canTouch get()=mood==Mood.ROAM || (mood==Mood.COME && settled)
    private var nextSong=16f
    private var interval=0f
    private var glow=0f
    var ring=0f
    var invite by mutableStateOf(false)
    private var nextInvite=32f
    private var realm:Spell?=null
    private var garden=Site(0f,0f,0f)
    fun song(){
        if(mood==Mood.COME && (invite || settled)){
            life.folded=true;life.quiet=false;life.cancel()
            invite=false
            life.apply {singing=true;beats=0;finish=false;waiting=false;hint=""}
            interval=.6f
            return
        }
        if(mood!=Mood.ROAM)return
        life.apply { cancel();endTrip();clearSpell();folded=true;quiet=false;singing=true;beats=0;finish=false;waiting=false;hint="" }
        interval=.65f
        action(Mood.COME)
    }
    fun silence(){
        life.apply { singing=false;waiting=false;finish=false;hint="" }
        glow=0f;ring=0f
    }
    private fun answer(){
        val l=life
        if(!l.singing || !l.waiting)return
        l.waiting=false;l.beats++
        play(close,.74f,.87f+.12f*l.beats)
        l.heartTime=1.7f
        glow=0f
        interval=1.4f
        if(l.beats==3){
            l.finish=true
            l.sing()
        }
    }
    var phase=0f
    var curl=if(mood==Mood.NAP) 1f else 0f
    var eye=1f-curl
    var stroke=.1f
    var food=0f
    var joy=0f
    val scale get()=distanceScale(length)
    var pose=Pose(0f,0f,0f,0f,0f,0f)
    val expression=Expression()
    private var softNod=0f
    private var softRoll=0f
    private var softEye=1f-curl
    private var atRest=0f
    private fun updatePose(nod:Float=0f){
        val s=scale
        val h=swim.yaw
        val bob=(.009f+.015f*atRest)*sin(clock*1.52f)*s
        val sway=atRest*.014f*s*cos(1.17f*clock)
        val rock=atRest*.095f*sin(clock*1.3f)
        val ex=expression
        val push=s*ex.front
        val dx=ex.lateral*s*cos(faceYaw)+push*sin(faceYaw)
        val dz=ex.lateral*s*sin(faceYaw)-push*cos(faceYaw)
        pose=Pose((swim.x+sway+dx+.27f*length*cos(h+rock)-.04f)/s,
            (swim.y+bob+ex.lift*s-.27f*length*sin(swim.tilt))/s,(swim.z+dz-.27f*length*sin(h+rock))/s,(h+rock)*57.29578f,0f,0f)
        swim.spine(length,curl,nod,ex.bend)
    }
    init {
        life.echo=::answer
        life.homecoming={ action(Mood.COME) }
        life.perform={ next ->
            if(mood==Mood.ROAM && !life.singing){
                responding=next==Mood.COME && life.learn[Cue.WAVE]==3 && !life.knocking
                action(next)
            } else life.note("等它游回来再试")
        }
        Log.i("Whale","restored mood=$mood feeds=$feeds size=$length") }
    private fun play(id:Int,volume:Float,rate:Float=1f){
        val dx=swim.x-view.x; val dz=swim.z-view.z
        val dist=max(.35f,sqrt(dx*dx+dz*dz+(swim.y-view.y).pow(2)))
        val pan=((dx*cos(faceYaw)+dz*sin(faceYaw))/dist).coerceIn(-.8f,.8f)
        val level=volume/(1f+.6f*max(0f,dist-.55f))
        sound.play(id,level*(1f-max(0f,pan)),level*(1f+min(0f,pan)),1,0,rate)
    }
    fun release(){life.save();sound.release()}
    // Only the gesture being taught can change the lesson. Incidental motion
    // must not replace the active task or cancel a visit to the window.
    val teachingWave get()=guided && !catalog && life.tasted && mood==Mood.ROAM &&
        !life.g.recall && !life.singing && life.spell==null
    fun canGesture(c:Cue):Boolean {
        if(catalog || farewell || !canTouch || life.spell!=null)return false
        if(life.singing)return c==Cue.CLAP && life.waiting
        if(!guided)return c==Cue.RUB || mood==Mood.ROAM
        return when(c){
            Cue.WAVE -> teachingWave && !life.responded
            Cue.RUB -> life.g.recall && !life.touched
            Cue.CLAP -> false
        }
    }
    fun wave(){
        if(!canGesture(Cue.WAVE))return
        if(guided && life.learn[Cue.WAVE]!=3) life.lesson=Cue.WAVE
        life.signal(Cue.WAVE)
        if(guided) life.folded=true
    }
    fun touch(){
        if(catalog || farewell || !life.admitted)return
        if(life.singing)answer() else if(mood==Mood.NAP) action(Mood.WAKE) else if(canTouch && (!guided || life.g.recall && !life.touched)) life.head()
    }
    fun action(to:Mood){
        if(mood==Mood.NAP && to!=Mood.WAKE) return
        if(mood!=Mood.ROAM && mood!=Mood.NAP) return
        if(mood==Mood.ROAM && to!=Mood.COME && to!=Mood.EAT && to!=Mood.REST) return
        if(life.g.sick && to==Mood.COME && !life.singing){
            life.curious=2f;life.note("它有点虚弱，喂食或哄它睡一觉");responding=false;handSite=null;return
        }
        if(to==Mood.EAT && life.hunger<10){life.note("它吃饱了，陪它玩一会儿吧");return}
        life.endTrip()
        if(to!=Mood.COME)handSite=null
        if(to==Mood.COME) roamingWide=false
        enter(to)
    }
    private fun enter(next:Mood){
        mood=next
        if(next!=Mood.COME)invite=false
        settled=false
        arrivedAt=-1f
        val s=scale
        target=when(next){
            Mood.COME->if(life.singing || invite)swim.stage(length,ahead(.745f*s,.015f*s),faceYaw)
                else handSite?:swim.stage(length,ahead(.78f*s,.025f*s,-.07f*s),faceYaw)
            Mood.EAT->ahead(.895f*s,.038f*s,-.032f*s)
            Mood.REST->ahead(.96f*s,.058f*s)
            else->null
        }
        handSite=null
        age=0f
        when(next){
            Mood.WAKE -> memory.edit().putBoolean("met",true).apply()
            Mood.COME -> play(drop,.32f,.8f)
            Mood.EAT -> {
                play(drop,.65f)

            }
            Mood.ROAM -> {nextSong=clock+17f;nextInvite=clock+36f+clock%17f;responding=false}
            Mood.NAP -> life.slept()
            else -> {}
        }
        Log.i("Whale","state=$mood feeds=$feeds")
    }
    fun step(dt:Float){
        if(catalog)return
        clock+=dt
        if(mood!=Mood.NAP)life.advance(dt)
        if(life.admitted)life.tick(dt,mood==Mood.ROAM && !farewell)
        bite=0f
        breath=0f
        bank=.13f*sin(clock*.91f)
        val old=age
        age+=dt
        food=0f
        joy=0f
        val t=age
        val blink=1f-exp(-((clock%6.8f-4.8f)*13f).pow(2))
        eye=blink
        val s=scale
        var nod=.057f*sin(clock*1.4f+.4f)
        val l=life
        val wide=roamingWide && l.spell==null
        var hub=if(wide)Site(0f,.06f,-.05f) else Site(.049f*s*sin(clock*.29f),.05f*s,-s*(1.33f+.068f*sin(clock*.37f)))
        var radius=if(wide)max(1.13f,.86f*length) else (.39f+.023f*cos(clock*.59f))*s
        if(l.g.style<=-5 && !wide){radius*=1.24f;hub=hub.copy(y=hub.y+.11f*sin(clock*.64f))}
        var goal=target
        val place=l.visit
        val mark=l.marks[place]
        if(mood==Mood.ROAM){
            val magic=l.spell
            if(magic!=realm){
                realm=magic
                val pool=magic==Spell.POOL
                garden=ahead(if(pool)1.43f else if(magic==Spell.DEEP)1.62f+.67f*length else 1.53f,if(pool)-.1f else if(magic==Spell.DEEP).31f else .10f)
            }
            if(magic!=null){
                val at=if(l.preview || magic==Spell.DEEP)null else l.marks[magic.target]
                val pool=magic==Spell.POOL
                hub=if(at==null)garden
                    else {
                        val facing=atan2(at.x-view.x,view.z-at.z)
                        Site(at.x-.52f*sin(facing),at.y+if(pool).23f else 0f,at.z+.52f*cos(facing))
                    }
                radius=max(.38f,length*.46f)
            }
            if(mark!=null)goal=Site(mark.x,mark.y+.10f,mark.z)
            if(l.patTime>0f && mark==null){
                if(stop==null){stop=Site(swim.x,swim.y,swim.z);play(close,.43f)}
                goal=stop
                eye*=.12f
                nod=.14f*sin(l.patTime*4)
                bank+=.26f*sin(l.patTime*3)
            }else stop=null
            if(!l.g.sick && !l.quiet && l.hunger>=75 && !asked && t>5f && l.lesson==null && goal==null && magic==null){
                asked=true
                l.note("它轻声叫你，肚子有点饿了")
                play(call,.43f,1.06f)
                action(Mood.COME)
                return
            }
            if(l.hunger<75)asked=false
            if(!guided && !farewell && !l.g.sick && (!l.fast || l.chorus) && clock>nextInvite && !wide && !l.quiet && l.folded && l.lesson==null &&
                magic==null && goal==null && l.hunger<75 && l.hint.isEmpty()){
                invite=true
                nextInvite=clock+68f
                action(Mood.COME)
                return
            }
        }
        if(l.knocking && clock>=knockAt){
            knockAt=clock+2.2f;play(drop,.7f,.7f)
        }
        val active=mood!=Mood.NAP && mood!=Mood.WAKE
        if(active){
            val pulse=.5f+.5f*cos(clock*1.1f-.7f+.68f*sin(clock*.73f))
            val pace=when{
                goal==null->expression.cruiseSpeed*(.15f+.159f*pulse)*(.60f+l.energy*.004f+l.g.motion*.001f)
                mood==Mood.COME && known->.51f+l.g.brain*.0018f
                mood==Mood.EAT->.51f
                else->.425f
            }
            val amount=max(1,ceil(dt*90).toInt())
            repeat(amount){swim.step(dt/amount,length,goal,hub,radius,pace*s,clock)}
            if(swim.arrived && arrivedAt<0f) arrivedAt=t
            if(!swim.arrived)arrivedAt=-1f
        }
        when(mood){
            Mood.NAP -> {curl=1f;eye=0f}
            Mood.WAKE -> {
                eye=ease((t-.08f)/.54f)*(1f-.95f*exp(-((t-.89f)*11f).pow(2)))
                curl=1f-ease((t-.44f)/2.02f)
                nod=.11f*sin(t*1.17f)
                if(old<.41f && t>=.41f) play(call,.56f,1.13f)
                if(t>2.7f)enter(Mood.ROAM)
            }
            Mood.ROAM -> {
                if(place!=null && swim.arrived && mark!=null){
                    val at=t-arrivedAt
                    if(!l.onSite){
                        l.onSite=true
                        l.discover(place)
                        play(drop,.38f)
                    }
                    when(place){
                        Place.BED->{eye*=.06f;curl=.63f*ease(at/1.6f)*ease((5f-at)/1.25f)}
                        Place.WATER->{breath=(at%1.57f)/1.57f;bite=.49f*sin(breath*3.14f);nod=.16f*sin(breath*3.14f)}
                        Place.WINDOW->{nod=.18f*sin(2f*at);bank+=.41f*sin(2.5f*at)}
                    }
                }else curl=max(0f,curl-dt*.9f)
                if(l.curious>0f){
                    // Lift the near shoulder and peek, then tuck the chin after praise.
                    val a=if(l.responded)1.6f-l.curious else 1.1f-l.curious
                    val peek=sin(3.14159f*(a/(if(l.responded)1.6f else 1.1f)).coerceIn(0f,1f))
                    bank+=.24f*peek
                    if(!l.responded)eye*=1f-.92f*peek*peek
                    nod+=.30f*sin(l.curious*2f);bank+=.56f*sin(l.curious*3.9f)
                    breath=1f-l.curious/1.7f
                }
                if(l.g.sick){eye*=.52f;nod-=.14f}
                if(l.knocking){nod=.30f*exp(-((knockAt-clock-1.95f)*6f).pow(2))}
                if(clock>=nextSong && !l.quiet){
                    play(call,.24f,if(l.nature.startsWith("E"))1.08f else .91f)
                    nextSong=clock+32f-.28f*l.social
                }
            }
            Mood.COME,Mood.EAT -> {
                val eat=mood==Mood.EAT
                val after=if(swim.arrived)t-arrivedAt else -hypot(swim.x-target!!.x,swim.z-target!!.z)/(.42f*s)
                val n=exp(-((after-.29f)*4f).pow(2))
                nod=.17f*n
                eye*=1f-.94f*n
                if(eat){
                    bite=exp(-((after+.06f)*5f).pow(2))
                    food=ease(t/.26f)*(1f-ease((after+.05f)/.18f))
                }
                if(swim.arrived && !settled){
                    settled=true
                    if(invite){play(call,.5f,1.1f);l.note("它在哼歌，想和你一起唱",5f)}
                    else play(close,.73f,if(eat) 1.15f else 1f)
                    if(responding && !eat){life.recalled();responding=false}
                    if(eat){
                        life.meal()
                        feeds=min(24,feeds+1)
                        memory.edit().putInt("meals",feeds).apply()
                    }
                }
                if(!eat && l.g.style>=5 && after>0f){nod+=.06f*sin(4f*after);bank+=.17f*sin(2f*after)}
                if(l.patTime>0f){
                    if(old<age && l.patTime>1.94f && previousPat<=0f)play(close,.5f,1.16f)
                    eye*=.14f;nod+=.15f*sin(l.patTime*4)
                }
                previousPat=l.patTime
                if(after>0f) joy=(after/1.46f).coerceAtMost(1f)
                if(l.singing && settled && !l.finish){
                    bank+=.17f*sin(after*2.5f)
                    nod+=.047f*sin(after*3f)
                    interval-=dt
                    if(interval<=0f){
                        if(l.waiting){
                            l.waiting=false;interval=.85f;glow=0f
                        }else{
                            l.waiting=true;interval=4.5f;glow=4.5f
                            play(call,.56f,.92f+.09f*l.beats)
                        }
                    }
                    glow=max(0f,glow-dt)
                    ring=if(l.waiting)1f-glow/4.5f else 0f
                    nod+=.115f*sin(3.14f*ring)
                    bite=.37f*sin(3.14f*ring)
                }else ring=0f
                if(!l.singing && !(guided && responding) && after>(if(eat)1.22f else if(invite)6.5f else if(l.fast && !l.touched)10f else if(l.g.style>=5)5.2f else 3.6f) && l.patTime<=0f) enter(Mood.ROAM)
            }
            Mood.REST -> if(swim.arrived){
                val rest=t-arrivedAt
                curl=ease(rest/2.12f)
                eye=1f-ease(rest/.85f)
                if(rest>2.18f)enter(Mood.NAP)
            }
        }
        if(mood!=Mood.REST && mood!=Mood.NAP && mood!=Mood.WAKE && mood!=Mood.ROAM)
            curl=max(0f,curl-dt*.9f)
        length+=(adultSize-length)*(1f-exp(-dt*1.7f))
        expression.step(this,dt)
        eye*=1f-.98f*expression.closed
        bite=max(bite,expression.mouth)
        nod+=expression.nod
        val effort=(if(active)swim.speed/s else 0f).coerceIn(0f,.6f)
        atRest+=((if(swim.arrived || mood==Mood.NAP)1f else 0f)-atRest)*(1f-exp(-dt*3f))
        phase+=dt*(1.62f+3.80f*effort+1.3f*expression.kick+.39f*sin(clock*.95f))
        val glide=(.63f+.37f*ease(.5f+.54f*sin(clock*1.66f)))*(if(l.patTime>0f || l.curious>0f).53f else 1f)
        stroke+=((.105f*curl+(1f-curl)*((.45f+1.21f*effort)*glide+expression.kick).coerceIn(.1f,1.52f))-stroke)*(1f-exp(-dt*4f))
        bank+=swim.lean*.82f
        softNod+=(nod-softNod)*(1f-exp(-dt*7f))
        softRoll+=(bank-softRoll)*(1f-exp(-dt*5f));bank=softRoll
        softEye+=(eye-softEye)*(1f-exp(-dt*23f));eye=softEye
        updatePose(softNod)
    }
}
