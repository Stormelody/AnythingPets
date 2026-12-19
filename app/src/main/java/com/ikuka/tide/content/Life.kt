package com.ikuka.tide.content

import android.util.Log
import androidx.compose.runtime.*
import kotlin.math.*

internal enum class Place(val title:String,val verb:String) {
    WATER("水源","在水边吐泡泡"), BED("床","在床边打盹"), WINDOW("窗","追着窗边的光游")
}
internal enum class Spell(val title:String,val size:Int,val need:Int,val target:Place){
    POOL("床畔水池",100,45,Place.BED),
    SEA("海底舷窗",120,70,Place.WINDOW),
    DEEP("环游深海",150,100,Place.WATER)
}
internal enum class Cue(val result:String){
    CLAP("开饭"), WAVE("过来"), ROLL("翻身")
}
internal data class Point(val x:Float,val y:Float,val z:Float,val width:Float=1.5f,val auto:Boolean=false)

internal class Life(private val db:android.content.SharedPreferences,meals:Int,val fast:Boolean=false,private val now:()->Long={System.currentTimeMillis()}){
    val g=Growth(db,fast,now())
    var rolled by mutableStateOf(db.getBoolean("rolled",false))
    var admitted by mutableStateOf(db.getBoolean("admitted",false))
    val vigilant get()=(84-g.bond/2-g.brain/4-happy/6+if(g.sick)20 else 0).coerceIn(0,100)
    val energy get()=(g.hp*2/3+happy/3-hunger/4).coerceIn(0,100)
    val social get()=(60+g.style*2-happy/3).coerceIn(5,95)
    var knocking by mutableStateOf(false)
    var curious=0f
    private var lastSong=0f
    val habit get()=affinity.maxByOrNull{it.value}?.takeIf{it.value>0}?.key
    val nature get()=(if(social>38)"E" else "I")+(if(g.motion>40)"N" else "S")+
        (if(g.brain>g.bond)"T" else "F")+(if(vigilant>30)"J" else "P")
    fun reroll(){
        if(rolled || admitted)return
        g.brain=kotlin.random.Random.nextInt(18,34)
        g.bond=kotlin.random.Random.nextInt(17,31)
        g.hp=kotlin.random.Random.nextInt(78,96)
        val old=hunger
        happy=kotlin.random.Random.nextInt(56,76);hunger=41+(old-41+kotlin.random.Random.nextInt(1,23))%23
        rolled=true;save()
    }
    fun admit(){admitted=true;stamp=now();save()}
    fun greet(){
        if(!knocking)return
        endTrip()
        homeReward()
        homecoming?.invoke()
    }
    private fun homeReward(){
        g.windows++;award(CareKind.WINDOW,8)
        note("它记住了回家的信号  ·  第 ${g.windows} 次接它回家")
    }
    val signals=Signals(db)
    val visits=Visits(db)
    val learn get()=signals.skills
    var lesson by mutableStateOf<Cue?>(null)
    var freeOrders by mutableStateOf(false)
    var showAnswer by mutableStateOf(false)
    var retrying by mutableStateOf(false)
    var handDeadline=-1f
    fun clearInput(){input="";handDeadline=-1f}
    var recording by mutableStateOf(false)
    var input by mutableStateOf("")
    var feedback by mutableStateOf("")
    var refusal by mutableIntStateOf(0)
    fun odds(c:Cue)=signals.chance(c,g.brain,happy,fast)
    fun cancel(){visits.forgetReply();lesson=null;freeOrders=false;showAnswer=false;recording=false;clearInput();feedback=""}
    fun obey(c:Cue,roll:Int):Boolean{
        if(roll<odds(c))return true
        signals.refused(c)
        refusal++
        curious=1.1f
        feedback=when{
            happy<50->"心情不佳，它扭开了头。摸摸它再试"
            g.brain<40->"它还没记牢，歪头看着你。再来一次"
            else->"它分心了，再做一次刚才的动作"
        }
        save()
        note(feedback)
        return false
    }

