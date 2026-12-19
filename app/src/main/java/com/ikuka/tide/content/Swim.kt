package com.ikuka.tide.content

import kotlin.math.*

internal data class Site(val x:Float,val y:Float,val z:Float)
internal fun wrap(a:Float)=atan2(sin(a),cos(a))
internal fun distanceScale(size:Float)=1f+1.5f*(size-.3f)
// Ease into a vertical limit without flattening the natural upstroke.
internal fun roomHeight(y:Float,eye:Float,depth:Float,dive:Float):Float {
    val start=eye+.10f
    val lower=eye-.075f*depth-dive
    return when{
        y>start->start+.14f*tanh((y-start)/.14f)
        y<lower->lower+.055f*tanh((y-lower)/.055f)
        else->y
    }
}

/** Track the forehead in metres. The local nose faces -X. All normal movement
 * integrates speed along heading, including the exit from a visit. */
internal class Swim(size:Float){
    private val initial=distanceScale(size)
    var x=-.08f*initial
    var y=.05f*initial
    var z=-.89f*initial
    var yaw=-.19f
    var tilt=0f
    var lean=0f
    var speed=0f
    var arrived=false
    var travel=0f
    var bounds=Boundaries.empty
    private var sense=-1f
    private var target:Site?=null
    private var turn=0f
    // Find a reachable three-quarter view for singing, without rotating in place.
    fun stage(len:Float,here:Site,view:Float):Site{
        var best=Float.MAX_VALUE
        var result=here
        for(j in -5..5){
            val offset=distanceScale(len)*.044f*j
            val end=Site(here.x+offset*cos(view),here.y,here.z+offset*sin(view))
            plan(end,len)
            val h=endYaw+view
            val center=offset+.27f*len*cos(h)
            val cost=abs(sin(h)-.47f)*1.26f+abs(center)/distanceScale(len)*1.35f+total/distanceScale(len)*.33f
            if(cost<best){best=cost;result=end}
        }
        return result
    }
    private var curvature=0f
    private var straight=0f
    private var rate=0f
    private var total=0f
    private var startY=0f
    private var endYaw=yaw
    // Sample heading every 6 mm travelled, independent of frame rate and speed.
    private val history=FloatArray(320){yaw}
    private val slopes=FloatArray(320)
    private var cursor=0
    private var partial=0f
    val spineYaw=FloatArray(257)
    val spineTilt=FloatArray(257)
    private fun remember(ds:Float,old:Float,prev:Float){
        partial+=ds
        while(partial>=.006f){
            partial-=.006f
            cursor=(cursor+1)%history.size
            val f=1f-partial/ds
            history[cursor]=old+f*(yaw-old)
            slopes[cursor]=prev+f*(tilt-prev)
        }
    }
    var tailRelax=0f
        private set
    fun spine(len:Float,curl:Float,dy:Float,look:Float=0f){
        // While gliding to a halt let the wake drain down the spine, tail last.
        val relax=tailRelax
        for(i in 0..256){
            // Keep the skull rigid. Progressively soften the turn down the peduncle.
            val lag=max(0f,i/256f-.23f)*len*.94f
            val d=(lag-partial)/.006f
            val a=if(d<0)cursor else (cursor-d.toInt()+320)%320
            val b=(a+319)%320
            val f=d-d.toInt()
            val h=if(d<0)yaw+(history[a]-yaw)*lag/max(.00001f,partial) else history[a]+f*(history[b]-history[a])
            val t=if(d<0)tilt+(slopes[a]-tilt)*lag/max(.00001f,partial) else slopes[a]+f*(slopes[b]-slopes[a])
            val u=i/256f
            val follow=1f-(relax*(1.7f-.7f*u)).coerceIn(0f,.93f)
            spineYaw[i]=(h-yaw).coerceIn(-1.34f,1.34f)*(1-curl)*follow+look*(1f-u)*(1f-1.5f*u)
            spineTilt[i]=-(t*follow+dy*(1f-u*.87f))*(1-curl)
        }
    }
    // An arc followed by its tangent reaches a stationary destination even when
    // it starts directly behind the calf. Never interpolate separate endpoint poses.
    private fun plan(goal:Site,len:Float){
        startY=y
        val scale=distanceScale(len)
        var best=Float.MAX_VALUE
        for(sign in listOf(-1f,1f)){
            val r=max(.19f,len*.58f)
            val cx=x+sign*r*sin(yaw)
            val cz=z+sign*r*cos(yaw)
            val dx=goal.x-cx
            val dz=goal.z-cz
            val d=hypot(dx,dz)
            if(d<r-.00001f)continue
            val h=atan2(dz,-dx)+sign*asin(min(1f,r/d))
            val a=(sign*wrap(h-yaw)+6.2831855f)%6.2831855f
            val line=sqrt(max(0f,d*d-r*r))
            var cost=r*a+line
            for(k in 1..8){
                val q=yaw+sign*a*k/8
                val px=cx-sign*r*sin(q)
                val pz=cz-sign*r*cos(q)
                cost+=max(0f,.59f*scale-hypot(px,pz))*2
            }
            if(cost<best){
                best=cost
                turn=r*a;curvature=sign/r;straight=line
                endYaw=yaw+sign*a
                total=turn+line
            }
        }
        if(hypot(goal.x-x,goal.z-z)<.026f*scale){
            turn=0f;straight=0f;total=0f;endYaw=yaw
        }
    }
    fun lure(len:Float):Site {
        val g=target?:Site(x,y,z)
        return Site(g.x-.225f*len*cos(endYaw),g.y-.018f*len,g.z+.225f*len*sin(endYaw))
    }
    fun step(dt:Float,len:Float,goal:Site?,hub:Site,radius:Float,pace:Float,clock:Float){
        if(goal!=target){
            target=goal
            arrived=false
            if(goal!=null)plan(goal,len)
            else {
                val radial=atan2(x-hub.x,z-hub.z)
                sense=if(cos(yaw-radial)>=0f)-1f else 1f
            }
        }
        val s=distanceScale(len)
        val prev=yaw
        val old=tilt
        val remaining=turn+straight
        val cruising=goal==null
        val desired=if(cruising)pace else min(if(turn>0f) min(pace,1.32f/abs(curvature)) else pace,
            min(sqrt(.85f*s*remaining), .009f*s+remaining*2.95f))
        val relaxing=if(!cruising && remaining<.075f*s)1f else 0f
        tailRelax+=(relaxing-tailRelax)*(1f-exp(-dt*(if(relaxing>0)1.28f else 1.8f)))
        speed+=(desired-speed).coerceIn(-.92f*s*dt,.64f*s*dt)
        var ds=speed*dt
        if(goal==null){
            val dx=x-hub.x
            val dz=z-hub.z
            val radial=atan2(dx,dz)
            val d=hypot(dx,dz)
            if(d>radius*1.3f && abs(wrap(yaw-radial)) in 1.36f..1.78f && abs(rate)<.01f)
                sense=if(cos(yaw)>=0f)-1f else 1f
            val desiredAngle=radial+(if(sense<0)0f else PI.toFloat())+sense*atan2((d-radius)*2.1f,radius)
            val angle=bounds.steer(x,z,yaw,len,desiredAngle)
            val maxRate=1f/max(.18f,len*.55f)
            val want=(sense/radius*cos(wrap(angle-yaw))+wrap(angle-yaw)*5/radius).coerceIn(-maxRate,maxRate)
            rate+=(want-rate)*(1f-exp(-dt*6f))
            yaw+=ds*rate
            val a=prev+.5f*ds*rate
            x-=ds*cos(a);z+=ds*sin(a)
            val aim=hub.y+s*(.109f*sin(travel*2.3f+.2f)+.043f*sin(clock*.77f))
            tilt+=((atan2(aim-y,.19f*s)).coerceIn(-.39f,.39f)-tilt)*(1f-exp(-dt*3.6f))
            y+=ds*tan(tilt)
        }else{
            ds=min(ds,remaining)
            val arc=min(turn,ds)
            yaw+=arc*curvature
            turn-=arc
            val a=(prev+yaw)*.5f
            x-=arc*cos(a)+(ds-arc)*cos(yaw)
            z+=arc*sin(a)+(ds-arc)*sin(yaw)
            straight=max(0f,straight-(ds-arc))
            val f=1f-(turn+straight)/max(.001f,total)
            val yy=startY+(goal.y-startY)*f*f*(3-2*f)
            y+=(yy-y).coerceIn(-dt*.41f*s,dt*.41f*s)
            val t=atan2((goal.y-startY)*6*f*(1-f),max(.01f,total)).coerceIn(-.52f,.52f)
            tilt+=(t-tilt)*(1f-exp(-dt*6f))
            if(turn+straight<.0001f){
                speed=0f;rate=0f
                arrived=abs(goal.y-y)<.006f
            }
        }
        val omega=(yaw-prev)/max(.0001f,dt)
        lean+=((omega*.31f).coerceIn(-.39f,.39f)-lean)*(1f-exp(-dt*4.2f))
        travel+=ds/s
        remember(ds,prev,old)
    }
}
