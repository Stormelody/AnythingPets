package com.ikuka.tide.content
import kotlin.math.*
fun main(){
    for(len in listOf(.30f,.82f,1.5f)){
        val s=distanceScale(len)
        
        var error=0f;var near=99f;var far=0f;var side=0f;var longest=0f;var omega=0f
        for(fps in listOf(30,72,90))for(i in 0..23){
            val swim=Swim(len)
            val goal=Site(.034f*s,.022f*s,-.84f*s)
            val start=fps*(3+i)/2
            var done=false
            for(frame in 0..(fps*26)){
                val x=swim.x;val z=swim.z;val h=swim.yaw
                val to=if(frame>=start&&!done)goal else null
                val t=frame.toFloat()/fps
                val hub=Site(.049f*s*sin(t*.29f),.05f*s,-s*(1.33f+.068f*sin(t*.37f)))
                val radius=(.39f+.023f*cos(t*.59f))*s
                val pace=if(to!=null).56f else .237f+.112f*(.5f+.5f*cos(t*1.65f-.7f))
                repeat(ceil(90f/fps).toInt()){swim.step(1f/fps/ceil(90f/fps),len,to,hub,radius,pace*s,t)}
                val dx=swim.x-x;val dz=swim.z-z
                val a=(swim.yaw+h)*.5f
                omega=max(omega,abs(swim.yaw-h)*fps)
                if(hypot(dx,dz)>.00001f) {
                    check(-dx*cos(a)+dz*sin(a)>0)
                    error=max(error,abs(wrap(atan2(dz,-dx)-a)))
                }
                near=min(near,-swim.z/s);far=max(far,-swim.z/s);side=max(side,abs(swim.x)/s)
                if(swim.arrived){
                    check(hypot(swim.x-goal.x,swim.z-goal.z)<.027f*s)
                    longest=max(longest,(frame-start).toFloat()/fps)
                    done=true
                }
            }
            check(done)
        }
        println("L=$len max slip deg=${error*57.296f} depth=$near..$far width=$side longest=$longest peak rad/s=$omega")
    }
}
