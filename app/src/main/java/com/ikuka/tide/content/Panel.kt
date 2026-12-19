package com.ikuka.tide.content

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.*
import com.pico.spatial.ui.design.Text
import kotlin.math.*

private val ink=Color(0xFF132E35)
private val aqua=Color(0xFFFFDCAB)
private val gold=Color(0xFFFFB079)
private val mist=Color(0xFFC6DFED)
private val iris=Color(0xFFB9DFD3)
private val glass=Color(0xF315343B)
private val chip=Color(0xFF31565A)
private val shell=RoundedCornerShape(22.dp)
private val card=RoundedCornerShape(14.dp)

@Composable private fun Label(s:String,c:Color=Color.White,n:Int=20){
    Text(s,color=c,fontSize=n.sp,maxLines=1)
}
@Composable private fun Line(gap:Int=12,body:@Composable RowScope.()->Unit){
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(gap.dp),verticalAlignment=Alignment.CenterVertically,content=body)
}
@Composable private fun Glyph(id:Int,c:Color,sz:Int=27){
    Canvas(Modifier.size(sz.dp)){
        val w=size.width/24
        fun pt(x:Int,y:Int)=Offset(w*x,w*y)
        fun edge(x:Int,y:Int,a:Int,b:Int)=drawLine(c,pt(x,y),pt(a,b),1.8f*w,StrokeCap.Round)
        fun orb(x:Int,y:Int,r:Int)=drawCircle(c,w*r,pt(x,y),style=Stroke(1.65f*w))
        when(id){
            0->{
                val p=Path().apply{
                    moveTo(12*w,21*w)
                    cubicTo(-9*w,7*w,6*w,-1*w,12*w,7*w)
                    cubicTo(18*w,-1*w,33*w,7*w,12*w,21*w)
                }
                drawPath(p,c,style=Stroke(1.8f*w))
            }
            1->{edge(9,17,9,5);edge(9,5,20,3);edge(20,3,20,15);orb(6,17,3);orb(17,15,3)}
            2->{edge(2,11,12,3);edge(12,3,22,11);edge(5,10,5,20);edge(5,20,19,20);edge(19,20,19,10);edge(12,15,12,20)}
            3->{for(k in 0..3){
                val a=PI.toFloat()*k*.5f
                val p=pt(11,13)+Offset(cos(a),sin(a))*w*9f
                for(j in listOf(-1,1))drawLine(c,p,pt(11,13)+Offset(cos(a)-j*sin(a),sin(a)+j*cos(a))*w*2.55f,1.65f*w,StrokeCap.Round)
            };edge(19,2,19,7);edge(16,5,22,5)}
            4->{edge(3,5,3,18);edge(21,5,21,18);edge(12,7,12,20);for(x in listOf(3,21)){edge(x,5,12,7);edge(x,18,12,20)}}
            5->{orb(12,12,4);orb(12,12,9);drawCircle(c,1.5f*w,pt(12,12))}
            6->{val p=Path().apply{moveTo(w*2,12*w);quadraticTo(w*8,w*2,w*17,w*11);lineTo(w*22,7*w);lineTo(w*22,17*w);lineTo(w*17,13*w);quadraticTo(w*8,w*22,w*2,w*12)};drawPath(p,c,style=Stroke(w*1.65f));drawCircle(c,1.25f*w,pt(8,12))}
            7->{edge(5,8,12,15);edge(12,15,19,8)}
            8->{for(x in listOf(6,17))for(y in listOf(6,17))orb(x,y,3)}
            9->{orb(12,12,8);drawCircle(c,w*3,pt(12,12))}
        }
    }
}
@Composable private fun Key(s:String,primary:Boolean=false,enabled:Boolean=true,icon:Int=-1,act:()->Unit){
    val c=when{!enabled->mist.copy(alpha=.6f);primary->ink;else->Color.White}
    Row(Modifier.height(54.dp).clip(RoundedCornerShape(14.dp)).background(when{!enabled->chip.copy(alpha=.46f);primary->aqua;else->chip})
        .clickable(enabled=enabled,onClick=act).padding(horizontal=17.dp),
        horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically){
        if(icon>=0)Glyph(icon,c,25)
        Label(s,c)
    }
}
@Composable private fun Crest(){
    Canvas(Modifier.size(61.dp)){
        val w=size.width
        drawCircle(Color(0xFF2B6071))
        val shape=Path().apply{
            moveTo(.12f*w,.54f*w)
            cubicTo(.13f*w,.29f*w,.55f*w,.31f*w,.72f*w,.54f*w)
            lineTo(.86f*w,.36f*w);lineTo(.86f*w,.62f*w);lineTo(.69f*w,.6f*w)
            cubicTo(.48f*w,.79f*w,.12f*w,.74f*w,.12f*w,.54f*w)
        }
        drawPath(shape,aqua)
        drawCircle(ink,.036f*w,Offset(.28f*w,.51f*w))
        drawCircle(Color.White,.042f*w,Offset(.37f*w,.24f*w))
        drawCircle(aqua,.022f*w,Offset(.49f*w,.17f*w))
    }
}
@Composable private fun Trail(n:Int,max:Int=3){
    Row(horizontalArrangement=Arrangement.spacedBy(7.dp)){
        repeat(max){Box(Modifier.size(14.dp).clip(CircleShape).background(if(it<n)gold else Color(0xFF4B7185)))}
    }
}
@Composable private fun Bar(label:String,v:Int,col:Color){
    Column(Modifier.width(190.dp).clip(card).background(Color(0x852F5064)).padding(16.dp),verticalArrangement=Arrangement.spacedBy(11.dp)){
        Line{Label(label,mist);Spacer(Modifier.weight(1f));Label(v.toString(),col,24)}
        Box(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(ink)){
            if(v>0)Box(Modifier.fillMaxWidth(v/100f).fillMaxHeight().clip(CircleShape).background(col))
        }
    }
}
private fun status(p:Pet):String{
    val l=p.life
    if(p.bearing.isNotEmpty())return p.bearing
    return when(p.mood){
        Mood.NAP->"正在做梦"
        Mood.WAKE->"刚刚睡醒"
        Mood.COME->if(p.settled && l.touched && l.g.windows>0 && !l.chorus)"试试鲸歌" else if(p.settled)"连摸两下它的头" else "听见你了"
        Mood.ROLL->if(p.turning)"正在翻身" else "准备翻身"
        Mood.REST->"准备睡觉"
        Mood.EAT->if(p.settled)"吃到啦" else "闻到了食物"
        Mood.ROAM->l.visit?.let{if(l.onSite)it.verb else "游向"+it.title}?:when{
            l.g.sick->"需要休养"
            l.hunger>=75->"肚子饿了"
            l.happy<38->"想和你待一会儿"
            p.roamingWide->"探索房间"
            l.happy>85->"很开心"
            else->"自在巡游"
        }
    }
}
@Composable private fun Ribbon(p:Pet){
    val l=p.life
    val idle=p.mood==Mood.ROAM
    val nap=p.mood==Mood.NAP
    val hint=when{
        l.spell!=null->""
        l.singing->when{l.finish->"坐稳后去看海   ·   可随时恢复房间";!p.settled->"它正游过来，等它唱第一声";l.waiting->"光圈亮起了，点小蓝鲸回应它";else->"听，它要唱了"}
        p.invite->if(p.settled)p.invitation!!.reason else if(l.happy<46)"它慢慢朝你游了过来" else "它看见你了，正往这边游"
        nap->if(l.cm==30)"蜷成一团的小蓝鲸睡着了" else "小蓝鲸睡得很香"
        p.mood==Mood.WAKE->"你好，小家伙"
        l.knocking->if(l.signals.code(Cue.WAVE).isEmpty())"它在敲窗，点上方的「接它回家」" else "它在敲窗，做出「过来」的动作试试"
        l.g.sick->"它没力气了，喂食或让它睡一觉"
        l.hint.isNotEmpty()->l.hint
        l.fast && idle && l.visit==null->when{
            l.learn[Cue.WAVE]!=3->"第一课   ·   录下你的动作，教它过来"
            !l.g.recall->"做出你录好的动作"
            !l.touched->"它还在等你，点两次「摸摸头」"
            l.g.windows==0->"陪它去窗边，听听它怎么叫你"
            !l.chorus->"和它合唱三声，去看它记忆里的海"
            else->"它记得你的动作了   ·   打开手账看它的变化"
        }
        l.unlocked!=null->"新神力  ·  "+l.unlocked?.title+"     打开手账试试"
        l.brief<7f && !l.touched && p.canTouch->"试着轻点它两下"
        l.brief<12f && !l.chorus && idle->"点「鲸歌」和它合唱一段"
        else->""
    }
    Column(Modifier.padding(top=57.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(12.dp)){
        Box(Modifier.height(50.dp),contentAlignment=Alignment.Center){
            if(l.receipt.isNotEmpty() && !l.quiet)Label(l.receipt+"    互动值 "+l.interaction,gold,22)
            else if(p.canResume && !l.quiet && l.visit==null && l.lesson==null)Key("继续初遇",true){p.resumeTour()}
            else if(!l.quiet && hint.isNotEmpty())Box(Modifier.clip(CircleShape).background(glass).padding(horizontal=22.dp,vertical=9.dp)){
                Label(hint,if(l.waiting) gold else Color.White,21)
            }
        }
        Row(Modifier.clip(CircleShape).background(glass).border(1.dp,Color(0x455EBDCD),CircleShape).padding(10.dp),
            horizontalArrangement=Arrangement.spacedBy(10.dp),verticalAlignment=Alignment.CenterVertically){
            when{
                l.singing->{
                    Spacer(Modifier.width(6.dp));Glyph(1,gold);Trail(l.beats)
                    if(l.finish) Key("去看海",true,icon=3){p.silence();l.page=0;l.magic(Spell.DEEP,l.cm<150 || l.power<100)}
                    else Key("回应",true,l.waiting){p.touch()}
                    Key(if(l.finish)"完成" else "结束合唱"){p.silence()}
                }
                l.spell!=null->{
                    Label("  "+l.spell!!.title,aqua)
                    Key(if(l.preview)"结束预览" else "恢复房间",true){l.clearSpell();l.folded=l.page!=3}
                }
                p.invite->{
                    val offer=p.invitation!!
                    Crest()
                    Column{
                        Label(l.g.temperament+"   ·   心情 "+l.happy,aqua,17)
                        Label(if(!p.settled)"朝你游来" else if(p.checkingIn)"还在等你" else "想和你玩",Color.White,20)
                    }
                    Key(offer.wish.reply,true,p.settled){p.reply()}
                    Key("等会儿"){p.later()}
                    Key("静静看"){p.later();l.quiet=true}
                }
                p.demoWall!=null->{Crest();Label("虚拟测试墙",aqua);Key("移除测试墙",true){p.toggleWall()}}
                nap->{Crest();Key("轻轻唤醒",true){p.touch()};Key("图鉴"){p.catalog=true}}
                l.quiet->{Key("陪伴",icon=0){l.quiet=false}}
                p.mood==Mood.WAKE||p.mood==Mood.REST->{Crest();Label(if(p.mood==Mood.REST)"晚安，小蓝鲸  " else "伸个懒腰  ",aqua)}
                else->{
                    Crest()
                    Column(Modifier.width(148.dp)){Label("互动值 ${l.interaction}",gold,21);Label(status(p),aqua,17)}
                    if((p.settled && p.canTouch) || (idle && l.fast && l.g.recall && !l.touched && l.visit==null))Key("摸摸头",true,icon=0){l.head()}
                    else if(p.roamingWide) Key("过来",true,idle,5){p.action(Mood.COME)}
                    else if(l.signals.known.isNotEmpty())Key("自由发令",true,idle,5){p.openOrders()}
                    else Key("训练",true,idle,5){l.page=1;l.folded=false}
                    Key(if(l.hunger<10)"吃饱了" else "喂食",enabled=idle && l.hunger>=10,icon=6){p.action(Mood.EAT)}
                    Key("鲸歌",primary=l.fast && l.g.windows>0 && !l.chorus,enabled=idle || p.canTouch,icon=1){p.song()}
                    Key("手账",icon=4){l.page=0;l.folded=false}
                }
            }
        }
    }
}
@Composable private fun Care(p:Pet){
    val l=p.life
    val idle=p.mood==Mood.ROAM
    Line{Bar("饥饿",l.hunger,gold);Bar("心情",l.happy,aqua);Bar("警惕",l.vigilant,iris)}
    Line(9){
        Key("摸摸头",true,p.canTouch,0){l.head()}
        Key(if(p.roamingWide)"回到身边" else "全屋巡游",enabled=idle){
            p.roamingWide=!p.roamingWide
            if(!p.roamingWide)p.action(Mood.COME) else l.note("点「过来」就能把它叫回来")
            l.folded=true
        }
        Key("静静看",enabled=idle){l.quiet=true;l.folded=true}
        Key("晚安",enabled=idle){l.folded=true;p.action(Mood.REST)}
    }
    Label("智力 ${l.g.brain}    亲密 ${l.g.bond}    健康 ${l.g.hp}    运动探索 ${l.g.motion}    ·    ${l.g.temperament}",aqua,19)
    val liked=l.visits.favorite(l)
    val next=Spell.entries.firstOrNull{l.cm<it.size||l.power<it.need}
    Label(when{
        l.g.sick->"它有些虚弱，选「晚安」让它睡一觉。"
        l.hunger>74->"它饿了，收起手账给它喂一点小鱼吧。"
        l.happy<38->"它在等你陪伴，连摸两下头试试。"
        liked!=null->"常练「${liked.result}」    ·    回应邀请 ${l.visits.answered} 次    ·    收起手账，等它来找你"
        next!=null->"下一站  ·  "+next.title+"     "+next.size+" cm   /   神力 "+next.need
        else->"它已经长大了，去成长神力里开启环绕海景。"
    },mist,19)
}
@Composable private fun Teach(p:Pet){
    val l=p.life
    val idle=p.mood==Mood.ROAM
    for(k in l.signals.tasks){
        val n=l.learn[k]?:0
        val saved=l.signals.code(k).isNotEmpty()
        Line(9){
            Glyph(when(k){Cue.WAVE->5;Cue.CLAP->6;Cue.ROLL->3},aqua)
            Column{
                Label(k.result+"   "+if(n==MASTERY)"已掌握   ·   ${l.total(k)} 次" else if(saved)"成功 $n / 3" else if(k==Cue.ROLL)"选修" else "",Color.White,21)
                Label(l.signals.name(k),mist,17)
            }
            Spacer(Modifier.weight(1f))
            if(saved)Key("练习",false,idle){p.startLesson(k,false)}
            Key(if(saved)"重录" else "录动作",!saved,idle){p.startLesson(k,true)}
        }
    }
    Line{
        Key(if(l.gestureOn)"关闭手势" else "开启手势",enabled=l.access.isEmpty()){l.access="hand"}
        Spacer(Modifier.weight(1f))
        Label("互动值 ${l.interaction}",gold,19)
        Key("自由发令",true,idle && l.signals.known.isNotEmpty()){p.openOrders()}
    }
}
@Composable private fun Room(p:Pet){
    val l=p.life
    val idle=p.mood==Mood.ROAM
    val m=l.marks[l.select]
    var edit by remember(l.select){mutableStateOf(false)}
    Line{
        Place.entries.forEach{k->Key(k.title+if(k in l.marks)"  ✓" else "",l.select==k){l.select=k}}
        Spacer(Modifier.weight(1f))
        Key(if(l.scanning)"扫描中" else "扫描房间",enabled=l.access.isEmpty()){l.access="room"}
        Key("试试避墙",enabled=idle && l.access.isEmpty()){p.toggleWall()}
    }
    if(edit && m!=null){
        Line(7){
            Key("近"){l.shift(.2f)};Key("远"){l.shift(-.2f)}
            Key("上"){l.shift(y=.12f)};Key("下"){l.shift(y=-.12f)}
            Key("放大"){l.shift(width=.15f)};Key("缩小"){l.shift(width=-.15f)}
            Key("完成",true){edit=false}
        }
        Label("距离 "+(hypot(m.x,m.z)*100).roundToInt()+" cm     宽度 "+(m.width*100).roundToInt()+" cm",mist)
    }else{
        Label("它会"+l.select.verb+"。"+if(m==null)"看向"+l.select.title+"，再标记前方。" else if(m.auto)"已扫描定位。" else "已手动定位。",mist)
        Line{
            Key(if(m==null)"标记前方" else "重新标记",m==null,idle){l.aim=true}
            Key("游过去",m!=null,m!=null&&idle){l.go(l.select);l.folded=true}
            if(m!=null){
                Key("微调",enabled=idle){edit=true}
                Key("清除"){l.marks.remove(l.select);l.endTrip()}
            }
        }
    }
}
@Composable private fun Magic(l:Life){
    val a=l.spellChoice
    val ready=l.cm>=a.size && l.power>=a.need
    Line(16){
        Spell.entries.forEach{s->
            val ok=l.cm>=s.size&&l.power>=s.need
            Column(Modifier.width(188.dp).clip(card).background(if(s==a)Color(0xFF31585B) else chip)
                .border(1.dp,if(s==a)aqua else Color.Transparent,card).clickable{l.spellChoice=s}.padding(13.dp),
                verticalArrangement=Arrangement.spacedBy(6.dp)){
                Line(7){Glyph(3,if(ok)gold else iris,24);Label(s.title)}
                Label(if(ok)"已解锁" else "${s.size} cm  ·  神力 ${s.need}",if(ok)gold else mist,17)
            }
        }
    }
    Line{
        Key("预览 12 秒",!ready){l.magic(a,true)}
        if(ready) Key(if(a==Spell.DEEP || a.target in l.marks)"施展神力" else "标记"+a.target.title,true){l.magic(a,false)}
        else Label("还差 "+listOfNotNull(if(a.size>l.cm)"${a.size-l.cm} cm" else null, if(a.need>l.power)"${a.need-l.power} 神力" else null).joinToString("   /   "),mist,19)
    }
    Label(when(a){Spell.POOL->"床面漾起水波，它有了自己的小水池。";Spell.SEA->"透过窗，看看热带鱼游过珊瑚礁。";Spell.DEEP->"坐稳后开启环绕海景，点「恢复房间」退出。"},aqua,19)
}
@Composable private fun Book(n:Nursery){
    val p=n.pet
    val l=p.life
    if(p.confirm){
        Label(if(l.fast)"重新体验？只清空演示档。" else "放生小蓝鲸？全部日常养成数据将清零。",gold)
        Line{ Key("留下它",true){p.confirm=false}; Key(if(l.fast)"确认重玩" else "确认放生"){n.choose(l.fast,true)} }
        return
    }
    Line{Glyph(4,aqua);Label("我们的第一次",Color.White,23);Spacer(Modifier.weight(1f));Label("发现了 "+l.seen.countOneBits()+" / 3 个习性",gold,19)}
    Line(8){
        listOf("进食" to l.tasted,"抚摸" to l.touched,"合唱" to l.chorus,"学会口令" to l.learn.values.any{it==3},"看海" to l.voyage).forEach{(s,b)->
            Box(Modifier.clip(CircleShape).background(if(b)Color(0xFF285D65) else chip).padding(12.dp,10.dp)){
                Label(if(b)"✓ "+s else s,if(b)aqua else mist,18)
            }
        }
    }
    Line{
        Key("返回图鉴",true,p.mood==Mood.ROAM){l.endTrip();p.catalog=true}
        Key(if(l.fast)"重玩演示" else "放生",enabled=p.mood==Mood.ROAM){p.confirm=true}
        Key("去窗边",enabled=p.mood==Mood.ROAM){p.windowTrip()}
        if(p.duet.saved!=null)Key("听它唱",enabled=p.mood==Mood.ROAM){p.replay()}
        else Label("养育位  1 / ${l.g.capacity}",mist,18)
    }
}
@Composable internal fun Dashboard(n:Nursery){
    val pet=n.pet
    val l=pet.life
    Box(Modifier.size(938.dp,404.dp),contentAlignment=Alignment.TopCenter){
        if(pet.catalog)Spacer(Modifier.size(1.dp))
        else if(!l.admitted)Birth(n)
        else if(pet.replaying)SongMemory(pet)
        else if(pet.farewell)Afterglow(n)
        else if(l.freeOrders)FreeOrders(pet)
        else if(!pet.guided && l.lesson!=null)Practice(pet)
        else if(pet.guided)WalkingTour(n)
        else if(l.folded)Ribbon(pet)
        else Row(Modifier.size(900.dp,380.dp).clip(shell)
            .background(Brush.linearGradient(listOf(Color(0xFA193F45),Color(0xFA0B282F))))
            .border(1.dp,Color(0x555EBECB),shell).padding(21.dp),horizontalArrangement=Arrangement.spacedBy(23.dp)){
            Column(Modifier.width(180.dp).fillMaxHeight(),verticalArrangement=Arrangement.SpaceEvenly){
                listOf("日常照料","口令训练","我的房间","成长神力","宠物图鉴").forEachIndexed{i,s->
                    val on=l.page==i
                    val color=if(on)ink else mist
                    Row(Modifier.fillMaxWidth().height(58.dp).clip(card).background(if(on)aqua else Color.Transparent)
                        .clickable{pet.confirm=false;if(i!=1)l.cancel();l.page=i;l.hint=""}.padding(horizontal=16.dp),
                        horizontalArrangement=Arrangement.spacedBy(13.dp),verticalAlignment=Alignment.CenterVertically){
                        Glyph(i,color);Label(s,color,21)
                    }
                }
            }
            Box(Modifier.width(1.dp).fillMaxHeight().background(Color(0x333BE1DA)))
            Column(Modifier.weight(1f).fillMaxHeight(),verticalArrangement=Arrangement.spacedBy(9.dp)){
                Line{
                    Crest()
                    Column{Label((if(l.fast)"演示养成    " else "小蓝鲸    ")+l.cm+" cm",Color.White,25);Label(l.stage+"   ·   "+status(pet),aqua,18)}
                    Spacer(Modifier.weight(1f))
                    Key("收起",icon=7){pet.confirm=false;l.cancel();l.folded=true}
                }
                Column(Modifier.fillMaxWidth().weight(1f),verticalArrangement=Arrangement.SpaceEvenly){
                    when(l.page){0->Care(pet);1->Teach(pet);2->Room(pet);3->Magic(l);4->Book(n)}
                }
                Label(l.unlocked?.let{"已解锁「"+it.title+"」   ·   在成长神力里施展"}?:l.hint.ifEmpty{when(l.page){
                    1->when{l.interaction<20->"互动值 20 时，召回后它会停得更近。"; l.interaction<50->"它会停得更近了。练到 50 点，回应速度最快。";else->"它会更快游到你身边，停下来等你摸摸头。"}
                    2->pet.room.status+"   ·   仅本次有效"
                    3->"当前神力  "+l.power+" / 100    ·    预览不消耗神力"
                    4->"陪伴 ${l.g.careDays} 天   ·   接它回家 ${l.g.windows} 次   ·   召回成功 ${l.g.returns} 次"
                    else->if(l.fast)"加速演示   ·   与日常养成分开保存" else "每天尝试三种不同互动，最快 14 天成年。"
                }},if(l.hint.isEmpty())mist else gold,18)
            }
        }
    }
}

@Composable internal fun TideBell(p:Pet){
    val l=p.life
    Box(Modifier.size(360.dp,150.dp),contentAlignment=Alignment.Center){
        if(l.visit==Place.WINDOW)Column(Modifier.clip(card).background(glass).border(1.dp,aqua,card).padding(15.dp),
            horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(9.dp)){
            Label(if(l.knocking)"咚、咚。它想回来了" else "窗边  ·  等它游过来",aqua,20)
            if(!p.guided)Key(if(l.signals.code(Cue.WAVE).isNotEmpty())"召回训练" else "接它回家",true,l.knocking,2){if(l.signals.code(Cue.WAVE).isNotEmpty())p.startLesson(Cue.WAVE,false) else l.greet()}
        }
    }
}


@Composable internal fun EchoWindow(p:Pet){
    val l=p.life
    Box(Modifier.size(320.dp,152.dp),contentAlignment=Alignment.Center){
        val cue=p.training
        if(cue==null && !l.freeOrders)return@Box
        Column(Modifier.clip(card).background(glass).padding(15.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
            Label(if(l.recording)"正在录制" else if(cue==null)"自由发令" else "正在辨认 · ${cue.result}",gold,20)
            Label(l.handStatus,aqua,19)
            Label(caption(l.input).ifEmpty{"单手挥动，双手拍手"},mist,18)
        }
    }
}
