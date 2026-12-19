package com.ikuka.tide.content

import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.runtime.*
import com.ikuka.tide.platform.LaunchActivity
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.core.math.Quat
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.tracking.hand.*
import com.pico.spatial.tracking.hmd.*
import com.pico.spatial.sense.plane.PlaneTrackingManager
import com.pico.spatial.sense.plane.PlaneAnchor
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.delay
import kotlin.math.*

/** Both save slots inhabit the same fixed, gravity-aligned room. The camera anchor
 * may have been acquired while looking up. Never use its pitch as room pitch. */
internal class RoomFrame(private val camera:Entity,private val launch:Entity,private val level:TransformComponent){
    private val zero=Vector3(0f,0f,0f)
    private val front=Vector3(0f,0f,-1f)
    private val identity=Quat()
    private var correction:Quat?=null
    private var trackedEye:Vector3?=null
    private var trackingToRoom=Quat()
    private var eye=zero
    fun direction(v:Vector3)=if(trackedEye==null)null else trackingToRoom.rotateVector(v)
    fun local(point:Vector3):Vector3? {
        val ref=trackedEye?:return null
        return eye+trackingToRoom.rotateVector(point-ref)
    }
    fun update(pet:Pet,pose:HMDPose?){
        val eyeToLaunch=camera.convertRotationTo(identity,launch)
        val position=camera.convertPositionTo(zero,launch)
        if(!eyeToLaunch.isFinite() || !position.length().isFinite())return
        if(correction==null && pose!=null && pose.rotation.isFinite()){
            val launchToTracking=pose.rotation*eyeToLaunch.conjugate()
            val f=launchToTracking.rotateVector(front)
            val right=launchToTracking.rotateVector(Vector3(1f,0f,0f))
            val yaw=if(hypot(f.x,f.z)>.03f)atan2(-f.x,-f.z) else atan2(-right.z,right.x)
            val horizontal=Quat(0f,sin(yaw*.5f),0f,cos(yaw*.5f))
            val q=(launchToTracking.conjugate()*horizontal).normalize()
            level.quaternion=q
            correction=q
            android.util.Log.i("Whale","Horizontal room reference established")
        }
        val inverse=correction?.conjugate()?:identity
        val rotation=inverse*eyeToLaunch
        eye=inverse.rotateVector(position)
        val forward=rotation.rotateVector(front)
        pet.view=Site(eye.x,eye.y,eye.z)
        if(hypot(forward.x,forward.z)>.15f)pet.faceYaw=atan2(forward.x,-forward.z)
        trackedEye=pose?.position
        if(pose!=null)trackingToRoom=rotation*pose.rotation.conjugate()
    }
}

