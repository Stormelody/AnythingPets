package com.ikuka.tide.content

import android.graphics.BitmapFactory
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.*
import com.pico.spatial.ui.design.Text

private class Entry(val name:String,val power:String,val note:String)
private val entries=listOf(
    Entry("蓝鲸","环游深海","录一组你自己的动作，教它开饭或游到你身边。"),
    Entry("热带鱼群","珊瑚花园","鱼群经过的地方，一簇簇珊瑚向光舒展。"),
    Entry("鲨鱼","洋流隧道","它绕着你游一圈，水流就连成了一条隧道。"),
    Entry("虎鲸","极光海湾","跟着它唱一声，天花板会亮起一片极光。"),
    Entry("狐狸","秋日森林","每抖一次尾巴，地板上就多一地红叶。"),
    Entry("水豚","橘子温泉","一颗橘子浮出水面，房间慢慢升起白雾。"),
    Entry("萤火虫","漫天星辰","关上灯，跟着它找出属于你的星座。"),
    Entry("黑猫","异界裂缝","它在墙角伸个懒腰，悄悄打开另一扇门。"),
    Entry("企鹅","冰上乐园","它肚皮一滑，脚下就铺开了一条冰道。"),
    Entry("北极熊","初雪","它打了个喷嚏，整个房间落起了雪。"),
    Entry("小恐龙","史前森林","它踩过的脚印，第二天就长出巨大的蕨叶。"),
    Entry("云朵","天气魔法","摸摸它的额头，看看今天会不会下雨。"),
    Entry("中国龙","云海","它沿着横梁游过，脚边已经涌起了云海。"),
    Entry("西方龙","火山秘境","它轻轻打个嗝，石缝里便亮起了熔岩。"),
    Entry("独角兽","彩虹原野","独角碰到光的那一刻，四周开满了花。"),
    Entry("九尾狐","梦境","九条尾巴拂过，你的房间也开始做梦。")
)
private val paper=Color(0xFFFFF8EC)
private val print=Color(0xFF123F45)
private val quiet=Color(0xFF456363)
private val stamp=Color(0xFFAD4127)
private val rule=Color(0xFFD9C7AA)
@Composable private fun T(s:String,n:Int,c:Color=print){Text(s,fontSize=n.sp,color=c,maxLines=1)}
@Composable private fun Cut(art:ImageBitmap,i:Int,side:Int){
    Canvas(Modifier.size(side.dp)){
        val x=art.width*(i%4)/4
        val y=art.height*(i/4)/4
        drawImage(art,IntOffset(x,y),IntSize(art.width/4,art.height/4),
            IntOffset.Zero,IntSize(size.width.toInt(),size.height.toInt()))
    }
}
@Composable private fun Rule(){Spacer(Modifier.fillMaxWidth().height(2.dp).background(rule))}
@Composable private fun Press(label:String,action:()->Unit){
    Box(Modifier.clip(RoundedCornerShape(14.dp)).background(print).clickable(onClick=action)
        .padding(34.dp,14.dp),contentAlignment=Alignment.Center){T(label,28,paper)}
}
@Composable private fun Option(label:String,chosen:Boolean=false,action:()->Unit){
    Column(Modifier.clickable(onClick=action).padding(12.dp,9.dp),horizontalAlignment=Alignment.CenterHorizontally){
        T(label,24,if(chosen)stamp else quiet)
        Spacer(Modifier.height(7.dp))
        Spacer(Modifier.width(78.dp).height(3.dp).background(if(chosen)stamp else Color.Transparent))
    }
}
private val gilt=Color(0xFFFFDB8F)
private val frost=Color(0xFFBCD6E1)
private val midnight=Color(0xFF071E30)
private val pageShape=RoundedCornerShape(18.dp)

private data class Chapter(val title:String,val reason:String,val pets:List<Int>)
// Indexes are stable slots in the illustration sheet, not the category order.
private val chapters=listOf(
    Chapter("城市难养","身边见得到，家里难养好",listOf(4,5,6)),
    Chapter("非陆地生物","把房间当作海洋",listOf(0,1,2,3)),
    Chapter("远境生物","来自极地或史前世界",listOf(8,9,10)),
    Chapter("幻想生物","出自神话与想象",listOf(12,13,14,15,11,7))
).also { all -> check(all.flatMap{it.pets}.sorted()==entries.indices.toList()) }

private fun unlocked(id:Int)=id==0
@Composable private fun Seal(color:Color){
    Canvas(Modifier.size(17.dp,21.dp)){
        val w=size.width
        drawArc(color,180f,180f,false,Offset(.2f*w,.09f*w),Size(w*.6f,w*.84f),style=Stroke(w*.136f))
        drawRoundRect(color,Offset(0f,w*.50f),Size(w,w*.67f),CornerRadius(w*.11f))
        drawCircle(midnight,w*.103f,Offset(.5f*w,w*.8f))
    }
}

