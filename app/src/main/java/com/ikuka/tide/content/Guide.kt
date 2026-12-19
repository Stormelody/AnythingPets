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
    val idle=p.mood==Mood.ROAM
    val near=p.mood==Mood.COME && p.settled
    return when{
        p.demoWall!=null->Beat(3,"看它怎样绕开测试墙","右边的网格是虚拟墙，观察它何时转身。","继续训练"){p.toggleWall()}
        l.spell!=null->Beat(7,"它把大海带回来了","坐着环顾四周，准备好再回来。","回到房间"){p.finishTour()}
        l.finish || idle && p.tested && l.chorus && l.touched && p.duet.saved!=null->
            Beat(7,"它记住了你的节奏","坐稳去看海，回来听它唱给你。","去看海"){p.silence();l.magic(Spell.DEEP,l.cm<150 || l.power<100)}
        l.singing && l.waiting->Beat(6,"轮到你了   ${l.beats+1} / 3",if(l.gestureOn)"拍一次手，或点鲸鱼回应。" else "光圈亮着时，按你的节奏点一下小鲸。","回应"){p.touch()}
        l.singing->Beat(6,"听它唱完这一声","等到光圈亮起，再回应它。")
        p.mood==Mood.NAP->Beat(1,"它还在做梦","轻点睡着的小鲸，或点右侧唤醒。","轻轻唤醒"){p.touch()}
        p.mood==Mood.WAKE->Beat(1,"早安，小家伙","看，它正慢慢舒展开尾巴。")
        p.mood==Mood.EAT->Beat(if(l.learn[Cue.WAVE]==MASTERY)3 else 2,
            if(p.settled)"吃到了！开饭成功 ${l.learn[Cue.CLAP]} / 3" else "它正在追磷虾",
            if(p.settled)l.feedback else "吃到这一口才算成功。")
        p.mood==Mood.COME && (!p.settled || p.targetCue!=null)->Beat(if(l.windowCalls>0)5 else 3,
            if(p.settled)"游到了！过来成功 ${l.learn[Cue.WAVE]} / 3" else "它正在游向你",
            if(p.settled)l.feedback else "等它游到身边，才算完成口令。")
        !l.touched && p.canTouch->Beat(4,if(p.firstPat)"它把脸颊凑过来了" else "它在等你摸摸头",
            if(p.firstPat)"再摸一次，看它怎么回应你。" else "轻点两次小鲸，也可以用右边的按钮。","摸摸头"){p.touch()}
        l.visit==Place.WINDOW->Beat(5,"跟着它看向舷窗","等它在窗边停下，听听它的暗号。")
        l.windowCalls==0 && idle->Beat(5,"它想去远一点的地方","打开一扇海底舷窗，让它去探险。","去窗边"){p.windowTrip()}
        l.windowCalls==0->Beat(4,"它舒服地眯起了眼睛","让它蹭一会儿，等它松开。")
        idle || near->Beat(6,"和它合唱一段","回应三声，它会记住你的节奏。","开始合唱"){p.song()}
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
    if(p.practicing || l.lesson!=null){Practice(p);return}
    val b=beat(p)
    val time=drawTime(l)
    Column(Modifier.width(854.dp).padding(top=49.dp),horizontalAlignment=Alignment.CenterHorizontally){
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(parchment).padding(29.dp,21.dp),
            verticalArrangement=Arrangement.spacedBy(13.dp)){
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                Words("0${b.no}    /    07",20,ochre)
                Spacer(Modifier.width(26.dp));Sounding(b.no)
                Spacer(Modifier.weight(1f))
                if(p.bearing.isNotEmpty())Words(p.bearing+"     ",22,ochre)
                if(b.no==4 && !l.touched)Words("轻抚 ${if(p.firstPat)1 else 0} / 2      ",20,oceanInk)
                if(l.receipt.isNotEmpty() && p.bearing.isEmpty())Words(l.receipt+"    ",20,ochre)
                Words("互动值 ${l.interaction}    ",22,oceanInk)
                Words("${l.cm} cm",20,stone)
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
        if(l.spell==null && p.demoWall==null)Row(Modifier.clip(edge).background(nightInk.copy(alpha=.90f)),verticalAlignment=Alignment.CenterVertically){
            Link("自由陪伴",parchment){p.finishTour()}
        }
    }
}

