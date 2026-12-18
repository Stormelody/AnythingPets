package com.ikuka.tide.content
import java.io.File
import java.nio.*
import kotlin.math.*

fun main(){
    val bytes=ByteBuffer.wrap(File("app/src/main/assets/calf.bin").readBytes()).order(ByteOrder.LITTLE_ENDIAN)
    val count=bytes.int
    bytes.int
    val original=FloatArray(count*9)
    bytes.asFloatBuffer().get(original)
    val skin=Skin(original)
    val eye=Site(0f,0f,0f)
    fun wall(x:Float,y:Float,z:Float)=Barrier.from("TEST",Site(x,y,z),Site(-x,-y,-z),eye)!!
    check(Barrier.from("WALL",eye,eye,eye)==null)
    val obstacles=listOf(wall(.59f,0f,0f),wall(-.67f,0f,0f),wall(0f,.24f,0f),wall(0f,-.72f,0f),
        wall(0f,0f,-1.42f),wall(0f,0f,.55f),wall(.39f,0f,-1.15f))
    val env=Boundaries(obstacles,eye)
    var frames=0
    var lowest=Float.MAX_VALUE
    var squeezed=0
    fun verify(center:Site,size:Float,yaw:Float){
        check(size>0 && size.isFinite())
        val c=cos(yaw);val s=sin(yaw)
        val v=skin.target
        for(i in v.indices step 9){
            val x=center.x+size*(v[i]*c+v[i+2]*s)
            val z=center.z+size*(v[i+2]*c-v[i]*s)
            val y=center.y+size*v[i+1]
            for(b in obstacles){
                val distance=b.gap(x,y,z)
                check(distance>.044f){"$distance m at frame $frames point ${i/9}"}
                lowest=min(lowest,distance)
            }
        }
        frames++
    }
    for(cm in listOf(30,82,150)){
        val ctx=android.content.Context()
        val slot=ctx.getSharedPreferences("test",0)
        slot.edit().putBoolean("admitted",true).putBoolean("met",true).putInt("mm",cm*10).apply()
        val p=Pet(ctx,slot,false)
        p.room.scanned=env
        var reached=false
        for(i in 0..1350){
            if(i==330){
                p.handSite=Site(1.7f,1.6f,-2.8f)
                p.action(Mood.COME)
            }
            if(i==1000){
                p.life.marks[Place.WINDOW]=Point(-1.7f,.92f,-2.3f)
                p.life.go(Place.WINDOW)
            }
            p.step(.025f)
            if(p.settled)reached=true
            if(i%5!=0)continue
            skin.deform(p.phase,p.curl,p.eye,p.stroke,p.bite,p.bank,p.swim,p.swim.lean*.75f+.4f*p.bank+.075f*sin(p.phase*.58f)+.24f*p.curl,p.expression)
            p.fitBody(skin.target)
            p.locate()
            if(p.renderedSize<p.length)squeezed++
            verify(Site(.04f+p.pose.x*p.scale,p.pose.y*p.scale,p.pose.z*p.scale),p.renderedSize,p.pose.yaw*PI.toFloat()/180f)
        }
        check(reached){"No arrival for $cm"}
    }
    println("Collision OK: $frames deformed frames, $count vertices per frame, ${obstacles.size} planes, minimum gap $lowest m, fit needed on $squeezed frames")
}
