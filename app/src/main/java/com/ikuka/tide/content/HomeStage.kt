package com.ikuka.tide.content

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.content.SpatialView
import com.pico.spatial.core.ecs.*
import com.pico.spatial.core.ecs.event.SceneEvents
import com.pico.spatial.core.ecs.resource.*
import com.pico.spatial.core.ecs.anchor.AnchorTarget
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.core.math.EulerAngles
import android.util.Log
import kotlin.math.*
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import com.pico.spatial.ui.foundation.gesture.*
import com.pico.spatial.core.math.Color4

@Composable
fun HomeStage(){
    val ctx=LocalContext.current
    val nursery=remember { Nursery(ctx.applicationContext) }
    val pet=nursery.pet
    val inputs=nursery.tracker
    key(pet){ InputSetup(ctx,inputs) }
    DisposableEffect(nursery){onDispose {nursery.pet.release()}}
    SpatialView(Modifier.fillMaxSize().pointerInput(nursery) {
        detectSpatialTapGesture(ctx,TargetEntity.any { it.getName()=="Blue Whale" }) { nursery.pet.touch() }
    },attachments={
        AttachmentPanel("menu"){ Dashboard(nursery) }
        AttachmentPanel("title"){ FieldGuide(nursery) }
        AttachmentPanel("echo"){ EchoWindow(nursery.pet) }
        AttachmentPanel("tideBell"){ TideBell(nursery.pet) }
    }) { content, attachments ->
        val camera=AnchorEntity(AnchorTarget.createCameraTarget())
        content.addEntity(camera)
        val menu=attachments.entity("menu")
        val menuPose=TransformComponent()
        var lowered=true
        menu?.let { menu ->
            camera.addChild(menu)
            menu.components.set(menuPose.apply { position=Vector3(.03f,-.365f,-.96f) })
        }
        val launch=Entity()
        launch.components.set(AnchorComponent(AnchorTarget.createCameraTarget(),AnchorComponent.TrackingMode.ONCE))
        content.addEntity(launch)
        val home=Entity()
        val level=TransformComponent()
        home.components.set(level)
        launch.addChild(home)
        val room=RoomFrame(camera,launch,level)
        val activity=Entity()
        home.addChild(activity)
        val title=attachments.entity("title")
        title?.let{
            camera.addChild(it)
            it.components.set(TransformComponent().apply{position=Vector3(.023f,.015f,-.81f)})
        }
        val echo=attachments.entity("echo")
        echo?.let{
            camera.addChild(it)
            it.components.set(TransformComponent().apply{
                position=Vector3(.405f,.184f,-1.04f)
                eulerAngles=EulerAngles(8f,-19f,0f)
            })
            it.enabled=false
        }
        val bell=attachments.entity("tideBell")
        val bellPose=TransformComponent()
        bell?.let{ home.addChild(it);it.components.set(bellPose);it.enabled=false }
        val night=UnlitMaterial.create(BlendingMode.OPAQUE).apply{
            setCullingMode(MaterialCullingMode.NONE)
            setBaseColor(Color4(.05f,.17f,.26f,1f))
        }
        val dome=ModelEntity(MeshResource.createSphere(8f),night)
        camera.addChild(dome)
        val calf=Calf(ctx)
        val hero=Calf(ctx,"atlas-whale")
        val heroPose=TransformComponent()
        hero.entity.components.set(heroPose)
        camera.addChild(hero.entity)
        val body=calf.entity
        val tr=TransformComponent()
        body.components.set(tr)
        body.components.set(InteractableComponent())
        body.createCollisionShapes(false)
        activity.addChild(body)
        val bead=MeshResource.createSphere(1f)
        val amber=UnlitMaterial.create(BlendingMode.OPAQUE).apply{setBaseColor(Color4(1f,.58f,.23f,1f))}
        val foam=UnlitMaterial.create(BlendingMode.OPAQUE).apply{setBaseColor(Color4(.46f,.93f,1f,1f))}
        val dots=List(22){ i ->
            val e=ModelEntity(bead,if(i<3) amber else foam)
            val trans=TransformComponent()
            e.components.set(trans)
            activity.addChild(e)
            e.enabled=false
            e to trans
        }
        val ocean=lazy {Ocean(home)}
        // Thin bars expose the test plane only when explicitly requested.
        val testFence=lazy {
            val root=Entity()
            home.addChild(root)
            val edge=MeshResource.createBox(Vector3(1f,1f,1f),0f)
            fun bar(y:Float,z:Float,h:Float,w:Float){
                val rod=ModelEntity(edge,foam)
                root.addChild(rod)
                rod.components.set(TransformComponent().apply{
                    position=Vector3(0f,y,z)
                    scaleVector=Vector3(.0024f,h,w)
                })
            }
            for(i in -2..2)bar(0f,i*.29f,.94f,.003f)
            for(i in -2..2)bar(i*.235f,0f,.003f,1.16f)
            val transform=TransformComponent()
            root.components.set(transform)
            root to transform
        }
        
        var tracker=inputs
        var previous=pet
        var clock=0f
        content.subscribe(SceneEvents.Update::class.java){ e ->
            val pet=nursery.pet
            if(previous!==pet){previous=pet;tracker=nursery.tracker}
            tracker.tick(room)
            clock+=e.deltaTime.coerceIn(0f,.07f)
            val preview=pet.catalog && pet.pageIndex==0
            if(hero.entity.selfEnabled!=preview)hero.entity.enabled=preview
            if(preview){
                heroPose.position=Vector3(.261f+.009f*cos(clock*.64f),.079f+.012f*sin(clock*1.15f),-.642f+.02f*sin(clock*.64f))
                heroPose.eulerAngles=EulerAngles(0f,15f+15f*sin(clock*.56f),-3f-7f*cos(clock*1.15f))
                heroPose.scaleVector=Vector3(.29f,.29f,.29f)
                hero.move(clock*2.35f,0f,1f-exp(-((clock%5.3f-2.7f)*10f).pow(2)),.71f,bank=.17f*cos(clock*1.15f),lean=.12f*sin(clock*.76f))
            }
            if(body.selfEnabled==pet.catalog)body.enabled=!pet.catalog
            if(menu!=null && menu.selfEnabled==pet.catalog)menu.enabled=!pet.catalog
            if(title!=null && title.selfEnabled!=pet.catalog)title.enabled=pet.catalog
            if(dome.selfEnabled!=pet.catalog)dome.enabled=pet.catalog
            pet.step(e.deltaTime.coerceIn(0f,.07f))
            val l=pet.life
            val needsRoom=pet.guided || !l.admitted || l.freeOrders || l.lesson!=null
            if(needsRoom!=lowered){
                lowered=needsRoom
                menuPose.position=Vector3(.03f,if(lowered)-.365f else -.281f,-.96f)
            }
            val fence=pet.demoWall
            if(fence!=null && !pet.catalog){
                val (node,tf)=testFence.value
                if(!node.selfEnabled)node.enabled=true
                tf.position=Vector3(fence.x,fence.y,fence.z)
                tf.scaleVector=Vector3(pet.scale,pet.scale,pet.scale)
            }else if(testFence.isInitialized() && testFence.value.first.selfEnabled)testFence.value.first.enabled=false
            if(l.spell!=null || l.visit==Place.WINDOW || ocean.isInitialized()) ocean.value.step(l,pet)
            val window=l.marks[Place.WINDOW]
            val visible=!pet.catalog && window!=null && l.visit==Place.WINDOW && l.folded
            if(bell!=null && bell.selfEnabled!=visible)bell.enabled=visible
            val listening=(pet.training!=null || l.freeOrders) && l.gestureOn && !pet.catalog && pet.demoWall==null
            if(echo!=null && echo.selfEnabled!=listening)echo.enabled=listening
            if(visible){
                bellPose.position=Vector3(window.x,window.y+.54f,window.z)
                bellPose.scaleVector=Vector3(1.65f,1.65f,1.65f)
                bellPose.eulerAngles=EulerAngles(0f,57.29578f*atan2(pet.view.x-window.x,pet.view.z-window.z),0f)
            }
            if(pet.catalog){
                dots.forEachIndexed{i,(dot,tf)->
                    if(!dot.selfEnabled)dot.enabled=true
                    tf.position=Vector3(.81f*sin(35f*i)+.03f*sin(clock+i),((.137f*i+.04f*clock)%1.25f)-.47f,-1.48f)
                    val r=.002f+.002f*(i%3)
                    tf.scaleVector=Vector3(r,r,r)
                }
                return@subscribe
            }
            calf.move(pet.phase,pet.curl,pet.eye,pet.stroke,pet.bite,pet.bank,pet.swim,pet.swim.lean*.75f+.40f*pet.bank+.075f*sin(pet.phase*.58f)+.24f*pet.curl,pet.expression)
            pet.fitBody(calf.vertices)
            pet.locate()
            val p=pet.pose
            val s=pet.scale
            val len=pet.renderedSize
            tr.position=Vector3(.04f+p.x*s,p.y*s,p.z*s)
            tr.eulerAngles=EulerAngles(p.pitch,p.yaw,p.roll)
            tr.scaleVector=Vector3(len,len,len)
            dots.forEachIndexed { i,(dot,tf) ->
                val feed=i<3
                val ring=i>=10
                val q=max(pet.joy,max(pet.breath,if(l.heartTime>0f) 1f-l.heartTime/1.7f else 0f))
                val active=if(ring) pet.ring>.001f else if(feed) pet.food>.005f else q>.001f && q<1f
                if(dot.selfEnabled!=active) dot.enabled=active
                if(active){
                    val a=if(ring)(i-10)*.523599f+pet.ring else i*2.4f
                    val r=if(ring).005f+.0045f*sin(pet.ring*3.14159f) else if(feed) .006f*pet.food else .0039f*sin(q*3.14159f)
                    val h=pet.swim.yaw
                    val point=if(feed)pet.swim.lure(len) else Site(.04f+p.x*s-.46f*len*cos(h),p.y*s+.09f*len,p.z*s+.46f*len*sin(h))
                    val spread=if(ring).08f+.13f*pet.ring else if(feed).013f else .017f+q*.055f
                    val drop=if(ring)spread*sin(a) else if(feed).012f*sin(a) else .018f+q*(.13f+.034f*sin(a))
                    tf.position=Vector3(point.x+cos(a)*spread*s,point.y+drop*s,point.z+(if(ring).105f*s else sin(a)*spread*s))
                    tf.scaleVector=Vector3(r*s,r*s,r*s)
                }
            }
        }
    }
}