@Composable internal fun Afterglow(n:Nursery){
    val p=n.pet
    Column(Modifier.width(806.dp).padding(top=34.dp).clip(RoundedCornerShape(24.dp)).background(parchment).padding(28.dp),
        verticalArrangement=Arrangement.spacedBy(15.dp)){
        Words("它记住了你们的约定",32)
        Words("互动值 ${p.life.interaction}    ·    开饭 ${p.life.mealsOnCue} 次    ·    过来 ${p.life.calls} 次",22,stone)
        Row(verticalAlignment=Alignment.CenterVertically){
            Command("自由发令"){p.farewell=false;p.confirm=false;p.openOrders()}
            Link("教它翻身",stone){p.farewell=false;p.confirm=false;p.startLesson(Cue.ROLL,false)}
            Link("听它唱回来",stone){p.replay()}
            Link("再看一次海",stone){p.farewell=false;p.life.magic(Spell.DEEP,p.life.cm<150 || p.life.power<100)}
            Spacer(Modifier.weight(1f))
            Link(if(p.confirm)"确认重玩" else "下一位体验",ochre){
                if(p.confirm)n.choose(true,true) else p.confirm=true
            }
        }
        if(p.confirm)Words("重玩只会清空演示档。选「自由发令」保留进度。",20,ochre)
    }
}

@Composable internal fun SongMemory(p:Pet){
    val tune=p.duet.saved?:return
    val time=drawTime(p.life)
    Row(Modifier.padding(top=98.dp).clip(RoundedCornerShape(24.dp)).background(nightInk.copy(alpha=.92f))
        .padding(25.dp,15.dp),verticalAlignment=Alignment.CenterVertically,
        horizontalArrangement=Arrangement.spacedBy(22.dp)){
        Column(verticalArrangement=Arrangement.spacedBy(6.dp)){
            Words(if(p.sung==0)"等它游近，听一听" else "你们的节奏   ${p.sung} / 3",24,parchment)
            Canvas(Modifier.size(282.dp,42.dp)){
                val w=size.width;val h=size.height
                val mid=h*.5f
                val clock=time.value
                drawLine(stone,Offset(0f,mid),Offset(w,mid),2.dp.toPx())
                for(i in 0..2){
                    val x=w*(.07f+.86f*tune.at(i)/tune.duration)
                    val pt=Offset(x,mid)
                    val c=if(i<p.sung)Color(0xFFFAD18E) else stone
                    drawCircle(c,6.dp.toPx(),pt)
                    if(i==p.sung-1)drawCircle(c.copy(alpha=.78f),h*(.34f+.09f*sin(clock*6f)),pt,style=Stroke(2.dp.toPx()))
                }
            }
        }
        Link("收起",parchment){p.stopReplay()}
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

@Composable private fun StrokeBar(p:Pet,save:Boolean=false){
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp),
        verticalAlignment=Alignment.CenterVertically){
        StrokeKey.entries.forEach{k->
            Box(Modifier.weight(1f).height(64.dp).clip(edge).background(oceanInk)
                .clickable(enabled=p.canInput){p.stroke(k)},contentAlignment=Alignment.Center){
                Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
                    Canvas(Modifier.size(25.dp)){
                        val w=size.width
                        fun line(a:Float,b:Float,x:Float,y:Float)=drawLine(parchment,Offset(a*w,b*w),Offset(x*w,y*w),w*.09f,StrokeCap.Round)
                        if(k==StrokeKey.LIFT){
                            line(.5f,.88f,.5f,.12f);line(.5f,.12f,.2f,.43f);line(.5f,.12f,.8f,.43f)
                        }else if(k==StrokeKey.CLAP){
                            line(.04f,.24f,.32f,.52f);line(.04f,.80f,.32f,.52f)
                            line(.96f,.24f,.68f,.52f);line(.96f,.80f,.68f,.52f)
                        }else{
                            val tip=if(k==StrokeKey.LEFT).1f else .9f
                            line(1-tip,.5f,tip,.5f);line(tip,.5f,.5f,.17f);line(tip,.5f,.5f,.83f)
                        }
                    }
                    Words(k.title,23,parchment)
                }
            }
        }
        if(save)Command("保存动作"){p.bind()}
    }
}

