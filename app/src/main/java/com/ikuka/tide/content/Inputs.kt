package com.ikuka.tide.content

import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.runtime.*
import com.ikuka.tide.platform.LaunchActivity
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.tracking.hand.*
import com.pico.spatial.tracking.hmd.*
import com.pico.spatial.sense.plane.PlaneTrackingManager
import kotlinx.coroutines.delay
import kotlin.math.*

/** Coordinates relative to the room origin established on launch. No camera frames are stored. */
internal class Inputs(val pet:Pet){
    val l=pet.life
    private val hmd=HMDTrackingProvider()
    private val provider=HandTrackingProvider()
    private var origin:HMDPose?=null
    private var leftOpen=false
    private var lifting=false
    private var low=0f
    private var waveAt=-10f
    private var last=-10f
    private var high=0f
    private var touching=false
    private var armed=false
    fun start(){runCatching{hmd.start()}}
    fun stop(){runCatching{hmd.stop()};if(l.gestureOn)runCatching{provider.stop()}}
    fun toggle(){
        if(l.gestureOn){
            runCatching { provider.stop() }
            l.handStatus="可用面板练习";l.gestureOn=false
        }else{
            runCatching {provider.start()}.onSuccess{
                l.gestureOn=true;l.handStatus="等待双手入镜"
            }.onFailure{l.note("手势不可用，可以点示范")}
        }
    }
    private fun local(p:Vector3):Vector3? {
        val ref=origin?:return null
        return ref.rotation.conjugate().rotateVector(p-ref.position)
    }
    fun tick(){
        val pose=runCatching{hmd.latestData?.hmdPose}.getOrNull()
        if(origin==null && pose!=null)origin=pose
        if(pose!=null){
            val here=local(pose.position)
            val v=origin?.rotation?.conjugate()?.rotateVector(pose.rotation.rotateVector(Vector3(0f,0f,-1f)))
            if(here!=null)pet.view=Site(here.x,here.y,here.z)
            if(v!=null && hypot(v.x,v.z)>.2f)pet.faceYaw=atan2(v.x,-v.z)
        }
        if(l.aim){
            l.aim=false
            val which=l.select
            val d=if(which==Place.WINDOW) 2f else 1.45f
            val point=pose?.let { local(it.position+it.rotation.rotateVector(Vector3(0f,0f,-d))) }
            val y=when(which){Place.BED->-.46f;Place.WINDOW->.22f;Place.WATER->-.17f}
            l.marks[which]=Point(point?.x?:0f,if(point==null||abs(point.y)<.08f)y else point.y,point?.z?:-d)
            l.note("已标记"+which.title+"，可调距离")
            if(pet.mood==Mood.ROAM) l.go(which)
        }
        if(!l.gestureOn || pet.catalog || !l.admitted)return
        val data=runCatching{provider.latestData}.getOrNull()
        val a=data?.left?.joint(HandJoint.Index.PALM)?.position
        val b=data?.right?.joint(HandJoint.Index.PALM)?.position
        val p=b?:a
        if(p==null || p.length()<.01f){
            l.handStatus="等待双手入镜";armed=false;leftOpen=false;touching=false;return
        }
        l.handStatus="手势已开启"
        if(!pet.canTouch){touching=false;armed=false;leftOpen=false;return}
        val now=l.current
        if(pet.canGesture(Cue.CLAP) && a!=null && b!=null){
            val gap=(a-b).length()
            if(gap>.22f)leftOpen=true
            if(leftOpen && gap<.105f && now-last>.75f){
                leftOpen=false;armed=false;last=now;l.signal(Cue.CLAP);return
            }
        }
        else leftOpen=false
        if(pet.canGesture(Cue.RUB)){
            val head=pet.pose
            val base=Vector3(.04f+head.x*pet.scale,head.y*pet.scale,head.z*pet.scale)
            val tip=base+com.pico.spatial.core.math.EulerAngles(head.pitch,head.yaw,head.roll).toQuat()
                .rotateVector(Vector3(-.31f,.065f,0f)*pet.length)
            val near=listOfNotNull(a,b).any{ hand->local(hand)?.let{(it-tip).length()<.072f+pet.length*.075f}==true }
            if(near&&!touching)pet.touch()
            touching=near
        }else touching=false
        if(!pet.canGesture(Cue.WAVE)){armed=false;return}
        if(!armed){armed=true;low=p.y;high=p.y;lifting=false;waveAt=-5f}
        if(!lifting){
            low=min(low,p.y)
            if(p.y-low>.12f){
                lifting=true;high=p.y
                if(now-waveAt in .22f..1.7f && now-last>.85f){
                    last=now;waveAt=-5f
                    if(pet.mood==Mood.ROAM){
                        if(l.learn[Cue.WAVE]==3) local(p)?.let { hand ->
                            val delta=hand-(local(pose?.position?:return)?:return)
                            if(delta.length() in .32f..1.25f){
                                val q=hand+delta*(pet.length*.21f/delta.length())
                                pet.handSite=Site(q.x,q.y,q.z)
                            }
                        }
                        pet.wave()
                    }
                }else waveAt=now
            }
        }else{
            high=max(high,p.y)
            if(high-p.y>.085f){lifting=false;low=p.y}
        }
    }
    suspend fun scan(){
        if(l.scanning)return
        l.scanning=true
        l.scanStatus="正在扫描"
        try{
            PlaneTrackingManager.start()
            delay(1100)
            var n=0
            for(anchor in PlaneTrackingManager.loadAllAnchors().orEmpty()){
                val key=when(anchor.semantics.toString()){
                    "BED"->Place.BED
                    "WINDOW"->Place.WINDOW
                    else->continue
                }
                val pt=local(anchor.transform.position)?:continue
                if(pt.length() !in .5f..6f)continue
                val size=anchor.boundingBoxSize
                l.marks[key]=Point(pt.x,pt.y,pt.z,max(size.x,size.y).coerceIn(.65f,3.2f),true)
                n++
            }
            l.scanStatus=if(n>0)"已识别 $n 个位置" else "未发现床窗"
            l.note(l.scanStatus)
        }catch(e:Exception){l.scanStatus="可手动标记";l.note("未获取房间数据，请手动标记")}
        finally{runCatching{PlaneTrackingManager.stop()};l.scanning=false}
    }
}
@Composable internal fun InputSetup(ctx:Context,inputs:Inputs){
    val l=inputs.l
    DisposableEffect(inputs){inputs.start();onDispose{inputs.stop()}}
    LaunchedEffect(l.access){
        val req=l.access
        if(req.isEmpty())return@LaunchedEffect
        val hand=req=="hand"
        val permission="com.picovr.permission."+if(hand)"HAND_TRACKING" else "SPATIAL_DATA"
        fun granted()=ctx.checkSelfPermission(permission)==PackageManager.PERMISSION_GRANTED
        if(!(hand&&l.gestureOn)&&!granted()){
            LaunchActivity.active?.requestPermissions(arrayOf(permission),if(hand) 105 else 106)
            var count=0
            while(!granted()&&count++<32)delay(300)
        }
        if(hand&&l.gestureOn || granted()){
            if(hand)inputs.toggle() else inputs.scan()
        }else l.note("未开启权限，可继续使用面板")
        l.access=""
    }
}
