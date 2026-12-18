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
    Entry("蓝鲸","环游深海","教它听懂你的招手。长大后，它会把海带回家。"),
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
private val groups=listOf("水中生物","城市奇遇","远方来客","神话生物")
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
private val gilt=Color(0xFFFFD48A)
private val frost=Color(0xFFBBD3E5)
private val midnight=Color(0xFF05162C)
@Composable private fun Seal(color:Color){
    Canvas(Modifier.size(18.dp,21.dp)){
        val w=size.width
        drawArc(color,180f,180f,false,Offset(.2f*w,.09f*w),Size(w*.6f,w*.84f),style=Stroke(w*.136f))
        drawRoundRect(color,Offset(0f,w*.50f),Size(w,w*.67f),CornerRadius(w*.11f))
        drawCircle(midnight,w*.103f,Offset(.5f*w,w*.8f))
    }
}
@Composable private fun Portrait(art:ImageBitmap,i:Int,selected:Boolean,onPress:()->Unit){
    val open=i==0
    val frame=when{open->gilt;selected->frost;else->Color(0xFF395573)}
    Box(Modifier.size(133.dp,129.dp).clickable(onClick=onPress)){
        Canvas(Modifier.fillMaxSize()){
            val w=size.width;val h=size.height
            val sx=art.width*(i%4)/4;val sy=art.height*(i/4)/4
            drawRect(midnight)
            drawImage(art,IntOffset(sx,sy),IntSize(art.width/4,art.height/4),IntOffset(0,0),IntSize(w.toInt(),(h*.86f).toInt()))
            if(!open)drawRect(Color(0xFF061932).copy(alpha=if(selected).60f else .78f))
            drawRect(Brush.verticalGradient(0f to Color.Transparent,.59f to Color.Transparent,.83f to (if(open)Color(0xFF12466B) else midnight),1f to midnight))
            drawRect(frame,style=Stroke(if(open)6.dp.toPx() else 3.dp.toPx()))
            if(open){
                for(x in 0..1)for(y in 0..1){
                    val pt=Offset(w*x,h*y)
                    val dx=Offset(w*.15f*(1-2*x),0f)
                    val dy=Offset(0f,w*.15f*(1-2*y))
                    drawLine(gilt,pt+dx,pt+dy,3.dp.toPx())
                    drawLine(gilt,pt+dx*.50f,pt+dy*.50f,9.dp.toPx())
                }
            }
        }
        Row(Modifier.fillMaxWidth().align(Alignment.BottomCenter).padding(bottom=6.dp),
            horizontalArrangement=Arrangement.spacedBy(7.dp,Alignment.CenterHorizontally),verticalAlignment=Alignment.CenterVertically){
            if(!open)Seal(Color(0xFF93ACC2))
            T(entries[i].name,21,if(open)gilt else frost)
        }
    }
}
@Composable private fun Sky(open:Boolean){
    Canvas(Modifier.fillMaxSize()){
        val u=size.width/1260f
        val c=Offset(933*u,254*u)
        val blue=if(open)Color(0xFF157CA3) else Color(0xFF28445E)
        drawRect(Brush.radialGradient(listOf(blue,Color(0xFF0C3857),Color.Transparent),c,254*u))
        for(i in 0..86){
            val a=i*2.40f;val r=(48f+i*3.3f)*u
            val p=c+Offset(cos(a),sin(a)*.64f)*r
            drawCircle(if(i%4==0)gilt else frost,u*(i%3+1)*.62f,p)
        }
        for(r in listOf(163f,171f,201f)){
            drawCircle(gilt.copy(alpha=if(r==171f).58f else .24f),r*u,c,style=Stroke(1.6f*u))
        }
        for(i in 0..59){
            val a=i*.10471975f
            val dir=Offset(cos(a),sin(a))
            drawLine(gilt.copy(alpha=.67f),c+dir*(170*u),c+dir*((if(i%5==0)187 else 176)*u),1.5f*u)
            if(i%15==0){
                val p=c+dir*(201*u)
                val z=Path()
                for(j in 0..7){
                    val v=p+Offset(cos(j*.7854f),sin(j*.7854f))*((if(j%2==0)13 else 4)*u)
                    if(j==0)z.moveTo(v.x,v.y)else z.lineTo(v.x,v.y)
                }
                z.close();drawPath(z,gilt)
            }
        }
        for(i in 0..2){
            val r=(227+16*i)*u
            drawOval(gilt.copy(alpha=.56f-i*.13f),c+Offset(-r,121*u),Size(2*r,68*u),style=Stroke(2f*u))
        }
    }
}
@Composable private fun Call(label:String,onPress:()->Unit){
    Box(Modifier.size(308.dp,70.dp).clickable(onClick=onPress),contentAlignment=Alignment.Center){
        Canvas(Modifier.fillMaxSize()){
            val w=size.width;val h=size.height
            val path=Path().apply{
                moveTo(0f,h/2);lineTo(h*.45f,0f);lineTo(w-h*.45f,0f);lineTo(w,h/2)
                lineTo(w-h*.45f,h);lineTo(h*.45f,h);close()
            }
            drawPath(path,Brush.verticalGradient(listOf(Color(0xFFFFF6DC),gilt,Color(0xFFE6A75F))))
            drawPath(path,Color(0xFFFFF5CF),style=Stroke(3.dp.toPx()))
            for(x in listOf(.105f,.895f))drawCircle(Color(0xFF926434),4.dp.toPx(),Offset(x*w,h*.5f))
        }
        T(label,28,midnight)
    }
}
@Composable internal fun FieldGuide(n:Nursery){
    val ctx=LocalContext.current
    val p=n.pet
    val l=p.life
    Box(Modifier.size(1260.dp,712.dp)){
        if(!p.catalog)return@Box
        val art=remember{ctx.assets.open("atlas.png").use{BitmapFactory.decodeStream(it).asImageBitmap()}}
        val selected=p.pageIndex
        val entry=entries[selected]
        val open=selected==0
        Sky(open)
        Column(Modifier.width(615.dp).padding(start=18.dp)){
            T("在房间里，什么都能养。",45,paper)
            Row(Modifier.height(52.dp).width(561.dp),verticalAlignment=Alignment.CenterVertically){
                T("生物图鉴",24,gilt)
                Spacer(Modifier.weight(1f))
                T("已解锁   01 / 16",21,frost)
            }
            for(row in 0..3){
                Row(horizontalArrangement=Arrangement.spacedBy(10.dp)){
                    for(col in 0..3){
                        val i=row*4+col
                        Portrait(art,i,i==selected){p.pageIndex=i}
                    }
                }
                Spacer(Modifier.height(11.dp))
            }
            Row(Modifier.width(561.dp),horizontalArrangement=Arrangement.SpaceBetween){
                for((i,name) in groups.withIndex()){
                    Box(Modifier.width(133.dp).height(43.dp).clickable{p.pageIndex=i*4},contentAlignment=Alignment.Center){
                        T(name,21,if(i==selected/4)gilt else frost)
                    }
                }
            }
        }
        Box(Modifier.offset(625.dp).width(616.dp).fillMaxHeight()){
            Row(Modifier.align(Alignment.TopCenter).height(55.dp).fillMaxWidth(),horizontalArrangement=Arrangement.Center,
                verticalAlignment=Alignment.CenterVertically){
                for(fast in listOf(true,false)){
                    Box(Modifier.width(167.dp).height(51.dp).clickable{n.choose(fast)},contentAlignment=Alignment.Center){
                        if(l.fast==fast)Spacer(Modifier.align(Alignment.BottomCenter).size(109.dp,3.dp).background(gilt))
                        T(if(fast)"初遇演示" else "日常养成",24,if(l.fast==fast)gilt else frost)
                    }
                }
            }
            if(!open)Box(Modifier.offset(0.dp,140.dp).align(Alignment.TopCenter).size(222.dp).clip(RoundedCornerShape(110.dp))){
                Cut(art,selected,222)
                Spacer(Modifier.fillMaxSize().background(midnight.copy(alpha=.64f)))
            }
            Column(Modifier.align(Alignment.BottomCenter).height(262.dp).padding(bottom=9.dp),
                horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.SpaceBetween){
                Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(19.dp)){
                    if(!open)Seal(frost)
                    T(entry.name,42,paper)
                    T("◇   "+entry.power,26,gilt)
                }
                T(entry.note,23,paper)
                T(when{
                    !open->"尚未解锁   ·   本次开放蓝鲸"
                    l.admitted->"已领养    ${l.cm} cm     ·     养育位  1 / ${l.g.capacity}"
                    l.fast->"已解锁    ·    约两分钟    ·    坐姿点选"
                    else->"日常独立存档    ·    14 至 30 个照料日成年"
                },22,frost)
                if(open)Call(if(l.admitted)"继续陪伴" else "领养蓝鲸"){p.meet()}
                else Box(Modifier.size(300.dp,70.dp).clickable{p.pageIndex=0},contentAlignment=Alignment.Center){T("返回已解锁生物",25,gilt)}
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