@Composable private fun InputLinks(l:Life){
    Link(if(l.gestureOn)"关闭手势" else if(l.access.isEmpty())"开启手势" else "等待授权",parchment){if(l.access.isEmpty())l.access="hand"}
    if(l.input.isNotEmpty())Link("撤销一步",parchment){l.input=l.input.dropLast(1);l.feedback="";l.handDeadline=-1f}
}

@Composable private fun Responding(p:Pet){
    Box(Modifier.fillMaxWidth().height(64.dp).clip(edge).background(oceanInk.copy(alpha=.09f)),contentAlignment=Alignment.Center){
        Words(when{
            p.life.retrying->"等它回过神来…"
            p.mood==Mood.ROLL->if(p.turning)"看，尾巴也跟着翻过来了" else "它正在找地方翻身"
            p.settled->p.life.receipt.ifEmpty{"它在你身边"}
            p.mood==Mood.EAT->"正在追磷虾"
            else->"正朝你游来"
        },23,oceanInk)
    }
}

@Composable internal fun FreeOrders(p:Pet){
    val l=p.life
    val busy=p.mood!=Mood.ROAM || l.retrying
    Column(Modifier.width(828.dp).padding(top=12.dp),horizontalAlignment=Alignment.CenterHorizontally){
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(parchment)
            .padding(24.dp,18.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                Words("自由发令",28)
                Spacer(Modifier.width(24.dp))
                Words(caption(l.input).ifEmpty{if(busy)"小鲸听到了" else if(p.bearing.isNotEmpty())p.bearing else "等你做动作"},22,stone)
                Spacer(Modifier.weight(1f))
                Words("互动值 ${l.interaction}",22,oceanInk)
            }
            if(l.showAnswer){
                l.signals.known.forEach{k->
                    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                        Words(k.result,21,oceanInk)
                        Spacer(Modifier.width(28.dp))
                        Words(l.signals.name(k),20,stone)
                        Spacer(Modifier.weight(1f))
                        Words(if(l.learn[k]==MASTERY)"已掌握   ·   ${l.total(k)} 次" else "成功 ${l.learn[k]} / 3",19,stone)
                    }
                }
            }
            Words(l.feedback.ifEmpty{
                if(l.input.isEmpty())"不用先选指令。做出约好的动作，看它能不能认出来。"
                else "继续第 ${l.input.length+1} 步，或撤销上一步。"
            },21,if(l.feedback.isEmpty())stone else oceanInk)
            if(busy)Responding(p) else StrokeBar(p)
        }
        Spacer(Modifier.height(9.dp))
        Row(Modifier.clip(edge).background(nightInk.copy(alpha=.95f)),verticalAlignment=Alignment.CenterVertically){
            if(!busy){
                InputLinks(l)
                Link(if(l.showAnswer)"藏起口令" else "看口令",parchment){l.showAnswer=!l.showAnswer}
                if(l.happy<50)Link("安抚它",parchment){l.comfort(training=true);l.feedback=l.hint}
                Link("去训练",parchment){l.cancel();l.folded=false;l.page=1}
            }
            Link("收起",parchment){l.cancel()}
        }
    }
}