internal class Inputs(val pet:Pet){
    val l=pet.life
    private val hmd=HMDTrackingProvider()
    private val provider=HandTrackingProvider()
    private var frame:RoomFrame?=null
    private val reader=PalmReader()
    private var touching=false
    private var previousMode=""
    fun start(){runCatching{hmd.start()}}
    fun stop(){reader.clear();if(l.handDeadline>=0)l.clearInput();runCatching{hmd.stop()};if(l.gestureOn)runCatching{provider.stop()}}
    fun toggle(){
        reader.clear();l.handDeadline=-1f
        if(l.gestureOn){
            runCatching { provider.stop() }
            l.handStatus="可用面板练习";l.gestureOn=false
        }else{
            runCatching {provider.start()}.onSuccess{
                l.gestureOn=true;l.handStatus="等待双手入镜"
            }.onFailure{l.note("手势不可用，可以点示范")}
        }
    }
    private fun local(p:Vector3)=frame?.local(p)
    fun tick(room:RoomFrame){
        frame=room
        val pose=runCatching{hmd.latestData?.hmdPose}.getOrNull()
        room.update(pet,pose)
        if(l.aim){
            l.aim=false
            val which=l.select
            val d=if(which==Place.WINDOW) 2f else 1.45f
            val point=pose?.let { local(it.position+it.rotation.rotateVector(Vector3(0f,0f,-d))) }
            val y=when(which){Place.BED->-.46f;Place.WINDOW->.22f;Place.WATER->-.17f}
            val sight=pet.ahead(d,0f)
            val contact=point?.takeIf{hypot(it.x-pet.view.x,it.z-pet.view.z)>.65f}?.let{Site(it.x,it.y,it.z)}?:sight
            val dy=contact.y-pet.view.y
            val height=if(abs(dy)<.08f)y else dy.coerceIn(-1.4f,.19f)
            l.marks[which]=Point(contact.x,pet.view.y+height,contact.z)
            l.note("已标记"+which.title+"，可调距离")
            if(pet.mood==Mood.ROAM) l.go(which)
        }
        if(!l.gestureOn || pet.catalog || !l.admitted)return
        val data=runCatching{provider.latestData}.getOrNull()
        val a=data?.left?.joint(HandJoint.Index.PALM)?.position?.takeIf{it.length()>.01f}
        val b=data?.right?.joint(HandJoint.Index.PALM)?.position?.takeIf{it.length()>.01f}
        val p=b?:a
        val mode="${l.freeOrders} ${l.recording} ${pet.training} ${pet.canInput} ${l.singing}"
        if(mode!=previousMode){previousMode=mode;reader.clear();touching=false}
        if(p==null){reader.clear();l.handStatus="等待手掌入镜";touching=false;return}
        l.handStatus=if(a!=null && b!=null)"双手 · 拍手" else "单手 · 上抬或左右挥"
        if(!pet.canTouch){reader.clear();touching=false;return}
        if(pet.canInput || l.singing && l.waiting){
            val palm=local(p)?:p
            val lateral=palm.x*cos(pet.faceYaw)+palm.z*sin(pet.faceYaw)
            val key=reader.sample(l.current,if(b==null)-1 else 1,lateral,palm.y,
                if(a!=null && b!=null)(a-b).length() else null)
            if(key!=null){
                if(l.singing){if(key==StrokeKey.CLAP)pet.touch()}
                else {
                    val delta=palm-(local(pose?.position?:p)?:p)
                    val hand=if(delta.length() in .32f..1.25f && (a==null || b==null) && pose!=null && local(p)!=null){
                        val q=palm+delta*(pet.length*.21f/delta.length())
                        Site(q.x,q.y,q.z)
                    }else null
                    pet.stroke(key,hand,true)
                }
                return
            }
        }else reader.clear()
        if(pet.canPat && pet.training==null && !l.freeOrders){
            val head=pet.pose
            val base=Vector3(.04f+head.x*pet.scale,head.y*pet.scale,head.z*pet.scale)
            val tip=base+com.pico.spatial.core.math.EulerAngles(head.pitch,head.yaw,head.roll).toQuat()
                .rotateVector(Vector3(-.31f,.065f,0f)*pet.renderedSize)
            val near=listOfNotNull(a,b).any{ hand->local(hand)?.let{(it-tip).length()<.072f+pet.renderedSize*.075f}==true }
            if(near&&!touching)pet.touch()
            touching=near
        }else touching=false
    }
    private fun boundary(anchor:PlaneAnchor):Barrier?{
        val kind=anchor.semantics.name
        if(kind !in listOf("WALL","VIRTUAL_WALL","CEILING","FLOOR","DOOR","WINDOW"))return null
        val tr=anchor.transform
        val pt=local(tr.position)?:return null
        val center=Site(pt.x,pt.y,pt.z)
        // Use the largest non-degenerate triangle in anchor coordinates. Winding
        // is not significant: the observer defines the inward-facing side.
        val vertices=anchor.vertices
        val indices=anchor.indices
        var best=.000001f
        var v=Vector3(0f,0f,1f)
        for(j in 0 until indices.size-2 step 3){
            val a=vertices.getOrNull(indices[j])?:continue
            val b=vertices.getOrNull(indices[j+1])?:continue
            val c=vertices.getOrNull(indices[j+2])?:continue
            val cross=Vector3.cross(b-a,c-a)
            val area=cross.length()
            if(area>best){best=area;v=cross.normalize()}
        }
        val world=tr.quaternion.rotateVector(v)
        val n=frame?.direction(world)?:return null
        val flat=kind=="CEILING" || kind=="FLOOR"
        if(kind=="CEILING" && pt.y<=pet.view.y || kind=="FLOOR" && pt.y>=pet.view.y)return null
        val normal=when{
            flat && abs(n.y)<.5f -> Site(0f,1f,0f)
            flat -> Site(n.x,n.y,n.z)
            hypot(n.x,n.z)<.5f -> return null
            else -> Site(n.x,0f,n.z)
        }
        if(flat)return Barrier.from(kind,center,normal,pet.view)
        val size=anchor.boundingBoxSize
        val radius=max(size.x,size.y)*.5f
        // Anchor origins can be offset from the middle. Include the entire
        // projected polygon, even when the box is rounded to smaller values.
        val span=hypot(normal.x,normal.z)
        var reach=0f
        for(vertex in vertices){
            val offset=frame?.direction(tr.quaternion.rotateVector(vertex))?:continue
            reach=max(reach,abs(offset.z*normal.x-offset.x*normal.z)/span)
        }
        return Barrier.segment(kind,center,normal,pet.view,(if(reach>.025f)reach else radius)+.015f)
    }
    suspend fun scan(){
        if(l.scanning)return
        val room=pet.room
        room.attempted=true
        l.scanning=true
        room.status="扫描中，请环顾房间"
        try{
            PlaneTrackingManager.start()
            val planes=linkedMapOf<java.util.UUID,PlaneAnchor>()
            withTimeoutOrNull(6500){
                repeat(5){
                    delay(720)
                    for(a in PlaneTrackingManager.loadAllAnchors().orEmpty())planes[a.anchorUUID]=a
                }
            }
            val surfaces=mutableListOf<Barrier>()
            for(anchor in planes.values){
                runCatching{boundary(anchor)}.getOrNull()?.let{surfaces.add(it)}
                val key=when(anchor.semantics.name){
                    "BED"->Place.BED
                    "WINDOW"->Place.WINDOW
                    else->continue
                }
                val pt=local(anchor.transform.position)?:continue
                if(pt.length() !in .2f..8f || l.marks[key]?.auto==false)continue
                val size=anchor.boundingBoxSize
                l.marks[key]=Point(pt.x,pt.y,pt.z,max(size.x,size.y).coerceIn(.65f,3.2f),true)
            }
            if(surfaces.isNotEmpty()){
                if(pet.demoWall!=null)pet.toggleWall()
                room.scanned=Boundaries(surfaces,pet.view)
                val walls=surfaces.count{it.kind=="WALL"||it.kind=="VIRTUAL_WALL"}
                val top=if(surfaces.any{it.kind=="CEILING"})"顶已识别" else "未识别顶"
                val floor=if(surfaces.any{it.kind=="FLOOR"})"地已识别" else "未识别地"
                room.status="墙 $walls 面 · $top · $floor"
            }else room.status=if(room.scanned.active)"未更新，保留上次边界" else "未找到边界，可继续体验"
            android.util.Log.i("Whale","Room scan: ${room.status}, anchors=${planes.size}")
            l.note(room.status,4f)
        }catch(e:kotlinx.coroutines.CancellationException){
            room.attempted=false
            throw e
        }catch(e:Exception){
            room.status=if(room.scanned.active)"扫描失败，保留上次边界" else "未获取边界，可重试"
            l.note(room.status)
        }finally{runCatching{PlaneTrackingManager.stop()};l.scanning=false}
    }
}
@Composable internal fun InputSetup(ctx:Context,inputs:Inputs){
    val l=inputs.l
    DisposableEffect(inputs){inputs.start();onDispose{inputs.stop()}}
    LaunchedEffect(inputs){
        if(!inputs.pet.room.attempted && l.access.isEmpty() &&
            ctx.checkSelfPermission("com.picovr.permission.SPATIAL_DATA")==PackageManager.PERMISSION_GRANTED)
            l.access="room"
    }
    LaunchedEffect(l.access){
        val req=l.access
        if(req.isEmpty())return@LaunchedEffect
        val hand=req=="hand"
        val permission="com.picovr.permission."+if(hand)"HAND_TRACKING" else "SPATIAL_DATA"
        fun granted()=ctx.checkSelfPermission(permission)==PackageManager.PERMISSION_GRANTED
        if(!(hand&&l.gestureOn)&&!granted()){
            if(!hand)inputs.pet.room.status="等待空间权限"
            val code=if(hand)105 else 106
            val host=LaunchActivity.active
            if(host!=null && runCatching{host.requestInput(permission,code)}.isSuccess){
                // Wait for the OS result, including time spent reading the prompt.
                while(!granted() && host.awaiting(code) && !host.isDestroyed)delay(200)
            }
        }
        if(hand&&l.gestureOn || granted()){
            if(hand)inputs.toggle() else inputs.scan()
        }else {
            if(!hand)inputs.pet.room.status="未授权，无法识别墙面"
            l.note("未开启权限，可继续使用面板")
        }
        l.access=""
    }
}