@Composable private fun ChapterTab(scene:ImageBitmap,index:Int,active:Boolean,onSelect:()->Unit){
    val chapter=chapters[index]
    val mark=if(active)gilt else Color(0xFFEBF7F8)
    val line=if(active)Modifier.border(4.dp,gilt,pageShape) else Modifier
    Box(Modifier.size(455.dp,125.dp).clip(pageShape).then(line).clickable(onClick=onSelect)){
        Canvas(Modifier.fillMaxSize()){
            val h=scene.height/4
            drawImage(scene,IntOffset(0,index*h+4),IntSize(scene.width,h-8),
                IntOffset.Zero,IntSize(size.width.toInt(),size.height.toInt()))
            drawRect(Brush.horizontalGradient(0f to Color(0xE509172B),.36f to Color(0x9A09172B),
                .72f to Color.Transparent))
            if(!active)drawRect(Color(0x27061224))
        }
        Column(Modifier.align(Alignment.CenterStart).padding(start=24.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(16.dp)){
                T(chapter.title,31,mark)
                T("${chapter.pets.count(::unlocked)} / ${chapter.pets.size}",21,mark)
            }
            T(chapter.reason,21,paper)
        }
    }
}

@Composable private fun Specimen(art:ImageBitmap,i:Int,selected:Boolean,width:Int,onPress:()->Unit){
    val open=unlocked(i)
    val shape=RoundedCornerShape(13.dp)
    val frame=when{open->gilt;selected->Color.White;else->Color(0xFF42596B)}
    Box(Modifier.size(width.dp,143.dp).clip(shape).border(if(open||selected)3.dp else 1.dp,frame,shape)
        .background(if(open)paper else Color(0xFF152F43)).clickable(onClick=onPress)){
        Canvas(Modifier.fillMaxSize()){
            val w=size.width
            val h=size.height
            val sx=art.width*(i%4)/4
            val sy=art.height*(i/4)/4
            val d=min(w,h*.83f).toInt()
            drawRect(paper)
            drawImage(art,IntOffset(sx,sy),IntSize(art.width/4,art.height/4),
                IntOffset((w.toInt()-d)/2,0),IntSize(d,d))
            if(!open)drawRect(midnight.copy(alpha=if(selected).48f else .69f))
            val shade=if(open)gilt else Color(0xFF112A3F)
            drawRect(Brush.verticalGradient(0f to Color.Transparent,.64f to Color.Transparent,.76f to shade,1f to shade))
        }
        Row(Modifier.align(Alignment.BottomCenter).height(37.dp),horizontalArrangement=Arrangement.spacedBy(5.dp),
            verticalAlignment=Alignment.CenterVertically){
            if(!open)Seal(frost)
            T(entries[i].name,22,if(open)midnight else Color.White)
        }
    }
}