@Composable internal fun Practice(p:Pet){
    val l=p.life
    val c=p.training?:return
    val chosen=l.lesson!=null || l.signals.code(c).isNotEmpty()
    val n=l.learn[c]?:0
    val saved=l.signals.code(c).isNotEmpty()
    val rec=l.recording
    val busy=p.mood!=Mood.ROAM || l.retrying
    val hidden=l.knocking && !l.showAnswer
    val conflict=if(rec && l.input.isNotEmpty())l.signals.conflict(c,l.input) else null
    val second=l.signals.basics.any{l.learn[it]==MASTERY}
    Column(Modifier.width(864.dp).padding(top=13.dp),horizontalAlignment=Alignment.CenterHorizontally){
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(parchment)
            .padding(25.dp,18.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                Words(if(!p.guided)"口令训练" else if(l.knocking)"05   /   07" else if(second)"03   /   07" else "02   /   07",19,ochre)
                Spacer(Modifier.width(24.dp))
                Words("智力 ${l.g.brain}     心情 ${l.happy}     亲密 ${l.g.bond}",20,stone)
                Spacer(Modifier.weight(1f))
                if(chosen && !rec)Words(if(n==MASTERY)"已掌握     " else "听从率 ${l.odds(c)}%     ",20,ochre)
                Words("互动值 ${l.interaction}",22,oceanInk)
            }
            if(!chosen){
                Words(if(second)"学会「${l.signals.basics.first{it!=c}.result}」了！再教它「${c.result}」" else "想先教它什么？",31)
                Words(if(second)"换一组不同的动作。它会分辨这两个指令。" else "自己录一组动作。重复做，等它成功三次就学会了。",22,stone)
                Row(horizontalArrangement=Arrangement.spacedBy(13.dp)){
                    l.signals.basics.filter{l.learn[it]!=MASTERY}.forEach{k->
                        Command("录制「${k.result}」"){p.startLesson(k,true)}
                    }
                }
            }else{
                Row(verticalAlignment=Alignment.CenterVertically){
                    Words(when{
                        rec->"录制「${c.result}」"
                        busy && !p.settled && !l.retrying->"回应「${c.result}」"
                        l.knocking->"叫它回来"
                        else->"练习「${c.result}」"
                    },29)
                    Spacer(Modifier.width(22.dp))
                    if(rec)Words(caption(l.input).ifEmpty{"等待第一个动作"},23,oceanInk)
                    else if(hidden)Words(caption(l.input).ifEmpty{"还记得「过来」怎么做吗？"},22,stone)
                    else {
                        val code=l.signals.code(c)
                        code.forEachIndexed{i,d->
                            Words(caption(d.toString()),22,if(i<l.input.length)ochre else oceanInk)
                            if(i!=code.lastIndex)Words("  ›  ",22,stone)
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    Words(if(rec)"${l.input.length} / 4" else if(n==MASTERY)"已完成 ${l.total(c)} 次" else "成功 $n / 3",21,stone)
                }
                val help=when{
                    conflict!=null && l.input.startsWith(l.signals.code(conflict))->"会先触发「${conflict.result}」，撤销一步再换个动作。"
                    conflict!=null->"和「${conflict.result}」开头相同，下一步试试不同的动作。"
                    l.feedback.isNotEmpty()->l.feedback
                    rec && c==Cue.ROLL && !saved->"用左挥或右挥决定翻身方向，也可以任选动作。录好后保存。"
                    rec && saved->"保存新动作会重练这一条，已得互动值保留。"
                    rec->"依次点选或开启手势，录 1 至 4 步，再保存。"
                    busy->"等它完成动作，才会增加互动值。"
                    l.knocking->"它在窗边等你。再做一次你们约好的动作。"
                    n==MASTERY->"已经学会。再做一次，每次完成仍有奖励。"
                    else->"照着上面的顺序做。智力和心情会影响它是否听从。"
                }
                Words(help,21,if(l.feedback.isEmpty())stone else Color(0xFF994529))
                if(busy)Responding(p) else StrokeBar(p,rec && conflict==null && l.input.isNotEmpty())
            }
        }
        Spacer(Modifier.height(9.dp))
        Row(Modifier.clip(edge).background(nightInk.copy(alpha=.95f)),verticalAlignment=Alignment.CenterVertically){
            if(!busy && chosen){
                InputLinks(l)
                if(l.knocking)Link(if(hidden)"给点提示" else "藏起提示",parchment){l.showAnswer=hidden}
                if(rec)Link("取消录制",parchment){
                    l.cancel()
                    if(!p.guided){l.folded=false;l.page=1}
                }
                else if(!l.knocking){
                    if(!p.guided)Link("自由发令",parchment){p.openOrders()}
                    Link("重录",parchment){p.startLesson(c,true)}
                    Link("安抚它",parchment){l.comfort(training=true);l.feedback=l.hint}
                }
            }
            if(!chosen && p.guided)Link("试试避墙",parchment){p.toggleWall()}
            if(p.guided)Link("自由陪伴",parchment){p.finishTour()}
            else Link("返回手账",parchment){l.cancel();l.folded=false;l.page=1}
        }
    }
}