    var calls by mutableIntStateOf(db.getInt("obeyWave",0))
        private set
    var mealsOnCue by mutableIntStateOf(db.getInt("obeyClap",0))
        private set
    var rolls by mutableIntStateOf(db.getInt("obeyRoll",0))
        private set
    fun total(c:Cue)=when(c){Cue.WAVE->calls;Cue.CLAP->mealsOnCue;Cue.ROLL->rolls}
    var windowCalls by mutableIntStateOf(db.getInt("obeyWindow",0))
        private set
    val interaction get()=(calls+mealsOnCue+rolls)*10
    var receipt by mutableStateOf("")
        private set
    private var receiptTime=0f
    fun completed(c:Cue,fromWindow:Boolean){
        if(signals.code(c).isEmpty())return
        val mastered=learn[c]==MASTERY-1
        val beforeBrain=g.brain
        val beforeBond=g.bond
        signals.arrived(c)
        visits.trained(c)
        g.brain=min(100,g.brain+2)
        g.bond=min(100,g.bond+1)
        if(c==Cue.CLAP)mealsOnCue++ else if(c==Cue.ROLL)rolls++ else {
            calls++
            if(fromWindow){windowCalls++;homeReward()}
            recalled()
        }
        if(fast)award(CareKind.FOLLOW,3)
        else save()
        receipt=when{c==Cue.ROLL->"翻了一圈";c==Cue.CLAP->"应声开饭";fromWindow->"从窗边回来了";else->"游到你身边"}+"  +10"
        feedback=if(mastered)"学会「${c.result}」了！互动 +10，以后会稳定听令" else
            "「${c.result}」完成    互动 +10"+(if(g.brain>beforeBrain)"    智力 +${g.brain-beforeBrain}" else "")+
                (if(g.bond>beforeBond)"    亲密 +${g.bond-beforeBond}" else "")
        receiptTime=3.6f
        note("$receipt  ·  互动值 $interaction",3.6f)
    }
    fun recalled(){
        g.returns++
        if(!fast || !g.recall || g.returns<=3){
            g.recall=true;award(CareKind.RECALL,4)
        }else save()

    }
    private var active=0f
    fun advance(dt:Float){
        active+=dt
        if(active>=1f){active-=1f;g.seconds++;if(g.seconds%15==0)save()}
    }
    var page by mutableStateOf(0)
    var folded by mutableStateOf(true)
    var hunger by mutableIntStateOf(db.getInt("hunger",kotlin.random.Random.nextInt(41,64)))
    var happy by mutableIntStateOf(db.getInt("happy",kotlin.random.Random.nextInt(56,76)))
    var power by mutableIntStateOf(db.getInt("power",meals*3))
    var cm by mutableIntStateOf(g.millimetres/10)
    val stage get()=when{cm>=150->"成年期";cm>=100->"幼年期";else->"初生期"}
    var hint by mutableStateOf("")
    private var remain=0f
    val marks=mutableStateMapOf<Place,Point>()
    var select by mutableStateOf(Place.WATER)
    var visit:Place? by mutableStateOf(null)
    var visitTime=0f
    var chorus by mutableStateOf(db.getBoolean("chorus",false))
    var singing by mutableStateOf(false)
    var beats by mutableIntStateOf(0)
    var waiting by mutableStateOf(false)
    var finish by mutableStateOf(false)
    var brief by mutableStateOf(0f)
    var quiet by mutableStateOf(false)
    var unlocked by mutableStateOf<Spell?>(null)
    private var celebration=0f
    var spellChoice by mutableStateOf(Spell.entries.firstOrNull{cm<it.size || power<it.need}?:Spell.DEEP)
    var onSite by mutableStateOf(false)
    var touched by mutableStateOf(db.getBoolean("touched",false))
    var tasted by mutableStateOf(meals>0)
    var seen by mutableStateOf(db.getInt("seen",0))
    var voyage by mutableStateOf(db.getBoolean("voyage",false))
    fun discover(p:Place){
        val bit=1 shl p.ordinal
        val first=seen and bit==0
        seen=seen or bit
        val before=cm
        if(first || !fast)award(CareKind.VISIT,5) else save()
        note(when(p){
            Place.WATER->"它在水边吹起了一串泡泡"
            Place.BED->"它找到了一个打盹的地方"
            Place.WINDOW->"它正仰头追着窗边的光"
        }+if(first && cm>before)"  ·  首次发现 +${cm-before} cm" else "")
    }
    var spell:Spell? by mutableStateOf(null)
    var preview by mutableStateOf(false)
    var waterTime=0f
    var access by mutableStateOf("")
    var handStatus by mutableStateOf("可用面板练习")
    var scanStatus by mutableStateOf("可手动标记")
    var patTime=0f
    var heartTime=0f
    var nextTrip=if(fast)22f else 52f
    var aim=false
    var scanning by mutableStateOf(false)
    var gestureOn by mutableStateOf(false)
    var current=0f
    private var rewardTimer=0f

