package com.ikuka.tide.content

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.*
import com.pico.spatial.ui.design.Text
import kotlin.math.*

private val nightInk=Color(0xFF112F39)
private val parchment=Color(0xFFFFF9EC)
private val ochre=Color(0xFFD7663B)
private val oceanInk=Color(0xFF175865)
private val stone=Color(0xFF41616A)
private val edge=RoundedCornerShape(15.dp)
private data class Beat(val no:Int,val title:String,val direction:String,val verb:String="",val run:()->Unit={})

/** Advance only when an observable in-world result is true. No scripted timer rewards. */
private fun beat(p:Pet):Beat{
    val l=p.life
    val left=3-(l.learn[Cue.WAVE]?:0)
    val idle=p.mood==Mood.ROAM
    val near=p.mood==Mood.COME && p.settled
    return when{
        l.spell!=null->Beat(7,"它把大海带回来了","坐着环顾四周，准备好再回来。","回到房间"){p.finishTour()}
        l.finish->Beat(7,"这是它送你的海","接下来是环绕海景，请坐稳。","去看海"){p.silence();l.magic(Spell.DEEP,l.cm<150 || l.power<100)}
        l.singing && l.waiting->Beat(6,"轮到你了   ${l.beats+1} / 3",if(l.gestureOn)"拍一次手，或点鲸鱼回应。" else "光圈亮着时，点鲸鱼或右侧回应。","回应"){p.touch()}
        l.singing->Beat(6,"听它唱完这一声","等到光圈亮起，再回应它。")
        p.mood==Mood.NAP->Beat(1,"它还在做梦","轻点睡着的小鲸，或点右侧唤醒。","轻轻唤醒"){p.touch()}
        p.mood==Mood.WAKE->Beat(1,"早安，小家伙","看，它正慢慢舒展开尾巴。")
        p.mood==Mood.EAT->Beat(2,if(p.settled)"一口吞下去了" else "它闻到了磷虾","等它吃完，我们来教它一个暗号。")
        !l.tasted && idle && l.hunger>=10->Beat(2,"第一顿早餐","放一小份磷虾，看它追过来。","投喂磷虾"){p.action(Mood.EAT)}
        left>0 && l.responded->Beat(3,if(left==3)"它歪了歪头" else "它在等你的回应","还剩 ${l.window} 秒，点一下奖励轻抚。","奖励轻抚"){l.reward()}
        left>0 && idle->Beat(3,if(l.window<=0 && l.hint.startsWith("再示范"))"没关系，再来一次" else "跟它约个暗号   ${4-left} / 3",
            if(l.gestureOn)"跟着小窗抬手两次，也可以点右侧。" else if(left==3)"点右侧示范招手，再给它轻抚。" else "再招手一次，然后给它奖励。","上招两次"){
            p.wave()
        }
        !l.g.recall && idle->Beat(3,"这回，先别给奖励","做同样的动作，看看它还认不认得。","上招两次"){p.wave()}
        !l.g.recall->Beat(3,"它听懂了","不用食物，它也会朝你游来。")
        !l.touched && p.canTouch->Beat(4,if(l.hint=="再摸一下")"再摸一下" else "它在等你摸摸头","连点两次鲸鱼或右侧按钮，间隔半秒。","摸摸头"){p.touch()}
        l.knocking->Beat(5,"听，有人在敲窗","点舷窗上方的「接它回家」，或点右侧。","接它回来"){l.greet()}
        l.visit==Place.WINDOW->Beat(5,"跟着它看向舷窗","等它在窗边停下，听听它的暗号。")
        l.g.windows==0 && idle->Beat(5,"它想去远一点的地方","打开一扇海底舷窗，让它去探险。","去窗边"){p.windowTrip()}
        l.g.windows==0->Beat(4,"它舒服地眯起了眼睛","让它蹭一会儿，等它松开。")
        idle || near->Beat(6,"和它合唱一段","每次看到光圈，回应一声。总共三声。","开始合唱"){p.song()}
        else->Beat(5,"它正循声回来","等它游近，听一听它的歌。")
    }
}