@Composable private fun Panorama(art:ImageBitmap,reef:ImageBitmap,id:Int){
    val entry=entries[id]
    val open=unlocked(id)
    Box(Modifier.size(747.dp,292.dp).clip(pageShape).background(paper)){
        if(open){
            Canvas(Modifier.fillMaxSize()){
                drawImage(reef,IntOffset(0,0),IntSize(reef.width,(reef.height*.84f).toInt()),
                    IntOffset.Zero,IntSize(size.width.toInt(),size.height.toInt()))
                drawRect(Brush.horizontalGradient(0f to Color(0xEF05213C),.35f to Color(0x89032844),
                    .70f to Color(0x11073956),1f to Color(0x4C0B3853)))
            }
        }else{
            Box(Modifier.align(Alignment.CenterEnd).padding(end=55.dp)){Cut(art,id,274)}
            Spacer(Modifier.fillMaxSize().background(Brush.horizontalGradient(
                0f to paper,.54f to paper,.68f to Color.Transparent,.90f to Color.Transparent,1f to paper)))
        }
        Column(Modifier.align(Alignment.CenterStart).padding(start=31.dp),
            verticalArrangement=Arrangement.spacedBy(12.dp)){
            Row(horizontalArrangement=Arrangement.spacedBy(9.dp),verticalAlignment=Alignment.CenterVertically){
                if(!open)Seal(quiet)
                T(if(open)"已解锁" else "未解锁",23,if(open)gilt else quiet)
            }
            T(entry.name,49,if(open)paper else print)
            T("天赋  ·  "+entry.power,25,if(open)gilt else stamp)
        }
    }
}
@Composable private fun ModeSwitch(n:Nursery){
    val current=n.pet.life.fast
    Row(Modifier.clip(RoundedCornerShape(34.dp)).background(Color(0xFF12364D)).padding(5.dp)){
        for(fast in listOf(true,false)){
            val isActive=current==fast
            Box(Modifier.size(164.dp,53.dp).clip(RoundedCornerShape(30.dp))
                .background(if(isActive)paper else Color.Transparent).clickable{
                    val selection=n.pet.pageIndex
                    n.choose(fast)
                    n.pet.pageIndex=selection
                    n.pet.catalog=true
                },contentAlignment=Alignment.Center){
                T(if(fast)"初遇演示" else "日常养成",24,if(isActive)print else frost)
            }
        }
    }
}
@Composable internal fun FieldGuide(n:Nursery){
    val ctx=LocalContext.current
    val p=n.pet
    val l=p.life
    Box(Modifier.size(1260.dp,712.dp)){
        if(!p.catalog)return@Box
        fun bitmap(file:String)=ctx.assets.open(file).use{BitmapFactory.decodeStream(it).asImageBitmap()}
        val art=remember{bitmap("atlas.png")}
        val banners=remember{bitmap("chapters.png")}
        val sea=remember{bitmap("reef.png")}
        val selected=p.pageIndex
        val which=chapters.indexOfFirst{selected in it.pets}
        val chapter=chapters[which]
        val history=remember(p){chapters.map{it.pets.first()}.toMutableList()}
        val open=unlocked(selected)
        Row(Modifier.offset(12.dp,5.dp).size(1236.dp,79.dp),verticalAlignment=Alignment.CenterVertically){
            T("在房间里，什么都能养。",44,paper)
            Spacer(Modifier.weight(1f))
            ModeSwitch(n)
        }
        Column(Modifier.offset(12.dp,99.dp).width(455.dp)){
            Row(Modifier.fillMaxWidth().height(48.dp),verticalAlignment=Alignment.CenterVertically){
                T("生物图鉴",27,paper)
                Spacer(Modifier.weight(1f))
                T("已解锁   ${entries.indices.count(::unlocked)} / ${entries.size}",22,frost)
            }
            chapters.indices.forEach { k ->
                Spacer(Modifier.height(12.dp))
                ChapterTab(banners,k,k==which){
                    history[which]=selected
                    p.pageIndex=history[k]
                }
            }
        }
        Column(Modifier.offset(501.dp,108.dp).width(747.dp)){
            Panorama(art,sea,selected)
            Row(Modifier.fillMaxWidth().height(64.dp),verticalAlignment=Alignment.CenterVertically){
                T(chapter.title,27,paper)
                Spacer(Modifier.weight(1f))
                T("点选卡片查看天赋",21,frost)
            }
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(12.dp,Alignment.CenterHorizontally)){
                val width=(747+12)/chapter.pets.size-12
                for(id in chapter.pets){
                    Specimen(art,id,id==selected,width){p.pageIndex=id}
                }
            }
            Row(Modifier.fillMaxWidth().height(99.dp),verticalAlignment=Alignment.CenterVertically){
                Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(7.dp)){
                    T(entries[selected].note,22,paper)
                    T(when{
                        !open->"天赋预告   ·   本次仅开放蓝鲸"
                        l.admitted->"已领养    ${l.cm} cm     ·     养育位  1 / ${l.g.capacity}"
                        l.fast->"约两分钟   ·   坐姿点选   ·   七步初遇"
                        else->"独立存档   ·   14 至 30 个照料日成年"
                    },21,frost)
                }
                Box(Modifier.size(216.dp,70.dp).clip(RoundedCornerShape(35.dp))
                    .background(if(open)gilt else Color(0xFF23455B))
                    .clickable{if(open)p.meet() else p.pageIndex=0},contentAlignment=Alignment.Center){
                    T(if(!open)"去看蓝鲸" else if(l.admitted)"继续陪伴" else "领养蓝鲸",27,if(open)midnight else paper)
                }
            }
        }
    }
}
@Composable internal fun Birth(n:Nursery){
    val p=n.pet
    val l=p.life
    Column(Modifier.width(912.dp).padding(top=20.dp).clip(RoundedCornerShape(24.dp)).background(paper).padding(25.dp,21.dp),
        verticalArrangement=Arrangement.spacedBy(16.dp)){
        Row(verticalAlignment=Alignment.CenterVertically){
            T("初生蓝鲸    30 cm",31)
            Spacer(Modifier.weight(1f))
            T(if(l.rolled)"已重置，看看它的新状态" else "初始状态随机，可重置一次",22,quiet)
        }
        Rule()
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
            T("它在你前方睡着了",23)
            Spacer(Modifier.weight(1f))
            T(p.room.status,20,quiet)
            Option(if(l.scanning)"扫描中" else "扫描房间",true){if(l.access.isEmpty())l.access="room"}
        }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
            for((name,v) in listOf("饥饿度" to l.hunger,"心情" to l.happy,"警惕度" to l.vigilant,"健康" to l.g.hp)){
                Column(verticalArrangement=Arrangement.spacedBy(9.dp)){
                    T("$name    $v",24)
                    Box(Modifier.size(183.dp,9.dp).background(rule)){
                        Spacer(Modifier.fillMaxHeight().fillMaxWidth(v/100f).background(if(name=="健康" || name=="心情")print else stamp))
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
            Option("返回图鉴"){p.catalog=true}
            if(!l.rolled)Option("重置一次"){l.reroll()}
            Spacer(Modifier.weight(1f))
            T(if(l.fast)"初遇演示   " else "日常养成   ",21,quiet)
            Press("确认领养"){p.begin()}
        }
    }
}
