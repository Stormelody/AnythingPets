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
    // The upper and lower rims converge over a stationary eye.
    // A blink should not flatten the eyeball or separate the lids.
    skin.deform(.35f,0f,1f,.15f)
    val opened=skin.target.copyOf()
    val upper=original.indices.step(9).filter{abs(original[it+8])==3f}
    val lower=original.indices.step(9).filter{abs(original[it+8])==5f}
    check(upper.size==lower.size && upper.isNotEmpty())
    var previous=Float.MAX_VALUE
    for(frame in 0..12){
        skin.deform(.35f,0f,1-frame/12f,.15f)
        val v=skin.target
        var gap=0f
        for(k in upper.indices){
            val a=upper[k];val b=lower[k]
            gap=max(gap,sqrt((v[a]-v[b]).pow(2)+(v[a+1]-v[b+1]).pow(2)+(v[a+2]-v[b+2]).pow(2)))
        }
        check(gap<=previous+.00001f)
        if(frame==0)check(gap>.015f)
        previous=gap
        for(i in original.indices step 9){
            for(j in 0..5)check(v[i+j].isFinite())
            if(original[i+8]==2f)for(j in 0..2)check(opened[i+j]==v[i+j])
        }
    }
    check(previous<.00001f)
    println("Blink: both lid pairs meet, corneas stay round, all positions and normals finite")
    val eye=Site(0f,0f,0f)
    fun wall(x:Float,y:Float,z:Float)=Barrier.from("TEST",Site(x,y,z),Site(-x,-y,-z),eye)!!
    check(Barrier.from("WALL",eye,eye,eye)==null)
    // Two short walls off to either side of the player used to create
    // a phantom front wall only ten centimetres from the viewer.
    for(side in listOf(-1f,1f)){
        val remote=Barrier.segment("WALL",Site(2f*side,0f,-.1f),Site(0f,0f,1f),eye,.8f)!!
        check(remote.gap(0f,0f,-2f)>.8f)
        for(i in 0..80)check(remote.gap(side*(1.2f+i*.02f),0f,-.1f)<.0001f)
        val near=Barrier.segment("WALL",Site(.1f,0f,-.4f),Site(0f,0f,side),eye,.8f)!!
        check(near.gap(0f,0f,-.42f)<0f)
    }
    val obstacles=listOf(wall(.59f,0f,0f),wall(-.67f,0f,0f),wall(0f,.24f,0f),wall(0f,-.72f,0f),
        wall(0f,0f,-1.42f),wall(0f,0f,.55f),wall(.39f,0f,-1.15f))
    val env=Boundaries(obstacles,eye)
    var turns=0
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
        for(i in 0..2010){
            if(i==1351){
                p.startLesson(Cue.ROLL,true)
                p.stroke(if(cm==82)StrokeKey.RIGHT else StrokeKey.LEFT)
                p.bind()
                p.roll={0}
                p.stroke(if(cm==82)StrokeKey.RIGHT else StrokeKey.LEFT)
            }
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
            if(p.turning)turns++ else if(i%5!=0)continue
            skin.deform(p.phase,p.curl,p.eye,p.stroke,p.bite,p.bank,p.swim,p.swim.lean*.75f+.4f*p.bank+.075f*sin(p.phase*.58f)+.24f*p.curl,p.expression)
            p.fitBody(skin.target)
            p.locate()
            if(p.renderedSize<p.length)squeezed++
            verify(Site(.04f+p.pose.x*p.scale,p.pose.y*p.scale,p.pose.z*p.scale),p.renderedSize,p.pose.yaw*PI.toFloat()/180f)
        }
        check(p.life.rolls==1){"Roll failed for $cm"}
        check(reached){"No arrival for $cm"}
    }
    check(turns>=300)
    println("Collision OK: $turns frames while rolling, $frames deformed frames, $count vertices per frame, ${obstacles.size} planes, minimum gap $lowest m, fit needed on $squeezed frames")
}