@Composable private fun Words(s:String,n:Int,c:Color=nightInk){
    Text(s,fontSize=n.sp,color=c,maxLines=1)
}
@Composable private fun Command(s:String,light:Boolean=false,act:()->Unit){
    Row(Modifier.height(73.dp).widthIn(min=182.dp).clip(edge)
        .background(if(light)parchment else oceanInk).clickable(onClick=act).padding(horizontal=22.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.Center){
        val c=if(light)nightInk else parchment
        Words(s,25,c)
        Spacer(Modifier.width(16.dp))
        Canvas(Modifier.size(23.dp)){
            val w=size.width
            val tip=Offset(w*.92f,w*.5f)
            for(i in -1..1)drawLine(c,Offset(if(i==0)0f else .57f*w,(.5f+i*.34f)*w),tip,.09f*w,StrokeCap.Round)
        }
    }
}
@Composable private fun Link(s:String,c:Color,act:()->Unit){
    Box(Modifier.height(54.dp).clip(edge).clickable(onClick=act).padding(horizontal=15.dp),contentAlignment=Alignment.Center){Words(s,20,c)}
}

// A continuous hand-drawn sounding line and a moving buoy show the current stop.
@Composable private fun Sounding(no:Int){
    Canvas(Modifier.width(235.dp).height(22.dp)){
        val w=size.width;val h=size.height
        val path=Path()
        for(k in 0..120){
            val x=k/120f
            val y=h*(.5f+.22f*sin(x*6f*PI.toFloat()))
            if(k==0)path.moveTo(0f,y) else path.lineTo(x*w,y)
        }
        drawPath(path,stone.copy(alpha=.45f),style=Stroke(1.5.dp.toPx()))
        for(k in 0..6){
            val center=Offset(k*w/6,h*.5f)
            drawCircle(if(k+1<=no)ochre else stone.copy(alpha=.4f),if(k+1==no)6.dp.toPx() else 3.dp.toPx(),center)
        }
    }
}

@Composable internal fun WalkingTour(n:Nursery){
    val p=n.pet
    val l=p.life
    val b=beat(p)
    val time=drawTime(l)
    Column(Modifier.width(854.dp).padding(top=49.dp),horizontalAlignment=Alignment.CenterHorizontally){
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(parchment).padding(29.dp,21.dp),
            verticalArrangement=Arrangement.spacedBy(13.dp)){
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                Words("0${b.no}    /    07",20,ochre)
                Spacer(Modifier.width(26.dp));Sounding(b.no)
                Spacer(Modifier.weight(1f));Words("小蓝鲸     ${l.cm} cm",21,stone)
            }
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(6.dp)){
                    Words(b.title,32)
                    Words(b.direction,22,stone)
                }
                if(b.verb.isNotEmpty())Command(b.verb,act=b.run)
                else Canvas(Modifier.width(114.dp).height(48.dp)){
                    for(i in 0..12){
                        val a=(.15f+.7f*abs(sin(i*.58f-time.value*3.8f)))*size.height*.5f
                        drawLine(ochre,Offset(i*size.width/14,size.height/2-a),Offset(i*size.width/14,size.height/2+a),4.dp.toPx(),StrokeCap.Round)
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        if(l.spell==null)Row(Modifier.clip(edge).background(nightInk.copy(alpha=.90f)),verticalAlignment=Alignment.CenterVertically){
            if(p.teachingWave)Link(if(l.gestureOn)"关闭手势" else if(l.access.isEmpty())"开启手势" else "等待授权",parchment){if(l.access.isEmpty())l.access="hand"}
            Link("自由陪伴",parchment){p.finishTour()}
        }
    }
}

@Composable internal fun Afterglow(n:Nursery){
    val p=n.pet
    Column(Modifier.width(806.dp).padding(top=34.dp).clip(RoundedCornerShape(24.dp)).background(parchment).padding(28.dp),
        verticalArrangement=Arrangement.spacedBy(15.dp)){
        Words("它记得你了。",34)
        Words("从 30 到 ${p.life.cm} 厘米，学会招手，第一次敲窗，第一次合唱。",22,stone)
        Row(verticalAlignment=Alignment.CenterVertically){
            Command("继续陪伴"){p.farewell=false}
            Link("再看一次海",stone){p.farewell=false;p.life.magic(Spell.DEEP,p.life.cm<150 || p.life.power<100)}
            Spacer(Modifier.weight(1f))
            Link(if(p.confirm)"确认重玩演示" else "下一位体验",ochre){
                if(p.confirm)n.choose(true,true) else p.confirm=true
            }
        }
    }
}

// Use scene time, so the two beats slow down with the animal on low frame rates.
// Read state only during drawing. The surrounding buttons keep stable hit areas.
@Composable private fun drawTime(l:Life):State<Float>{
    val time=remember(l){mutableStateOf(l.current)}
    LaunchedEffect(l){
        while(true){time.value=l.current;kotlinx.coroutines.delay(40)}
    }
    return time
}
@Composable internal fun WaveLesson(l:Life){
    val time=drawTime(l)
    val start=remember(l){l.current}
    Row(Modifier.height(61.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)){
        Canvas(Modifier.size(74.dp,61.dp)){
            val u=size.height/64f
            val beat=((time.value-start)%2.25f)/.78f
            val lift=if(beat>=2f)0f else .5f-.5f*cos(6.283185f*beat)
            val y=(19f-17f*lift)*u
            val cream=Color(0xFFFFDCAB)
            fun line(x:Float,a:Float,z:Float,b:Float)=drawLine(cream,Offset(x*u,a*u+y),Offset(z*u,b*u+y),5*u,StrokeCap.Round)
            for(i in 0..3)line(18f+i*6,25f,18f+i*6,7f+abs(i-1)*4)
            line(18f,31f,8f,21f)
            drawRoundRect(cream,Offset(15f*u,y+19*u),androidx.compose.ui.geometry.Size(24*u,21*u),androidx.compose.ui.geometry.CornerRadius(9*u))
            for(i in 0..1){
                val c=if(beat>i+.35f)cream else Color(0xFF719694)
                val a=(39f-i*15f)*u
                for(k in listOf(-1,1))drawLine(c,Offset((56+8*k)*u,a),Offset(56*u,a-7*u),3.6f*u,StrokeCap.Round)
            }
        }
        Column{
            Words(if(l.learn[Cue.WAVE]==3)"这次它会来吗？" else "手掌向上抬两次",21,parchment)
            Words(if(!l.gestureOn)"点下方按钮示范" else if(l.handStatus.contains("等待"))"让手掌进入视野" else "抬起，放下，再抬起",17,Color(0xFFBCE3D8))
        }
    }
}