    private var lastCue=-4f
    // Only the type of a favourite spot is remembered. Coordinates expire with this room.
    private val affinity=Place.entries.associateWith { db.getInt("likes"+it.name,0) }.toMutableMap()
    private var lastTick=0f
    private var stamp=db.getLong("time",now())
    private var restBonus=false
    init{

        elapsed()
        save()
    }
    private fun elapsed(){
        val now=now()
        val delta=(now-stamp).coerceIn(0L,86400000L)
        val steps=(delta/900000).toInt()
        if(!admitted || fast)return
        if(steps>0){
            g.condition(-max(0,steps-max(0,76-hunger)/2)/2)
            hunger=(hunger+steps*2).coerceIn(0,100)
            happy=(happy-((stamp/900000+steps)/2-stamp/1800000).toInt()-if(hunger>=80) steps else 0).coerceIn(12,100)
            stamp=now-delta%900000
            save()
        }
    }
    fun save(){
        val ed=db.edit().putInt("hunger",hunger).putInt("happy",happy).putInt("power",power)
            .putBoolean("chorus",chorus).putBoolean("touched",touched).putInt("seen",seen).putBoolean("voyage",voyage).putInt("cm",cm).putLong("time",stamp)
        g.save(ed)
        ed.putInt("obeyWave",calls).putInt("obeyClap",mealsOnCue).putInt("obeyRoll",rolls).putInt("obeyWindow",windowCalls)
        ed.putBoolean("rolled",rolled).putBoolean("admitted",admitted)
        signals.save(ed)
        visits.save(ed)
        affinity.forEach{(k,v)->ed.putInt("likes"+k.name,v)}
        ed.apply()
    }
    fun note(msg:String,duration:Float=3f){
        brief=0f
        hint=msg
        remain=duration
        Log.i("Tide","$msg | $cm cm, hunger=$hunger, mood=$happy, power=$power")
    }
    fun tick(dt:Float,idle:Boolean,guiding:Boolean=false){
        current+=dt;curious=max(0f,curious-dt)
        if(brief<12f && current.toInt()!= (current-dt).toInt())brief+=1f
        remain-=dt
        if(receipt.isNotEmpty()){receiptTime-=dt;if(receiptTime<=0f)receipt=""}
        if(unlocked!=null){celebration-=dt;if(celebration<=0f)unlocked=null}
        if(remain<=0f && hint.isNotEmpty()) hint=""
        if(current-lastTick>=30f){elapsed();lastTick=current}
        rewardTimer-=dt
        heartTime=max(0f,heartTime-dt)
        patTime=max(0f,patTime-dt)
        if(spell!=null){
            waterTime+=dt
            if(preview && waterTime>=12f){ clearSpell();folded=page!=3 }
        }
        if(idle && !singing && !freeOrders && lesson==null && spell==null && !quiet){
            if(visit!=null){
                if(onSite)visitTime+=dt
                if(visit==Place.WINDOW && visitTime>=1.5f && !knocking){
                    cancel();knocking=true;folded=true;note("听，它在敲窗。接它回来吧",10f)
                }
                if(visitTime>(if(visit==Place.WINDOW)15f else 5f) && !(guiding && knocking))endTrip()
            }else if(!guiding && marks.isNotEmpty() && folded && !visits.watching && input.isEmpty() && (!fast || chorus)){
                nextTrip-=dt
                if(nextTrip<0f) {
                    val choice=marks.keys.maxByOrNull{ p->
                        val desire=when(p){
                            Place.BED->if(happy<45) 4 else 0
                            Place.WATER->if(happy>72) 2 else 0
                            Place.WINDOW->if(hunger<30) 2 else 0
                        }
                        kotlin.random.Random.nextInt(0,8)+(affinity[p]?:0)+desire
                    }
                    if(choice!=null)go(choice)
                }
            }
        }
    }
    fun shift(d:Float=0f,y:Float=0f,width:Float=0f){
        val m=marks[select]?:return
        val dist=sqrt(m.x*m.x+m.z*m.z).coerceAtLeast(.1f)
        val k=(dist-d).coerceIn(.75f,5f)/dist
        marks[select]=m.copy(x=m.x*k,y=(m.y+y).coerceIn(-1.5f,2f),z=m.z*k,width=(m.width+width).coerceIn(.6f,3f),auto=false)
        if(spell==null)go(select)
    }
    fun go(p:Place){
        if(p !in marks){note("请先标记"+p.title);return}
        cancel()
        knocking=false;visit=p;visitTime=0f;onSite=false
        note("正游向"+p.title)
    }
    fun endTrip(){knocking=false;visit=null;visitTime=0f;onSite=false;nextTrip=(if(fast)18f else 55f)+(current%12f)}
    fun clearSpell(){spell=null;preview=false;waterTime=0f;endTrip()}
    fun magic(s:Spell,trial:Boolean){
        if(!trial && (cm<s.size || power<s.need)){note("还需要长到 ${s.size} cm，神力达到 ${s.need}");return}
        if(!trial && s!=Spell.DEEP && s.target !in marks){select=s.target;page=2;note("先在房间中标记"+s.target.title);return}
        endTrip()
        cancel();if(!trial && s!=Spell.POOL){voyage=true;save()};preview=trial;spell=s;waterTime=0f;folded=true
        note(if(trial)"预览 12 秒 · 不改变进度" else "已开启"+s.title)
    }
    private fun award(kind:CareKind,joy:Int){
        val old=cm
        val prior=power
        g.grow(kind,now())
        cm=g.millimetres/10
        // The early milestones reward skill, the final one requires adulthood.
        power=max(power,min(100,(g.millimetres-300)/16+learn.values.sum()*4+
            (if(chorus)9 else 0)+(if(touched)5 else 0)+seen.countOneBits()*3+
            (if(g.recall)5 else 0)+min(5,g.motion/10)+min(15,interaction/2)))
        happy=min(100,happy+joy)
        Spell.entries.lastOrNull { s ->
            (old<s.size || prior<s.need) && cm>=s.size && power>=s.need
        }?.let{ s->unlocked=s;spellChoice=s;celebration=9f }
        if(cm!=old) heartTime=1.7f
        save()
    }
    fun sing(){
        visits.responded(Wish.DUET)
        if(!chorus){chorus=true;award(CareKind.SONG,8);note("第一次合唱  ·  它想带你看海",5f)}
        else {
            if(current-lastSong>30f)award(CareKind.SONG,4)
            note("它记得这段旋律",5f)
        }
        lastSong=current;save()
    }
    fun meal(training:Boolean=false){
        visits.responded(Wish.FOOD)
        tasted=true
        hunger=max(0,hunger-(if(training)4 else 26))
        g.condition(if(training)3 else 12);award(if(training && fast)CareKind.PRACTICE_MEAL else CareKind.MEAL,if(training)2 else 6)
        note("吃饱了一点  ·  体长 $cm cm  ·  神力 $power")
    }
    fun comfort(training:Boolean=false){
        if(patTime>0f) return
        visit?.takeIf{onSite}?.let{affinity[it]=min(5,(affinity[it]?:0)+1)}
        endTrip()
        if(!training){touched=true;visits.responded(Wish.CHEEK)}
        patTime=2f;heartTime=1.65f
        val rewarded=rewardTimer<=0
        if(rewarded) rewardTimer=25f
        val before=happy
        if(rewarded){g.condition(5);award(CareKind.PAT,9)} else save()
        note(if(before==100)"它舒服地眯起了眼睛" else "它蹭了蹭你  ·  心情 +${happy-before}")
    }
    fun head(){
        if(singing){echo?.invoke();return}
        if(current-lastCue in .13f..1.6f){lastCue=-4f;comfort()}
        else if(current-lastCue>1.6f){lastCue=current;note("再摸一下",1.6f)}
    }
    var homecoming:(()->Unit)?=null
    var echo:(()->Unit)?=null
    
    fun slept(){
        if(!restBonus || g.sick){
            g.condition(45);restBonus=true;award(CareKind.SLEEP,10)
        }
    }
}

