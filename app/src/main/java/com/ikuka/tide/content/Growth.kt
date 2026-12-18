package com.ikuka.tide.content

import androidx.compose.runtime.*
import kotlin.math.*
import kotlin.random.Random

/** A care day is a 24 h bucket relative to adoption, independent of timezone. */
internal class Growth(private val store:android.content.SharedPreferences, val fast:Boolean, now:Long){
    private val born=store.getLong("born",now)
    private var day=store.getInt("day",0)
    private var mask=store.getInt("mask",0)
    var careDays by mutableIntStateOf(store.getInt("days",0))
    var millimetres by mutableIntStateOf(store.getInt("mm",300))
    var brain by mutableIntStateOf(store.getInt("brain",Random.nextInt(18,34)))
    var bond by mutableIntStateOf(store.getInt("bond",Random.nextInt(17,31)))
    var hp by mutableIntStateOf(store.getInt("hp",Random.nextInt(78,96)))
    var sick by mutableStateOf(store.getBoolean("sick",false))
    var seconds by mutableIntStateOf(store.getInt("seconds",0))
    var returns by mutableIntStateOf(store.getInt("returns",0))
    var recall by mutableStateOf(store.getBoolean("recall",false))
    var windows by mutableIntStateOf(store.getInt("windows",0))
    var style by mutableIntStateOf(store.getInt("style",Random.nextInt(-2,3)))
    private var lastPat=store.getLong("pat",0L)
    val motion get()=min(100,(millimetres-300)/18+seconds/(if(fast) 3 else 180))
    val temperament get()=when{style>=5->"爱撒娇";style<=-5->"爱探险";else->"慢热"}
    val achievements get()=(if(recall)1 else 0)+(if(windows>0)1 else 0)+(if(millimetres>=1500)1 else 0)
    val capacity get()=1+((brain+bond+hp+motion+seconds/60+achievements*40)/420).coerceIn(0,2)
    fun save(e:android.content.SharedPreferences.Editor){
        e.putLong("born",born).putInt("day",day).putInt("mask",mask).putInt("days",careDays)
            .putInt("mm",millimetres).putInt("brain",brain).putInt("bond",bond).putInt("hp",hp)
            .putBoolean("sick",sick).putInt("seconds",seconds).putInt("returns",returns)
            .putBoolean("recall",recall).putInt("windows",windows).putInt("style",style).putLong("pat",lastPat)
    }
    fun condition(delta:Int){
        hp=(hp+delta).coerceIn(15,100)
        if(hp<=35)sick=true
        if(hp>=55)sick=false
    }
    fun grow(kind:CareKind,now:Long){
        val bucket=((now-born)/86400000L).toInt()
        if(bucket>day){day=bucket;mask=0}
        val bit=1 shl kind.ordinal
        val first=mask and bit==0
        if(kind==CareKind.PAT){
            if(now-lastPat in 0L..24999L)return
            lastPat=now
        }
        if(mask==0)careDays++
        val mm=when{
            fast->kind.bonus
            !first->0
            mask==0->40
            mask.countOneBits()==1->22
            mask.countOneBits()==2->if(day%7==6)22 else 24
            else->0
        }
        millimetres=min(1500,millimetres+mm)
        mask=mask or bit
        if(first || kind==CareKind.LESSON || kind==CareKind.RECALL && returns<=3){
            brain=min(100,brain+kind.intellect)
            bond=min(100,bond+kind.affection)
            style=(style+kind.tendency).coerceIn(-15,15)
        }
    }
}
internal enum class CareKind(val bonus:Int,val intellect:Int,val affection:Int,val tendency:Int){
    PRACTICE_MEAL(40,0,1,0),MEAL(130,0,4,1),PAT(150,0,9,6),LESSON(200,9,2,-1),SONG(250,3,8,3),
    RECALL(50,4,6,2),VISIT(110,4,1,-6),WINDOW(150,6,4,-4),SLEEP(50,0,1,1),
    FOLLOW(75,3,4,1)
}
