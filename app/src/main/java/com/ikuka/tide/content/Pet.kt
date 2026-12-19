package com.ikuka.tide.content

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.util.Log
import androidx.compose.runtime.*
import com.ikuka.tide.R
import kotlin.math.*

internal enum class Mood { NAP, WAKE, ROAM, COME, EAT, ROLL, REST }
internal data class Pose(val x:Float, val y:Float, val z:Float, val yaw:Float, val pitch:Float, val roll:Float)
private fun ease(t:Float)=t.coerceIn(0f,1f).let {it*it*(3-2*it)}
internal class Nursery(private val ctx:Context){
    private val prefs=ctx.getSharedPreferences("profiles",0)
    private val room=RoomData()
    var pet by mutableStateOf(load(prefs.getBoolean("fast",true)))
        private set
    var tracker=Inputs(pet)
    private fun slot(fast:Boolean)=ctx.getSharedPreferences(if(fast)"expedition" else "companion",0)
    private fun load(fast:Boolean)=Pet(ctx,slot(fast),fast,room)
    fun choose(fast:Boolean,clear:Boolean=false){
        if(fast==pet.life.fast && !clear)return
        pet.release()
        if(clear)slot(fast).edit().clear().apply()
        prefs.edit().putBoolean("fast",fast).apply()
        pet=load(fast)
        tracker=Inputs(pet)
    }
}
internal class RoomData {
    var scanned by mutableStateOf(Boundaries.empty)
    var status by mutableStateOf("未扫描房间")
    var attempted=false
}
internal class Pet(context:Context,private val memory:android.content.SharedPreferences,fast:Boolean,val room:RoomData=RoomData()){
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
    private var finished by mutableStateOf(memory.getBoolean("tourDone",!guided && life.voyage && life.chorus))
    val canResume get()=life.fast && !guided && !finished && life.admitted && !farewell &&
        !replaying && life.spell==null && !life.singing && demoWall==null &&
        (mood==Mood.ROAM || mood==Mood.NAP)
    var firstPat by mutableStateOf(false)
        private set
    private var firstPatTime=0f
    var farewell by mutableStateOf(false)
    fun resumeTour(){
        if(!canResume)return
        life.apply{cancel();endTrip();folded=true;quiet=false;hint=""}
        roamingWide=false
        guided=true
        memory.edit().putBoolean("completed",false).apply()
    }
    fun finishTour(){
        farewell=life.spell==Spell.DEEP
        if(farewell)finished=true
        firstPat=false
        if(life.singing)silence()
        life.clearSpell()
        life.cancel()
        guided=false
        life.folded=true
        memory.edit().putBoolean("completed",true).putBoolean("tourDone",finished).apply()
    }
    private var responding=false
    private var pendingCue:Cue?=null
    private var fromWindow=false
    var roll:()->Int={kotlin.random.Random.nextInt(100)}
    private var nextTry=0f
    val targetCue:Cue? get()=when{
        !guided || life.singing || life.spell!=null || demoWall!=null ->null
        life.knocking->Cue.WAVE
        life.lesson!=null->life.lesson
        else->life.signals.basics.firstOrNull{life.learn[it]!=MASTERY && life.signals.code(it).isNotEmpty()}
            ?:life.signals.basics.firstOrNull{life.learn[it]!=MASTERY}
    }
    val practicing get()=targetCue!=null && mood==Mood.ROAM
    val tested get()=life.signals.basics.all{life.learn[it]==MASTERY} && life.windowCalls>0
    val training get()=if(guided&&practicing)targetCue else life.lesson
    var turning by mutableStateOf(false)
        private set
    fun openOrders(){
        if(guided || catalog || farewell || replaying || mood!=Mood.ROAM || life.singing ||
            life.spell!=null || life.signals.known.isEmpty())return
        if(life.knocking && life.signals.code(Cue.WAVE).isNotEmpty()){
            startLesson(Cue.WAVE,false)
            return
        }
        roamingWide=false
        life.apply{cancel();endTrip();freeOrders=true;folded=true;quiet=false;hint=""}
    }
    fun startLesson(c:Cue,record:Boolean){
        if(mood!=Mood.ROAM || catalog || life.singing || life.spell!=null)return
        if(!life.knocking || c!=Cue.WAVE)life.endTrip()
        life.cancel()
        roamingWide=false
        life.lesson=c
        life.quiet=false
        life.recording=record || life.signals.code(c).isEmpty()
        life.hint=""
        life.folded=true
    }
    fun bind(){
        val c=life.lesson?:return
        if(!life.recording)return
        val s=life.input
        val previous=life.signals.code(c)
        if(!life.signals.bind(c,s)){
            val other=life.signals.conflict(c,s)
            life.feedback=if(other==null)"先做 1 至 4 个动作" else "与「${other.result}」开头冲突，请换一组"
            return
        }
        if(previous!=s)life.visits.replaced(c)
        life.recording=false;life.input="";life.feedback="已保存。现在照着做，让它试一次"
        life.save()
    }
    fun stroke(key:StrokeKey,hand:Site?=null,tracked:Boolean=false){
        val l=life
        if(invite && settled && invitation?.wish?.cue!=null)reply()
        if(!canInput)return
        if(l.recording){
            if(l.input.length==4){l.feedback="已经录满四步，可以保存或撤销";return}
            l.input+=key.digit;l.feedback=""
            return
        }
        if(!tracked)l.handDeadline=-1f
        val seq=l.input+key.digit
        val c=training
        val candidates=l.signals.known.filter{(c==null || c==it) && l.signals.code(it).startsWith(seq)}
        l.feedback=""
        if(candidates.isEmpty()){
            val other=l.signals.known.firstOrNull{l.signals.code(it)==seq}
            if(tracked)l.clearInput()
            l.feedback=when{
                other!=null->"这是「${other.result}」的动作，试试「${c?.result}」"
                l.input.isNotEmpty()->"刚才那一步没对上，从第 ${l.input.length+1} 步继续"
                l.freeOrders->"没认出这个动作，点「看口令」回忆一下"
                else->"动作没对上，再试一次"
            }
            if(c==null)l.note(l.feedback)
            return
        }
        val match=candidates.firstOrNull{l.signals.code(it)==seq}
        if(match==null){
            l.input=seq
            l.handDeadline=if(tracked)l.current+2f else -1f
            return
        }
        l.clearInput()
        issue(match,hand)
    }
    val canInput get()=!life.retrying && life.admitted && !catalog && !farewell && !replaying && demoWall==null &&
        (mood==Mood.ROAM || settled && invitation?.wish?.cue!=null) && life.spell==null && !life.singing && !life.quiet &&
        (!guided || practicing && (life.lesson!=null || life.signals.code(targetCue!!).isNotEmpty())) &&
        (life.folded || life.lesson!=null)
    private fun issue(c:Cue,hand:Site?){
        val l=life
        handSite=null
        if(l.g.sick && c!=Cue.CLAP){l.feedback="它有点虚弱，先喂食或哄睡";l.note(l.feedback);return}
        if(c==Cue.CLAP && l.hunger<10 && !(guided && l.learn[c]!=MASTERY)){
            l.feedback="它吃饱了，等饿了再练开饭";l.note(l.feedback);return
        }
        if(!l.obey(c,roll())){
            if(l.freeOrders)l.feedback="认出「${c.result}」了，"+l.feedback
            nextTry=l.current+.65f;l.retrying=true
            return
        }
        val next=when(c){Cue.WAVE->Mood.COME;Cue.CLAP->Mood.EAT;Cue.ROLL->Mood.ROLL}
        if(c==Cue.WAVE)handSite=hand
        val window=l.knocking
        if(next==Mood.ROLL){l.endTrip();enter(next)} else action(next)
        if(mood==next){
            if(guided && !window)l.lesson=c
            pendingCue=c;fromWindow=window && c==Cue.WAVE;responding=c==Cue.WAVE
            l.feedback="听懂了「${c.result}」"
        }
    }
    private var knockAt=0f
    fun windowTrip(){
        if(mood!=Mood.ROAM)return
        // Keep the virtual window beyond the grown whale's recall target.
        // Physical/manual markers still take priority, even in a small room.
        val pt=bounds.inset(ahead(max(1.72f,1.18f*scale),.10f,max(.36f,.42f*scale)),.24f)
        life.apply{
            marks.putIfAbsent(Place.WINDOW,Point(pt.x,pt.y,pt.z))
            folded=true;quiet=false;go(Place.WINDOW)
        }
    }
    fun meet(){
        if(life.admitted){begin();return}
        val entry=ahead(kotlin.random.Random.nextInt(82,112)*.01f,-.055f,kotlin.random.Random.nextInt(-17,12)*.01f)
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
    var demoWall by mutableStateOf<Site?>(null)
        private set
    private var trial=Boundaries.empty
    val bounds get()=if(demoWall==null)room.scanned else trial
    var renderedSize=adultSize
        private set
    fun toggleWall(){
        if(demoWall!=null){demoWall=null;life.note("已移除虚拟测试墙");return}
        life.endTrip()
        roamingWide=false
        val wall=Site(.34f*scale,view.y,-1.33f*scale)
        val surface=Barrier.from("TEST",wall,Site(-1f,0f,0f),Site(0f,0f,0f))?:return
        trial=room.scanned.plus(surface)
        demoWall=wall
        life.folded=true
        life.note("虚拟测试墙   ·   看它靠近后转弯",5f)
    }
    fun fitBody(vertices:FloatArray){
        renderedSize=length
        if(!bounds.active)return
        val s=scale
        val hit=bounds.fit(Site(.04f+pose.x*s,pose.y*s,pose.z*s),pose.yaw*PI.toFloat()/180f,length,vertices)
        renderedSize=hit.size
        val at=hit.center
        pose=pose.copy(x=(at.x-.04f)/s,y=at.y/s,z=at.z/s)
    }
    private var arrivedAt=-1f
    private var target:Site?=null
    private var stop:Site?=null
    private var lastMark:Point?=null
    private var visitGoal:Site?=null
    var handSite:Site?=null
    var faceYaw=0f
    var bearing by mutableStateOf("")
        private set
    fun locate(){
        val dx=.04f+pose.x*scale-view.x
        val dz=pose.z*scale-view.z
        val a=wrap(atan2(dx,-dz)-faceYaw)
        val limit=if(bearing.isEmpty()).68f else .53f
        bearing=when{
            abs(a)<limit -> ""
            a>0 -> "向右看  →"
            else -> "←  向左看"
        }
    }
    var view=Site(0f,0f,0f)
    // Follow persistent seated/standing changes, not each nod of the head.
    private var waterline=0f
    private var diveAllowance=0f
    fun ahead(d:Float,y:Float,x:Float=0f)=Site(view.x+d*sin(faceYaw)+x*cos(faceYaw),view.y+y,view.z-d*cos(faceYaw)+x*sin(faceYaw))
    var settled by mutableStateOf(false)
    val canTouch get()=mood==Mood.ROAM || (mood==Mood.COME && settled)
    private var nextSong=16f
    private var interval=0f
    private var glow=0f
    var ring=0f
    val invitation get()=life.visits.offer
    val invite get()=invitation!=null
    private var waitTime=0f
    private var invitationSpot:Site?=null
    var checkingIn by mutableStateOf(false)
        private set
    fun later(){
        if(!invite)return
        life.visits.finish(life,false)
        life.note("它甩甩尾巴，自己去玩了",2.4f)
        enter(Mood.ROAM)
    }
    fun reply(){
        val w=invitation?.wish?:return
        if(!settled)return
        life.hint=""
        when(w){
            Wish.CHEEK->{
                life.visits.finish(life,true)
                life.comfort()
            }
            Wish.DUET->song()
            else->{
                invitationSpot=target
                enter(Mood.ROAM)
                if(w==Wish.FOOD)action(Mood.EAT) else startLesson(w.cue!!,false)
                life.visits.finish(life,true)
            }
        }
    }
    private var realm:Spell?=null
    private var garden=Site(0f,0f,0f)
    val duet=Duet(memory)
    var replaying by mutableStateOf(false)
        private set
    var sung by mutableIntStateOf(0)
        private set
    private var replayTime=0f
    private var backToCard=false
    fun replay(){
        if(duet.saved==null || guided || replaying || life.singing || life.spell!=null ||
            (mood!=Mood.ROAM && mood!=Mood.COME))return
        backToCard=farewell
        farewell=false;confirm=false
        life.apply{cancel();endTrip();quiet=false;folded=true;hint=""}
        replaying=true;sung=0;replayTime=-.45f;life.visits.finish(life,false)
        if(mood==Mood.ROAM)action(Mood.COME)
    }
    fun stopReplay(){
        if(!replaying)return
        replaying=false;sung=0;ring=0f
        farewell=backToCard
        if(mood==Mood.COME)enter(Mood.ROAM)
    }
    private fun playDuet(dt:Float){
        val tune=duet.saved?:return
        replayTime+=dt
        if(sung<3 && replayTime>=tune.at(sung)){
            play(call,.61f,.92f+.09f*sung)
            sung++
        }
        ring=if(sung==0)0f else ((replayTime-tune.at(sung-1))/1.15f).let{if(it in 0f..1f)it else 0f}
        if(replayTime>=tune.duration+1.95f)stopReplay()
    }
    fun song(){
        if(mood==Mood.COME && (invite || settled)){
            life.folded=true;life.quiet=false;life.cancel()
            life.visits.finish(life,invitation?.wish==Wish.DUET)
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
        life.visits.forgetReply()
        life.apply { singing=false;waiting=false;finish=false;hint="" }
        glow=0f;ring=0f
    }
    private fun answer(){
        val l=life
        if(!l.singing || !l.waiting)return
        duet.answer(l.beats,l.current)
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
    private var nextBlink=2.7f
    private var blinkAge=1f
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
        val rawY=swim.y+bob+ex.lift*min(s,1.55f)-.27f*length*sin(swim.tilt)
        val depth=hypot(swim.x-view.x,swim.z-view.z)
        val bodyY=if(life.spell==Spell.DEEP)rawY else roomHeight(rawY,waterline,depth,diveAllowance)
        pose=Pose((swim.x+sway+dx+.27f*length*cos(h+rock)-.04f)/s,
            bodyY/s,(swim.z+dz-.27f*length*sin(h+rock))/s,(h+rock)*57.29578f,0f,0f)
        swim.spine(length,curl,nod,ex.bend)
    }
    init {
        life.echo=::answer
        life.homecoming={ action(Mood.COME) }
        Log.i("Whale","restored mood=$mood feeds=$feeds size=$length") }
    private fun play(id:Int,volume:Float,rate:Float=1f){
        val dx=swim.x-view.x; val dz=swim.z-view.z
        val dist=max(.35f,sqrt(dx*dx+dz*dz+(swim.y-view.y).pow(2)))
        val pan=((dx*cos(faceYaw)+dz*sin(faceYaw))/dist).coerceIn(-.8f,.8f)
        val level=volume/(1f+.6f*max(0f,dist-.55f))
        sound.play(id,level*(1f-max(0f,pan)),level*(1f+min(0f,pan)),1,0,rate)
    }
    fun release(){life.save();sound.release()}
    val canPat get()=canTouch && !catalog && !farewell && !replaying && demoWall==null &&
        !life.singing && life.spell==null && !life.recording &&
        (!guided || life.calls>0 && !life.touched && targetCue==null)
    fun touch(){
        if(catalog || farewell || replaying || demoWall!=null || !life.admitted)return
        when{
            life.singing->answer()
            mood==Mood.NAP->action(Mood.WAKE)
            !canTouch->return
            life.recording->return
            invite && invitation?.wish==Wish.CHEEK->reply()
            invite->return
            !guided->life.head()
            life.calls>0 && !life.touched && targetCue==null->{
                if(!firstPat){
                    firstPat=true;firstPatTime=life.current
                    play(close,.35f,.94f)
                }else if(life.current-firstPatTime>=.13f){
                    firstPat=false
                    life.comfort()
                }
            }
        }
    }
    fun action(to:Mood){
        if(mood==Mood.NAP && to!=Mood.WAKE) return
        if(mood!=Mood.ROAM && mood!=Mood.NAP) return
        if(mood==Mood.ROAM && to!=Mood.COME && to!=Mood.EAT && to!=Mood.REST) return
        if(life.g.sick && to==Mood.COME && !life.singing){
            life.curious=2f;life.note("它有点虚弱，喂食或哄它睡一觉");responding=false;handSite=null;return
        }
        if(to==Mood.EAT && life.hunger<10 && !(guided && targetCue==Cue.CLAP)){
            life.note("它吃饱了，陪它玩一会儿吧");return
        }
        life.endTrip()
        if(to!=Mood.COME)handSite=null
        if(to==Mood.COME) roamingWide=false
        enter(to)
    }
    private fun enter(next:Mood){
        life.clearInput()
        turning=false
        pendingCue=null
        fromWindow=false
        mood=next
        checkingIn=false;waitTime=0f
        settled=false
        arrivedAt=-1f
        val s=scale
        target=when(next){
            Mood.COME->if(invite)swim.stage(length,ahead(invitation!!.distance*s,-.035f),faceYaw)
                else if(life.singing || replaying)swim.stage(length,ahead(.745f*s,-.07f),faceYaw)
                else handSite?.let{it.copy(y=it.y.coerceIn(view.y-.35f,view.y+.03f))}
                    ?:swim.stage(length,ahead((if(life.interaction>=20).68f else .78f)*s,-.045f,-.07f*s),faceYaw)
            Mood.ROLL->if(life.visits.waitingFor==Cue.ROLL && bearing.isEmpty() && invitationSpot!=null)
                invitationSpot else swim.stage(length,ahead(.91f*s,.025f),faceYaw)
            Mood.EAT->ahead(.895f*s,-.06f,-.032f*s)
            Mood.REST->ahead(.96f*s,-.075f)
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
            Mood.ROAM -> {nextSong=clock+17f;responding=false}
            Mood.NAP -> life.slept()
            else -> {}
        }
        Log.i("Whale","state=$mood feeds=$feeds")
    }
    fun step(dt:Float){
        waterline=if(catalog || clock==0f)view.y else waterline+(view.y-waterline)*(1f-exp(-dt*1.8f))
        if(catalog)return
        clock+=dt
        if(life.retrying && life.current>=nextTry)life.retrying=false
        if(life.handDeadline>=0 && life.current>=life.handDeadline){
            life.clearInput()
            life.feedback="动作间隔有点长，从第一步再来"
        }
        if(mood!=Mood.NAP)life.advance(dt)
        if(life.admitted)life.tick(dt,mood==Mood.ROAM && !farewell && demoWall==null,guided)
        bite=0f
        breath=0f
        bank=.13f*sin(clock*.91f)
        val old=age
        age+=dt
        food=0f
        joy=0f
        val t=age
        if(clock>=nextBlink){
            blinkAge=0f
            nextBlink=clock+3.6f+2.9f*(1f+sin(clock*1.27f))+.01f*life.vigilant
        }else blinkAge+=dt
        eye=1f-ease(blinkAge/.075f)*(1f-ease((blinkAge-.094f)/.142f))
        val s=scale
        var nod=.057f*sin(clock*1.4f+.4f)
        val l=life
        val wide=roamingWide && l.spell==null
        var hub=if(wide)Site(0f,waterline-.015f,-.05f) else Site(.049f*s*sin(clock*.29f),waterline-.015f,-s*(1.33f+.068f*sin(clock*.37f)))
        var radius=if(wide)max(1.13f,.86f*length) else (.39f+.023f*cos(clock*.59f))*s
        if(l.g.style<=-5 && !wide){radius*=1.24f;hub=hub.copy(y=hub.y+.11f*sin(clock*.64f))}
        var goal=target
        val place=l.visit
        val mark=l.marks[place]
        val low=place==Place.BED || place==Place.WATER || l.spell==Spell.POOL
        diveAllowance+=((if(low)1.65f else 0f)-diveAllowance)*(1f-exp(-dt*2.1f))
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
            // Hold a fixed waypoint throughout the glide. Replanning on a
            // moving headset height every frame would prevent arrival.
            if(lastMark!=mark){
                lastMark=mark
                visitGoal=mark?.let{Site(it.x,min(it.y+.10f,view.y+.15f),it.z)}
            }
            if(mark!=null)goal=visitGoal
            // Stay where the invitation was made while the player recalls
            // their sequence. A matching trick can then start right here.
            if(l.visits.waitingFor!=null && l.visits.waitingFor==l.lesson && !l.recording)
                goal=invitationSpot
            if(l.patTime>0f && mark==null){
                if(stop==null){stop=Site(swim.x,swim.y,swim.z);play(close,.43f)}
                goal=stop
                eye*=.12f
                nod=.14f*sin(l.patTime*4)
                bank+=.26f*sin(l.patTime*3)
            }else stop=null
            val available=l.admitted && !guided && !farewell && !replaying && demoWall==null &&
                !l.g.sick && !l.quiet && !wide && l.folded && !l.freeOrders && l.lesson==null &&
                l.input.isEmpty() && !l.retrying && l.patTime<=0f && !l.scanning && l.access.isEmpty() &&
                magic==null && goal==null && l.hint.isEmpty() && !l.singing && l.visit==null
            if(l.visits.step(l,dt,available)){
                action(Mood.COME)
                return
            }
        }
        if(mood!=Mood.ROAM)l.visits.step(l,dt,false)
        if(l.knocking && clock>=knockAt){
            knockAt=clock+2.2f;play(drop,.7f,.7f)
        }
        val roomBounds=bounds
        swim.bounds=roomBounds
        if(roomBounds.active){
            val margin=.085f+.285f*length
            goal=goal?.let{roomBounds.inset(it,margin)}
            hub=roomBounds.inset(hub,margin+radius*.72f)
        }
        val active=mood!=Mood.NAP && mood!=Mood.WAKE
        if(active){
            val pulse=.5f+.5f*cos(clock*1.1f-.7f+.68f*sin(clock*.73f))
            val pace=when{
                goal==null->expression.cruiseSpeed*(.15f+.159f*pulse)*(.60f+l.energy*.004f+l.g.motion*.001f)
                invite->(.39f+.0017f*l.energy+.005f*l.g.style).coerceIn(.32f,.63f)
                mood==Mood.COME && known->.51f+l.g.brain*.0018f+.0018f*min(l.interaction,50)
                mood==Mood.ROLL->.59f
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
                    val a=1.1f-l.curious
                    val peek=sin(3.14159f*(a/1.1f).coerceIn(0f,1f))
                    bank+=.24f*peek
                    eye*=1f-.92f*peek*peek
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
                    if(invite){
                        val offer=invitation!!
                        play(if(offer.wish==Wish.CHEEK)close else call,.43f,.88f+.002f*l.happy)
                        l.note(offer.reason,offer.patience)
                    }
                    else play(close,.73f,if(eat) 1.15f else 1f)
                    if(eat){
                        life.meal(pendingCue==Cue.CLAP && life.learn[Cue.CLAP]!=MASTERY)
                        feeds=min(24,feeds+1)
                        memory.edit().putInt("meals",feeds).apply()
                    }
                    val done=pendingCue
                    pendingCue=null
                    responding=false
                    if(done!=null){
                        life.completed(done,fromWindow)
                        if(guided && life.learn[done]==MASTERY)life.lesson=null
                    }
                    fromWindow=false
                }
                if(!eat && l.g.style>=5 && after>0f){nod+=.06f*sin(4f*after);bank+=.17f*sin(2f*after)}
                if(l.patTime>0f){
                    if(old<age && l.patTime>1.94f && previousPat<=0f)play(close,.5f,1.16f)
                    eye*=.14f;nod+=.15f*sin(l.patTime*4)
                }
                previousPat=l.patTime
                if(after>0f) joy=(after/1.46f).coerceAtMost(1f)
                if(replaying && settled){
                    playDuet(dt)
                }else if(l.singing && settled && !l.finish){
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
                if(invite && settled){
                    waitTime+=dt
                    val limit=invitation!!.patience
                    checkingIn=waitTime>limit*.53f
                    if(waitTime>=limit)later()
                }
                val awaitingTouch=guided && !eat && (responding || l.calls>0 && !l.touched && targetCue==null)
                if(mood!=Mood.ROAM && !invite && !replaying && !l.singing && !awaitingTouch && after>(if(eat)1.22f else if(l.freeOrders || l.lesson!=null || guided && targetCue!=null)1.35f else if(l.fast && !l.touched)10f else if(l.g.style>=5)5.2f else 3.6f) && l.patTime<=0f) enter(Mood.ROAM)
            }
            Mood.ROLL -> {
                if(!turning && swim.arrived){
                    val side=l.signals.code(Cue.ROLL).firstOrNull{it=='2' || it=='3'}
                    turning=expression.startTurn(when(side){'2'->-1f;'3'->1f;else->0f})
                    if(turning)play(drop,.38f,1.24f)
                }else if(turning && expression.turnFinished){
                    if(pendingCue==Cue.ROLL)l.completed(Cue.ROLL,false)
                    play(close,.53f,1.1f)
                    enter(Mood.ROAM)
                }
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
        phase+=dt*(1.62f-.46f*atRest+3.80f*effort+1.3f*expression.kick+.39f*sin(clock*.95f))
        val glide=(.63f+.37f*ease(.5f+.54f*sin(clock*1.66f)))*(if(l.patTime>0f || l.curious>0f).53f else 1f)
        stroke+=((.105f*curl+(1f-curl)*((.45f-.22f*atRest+1.21f*effort)*glide+expression.kick).coerceIn(.1f,1.52f))-stroke)*(1f-exp(-dt*4f))
        bank+=swim.lean*.82f
        softNod+=(nod-softNod)*(1f-exp(-dt*7f))
        softRoll+=(bank-softRoll)*(1f-exp(-dt*5f));bank=softRoll
        softEye+=(eye-softEye)*(1f-exp(-dt*23f));eye=softEye
        updatePose(softNod)
    }
}
