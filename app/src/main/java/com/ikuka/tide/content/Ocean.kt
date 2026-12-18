package com.ikuka.tide.content

import com.pico.spatial.core.ecs.*
import com.pico.spatial.core.ecs.resource.*
import com.pico.spatial.core.math.*
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.*

/** Local portal in the passthrough scene. The bed uses a rolling surface, the deep sea a curved backdrop. */
internal class Ocean(private val world:Entity) {
    private val root=Entity()
    private val pose=TransformComponent()
    private val cols=84
    private val rows=54
    private val points=FloatArray((cols+1)*(rows+1)*9)
    private val writer=object: RawMeshBufferWriter {
        override fun write(buffer:ByteBuffer):Boolean{
            buffer.order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer().put(points)
            return true
        }
    }
    private val mesh:MeshResource
    private val sphere=MeshResource.createSphere(1f)
    private val fish=mutableListOf<TransformComponent>()
    private val motes=mutableListOf<TransformComponent>()
    private val frames=mutableListOf<ModelEntity>()
    private val rims=mutableListOf<ModelEntity>()
    private var facing=0f
    private var center=Site(0f,0f,0f)
    private var gate:Point?=null
    private var mode:Spell?=null
    private var last=-1f
    private var opened=0f
    private val tails=mutableListOf<TransformComponent>()
    private val silver=UnlitMaterial.create(BlendingMode.OPAQUE).apply{setBaseColor(Color4(.57f,.9f,1f,1f))}
    private val blue=PhysicallyBasedMaterial.create(BlendingMode.OPAQUE).apply{setBaseColor(Color4(.055f,.23f,.33f,1f))}
    private val brass=PhysicallyBasedMaterial.create(BlendingMode.OPAQUE).apply{setBaseColor(Color4(.72f,.45f,.17f,1f))}
    private fun node(parent:Entity,model:MeshResource,material:Material,transform:TransformComponent=TransformComponent()):ModelEntity{
        val e=ModelEntity(model,material)
        e.components.set(transform)
        parent.addChild(e)
        return e
    }
    init{
        world.addChild(root)
        root.components.set(pose)
        root.enabled=false
        val count=cols*rows*6
        val builder=RawMeshDescriptorBuilder()
        val desc=builder.use{
            it.streamLayout(RawMeshStreamLayout(0,0,36))
                .streamAttribute(RawMeshStreamAttribute(MeshVertexAttribute.POSITION,MeshVertexAttributeType.FLOAT3,false,0,0))
                .streamAttribute(RawMeshStreamAttribute(MeshVertexAttribute.NORMAL,MeshVertexAttributeType.FLOAT3,false,12,0))
                .streamAttribute(RawMeshStreamAttribute(MeshVertexAttribute.UV0,MeshVertexAttributeType.FLOAT2,false,24,0))
                .streamAttribute(RawMeshStreamAttribute(MeshVertexAttribute.COLOR,MeshVertexAttributeType.UBYTE4,true,32,0))
                .vertexCount(points.size/9).indexCount(count).indexType(MeshIndexSizeType.UNSIGNED_SHORT)
                .isDynamic(true).boundingBox(BoundingBox(Vector3(0f,0f,0f),Vector3(2f,2f,2f)))
                .addSubMesh(0,count,0,"sea",PrimitiveType.TRIANGLES).build()
        }
        surface(0f,Spell.SEA)
        val raw=RawMesh.create(desc)
        check(raw.populateVertexBuffer(0,writer))
        check(raw.populateIndicesBuffer(object:RawMeshBufferWriter{
            override fun write(buffer:ByteBuffer):Boolean{
                val idx=buffer.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                for(y in 0 until rows) for(x in 0 until cols){
                    val i=y*(cols+1)+x
                    val j=i+cols+1
                    for(k in intArrayOf(i,i+1,j,j,i+1,j+1)) idx.put(k.toShort())
                }
                return true
            }
        }))
        mesh=MeshResource.createWithRawMesh(raw,"Reef")
        val reef=UnlitMaterial.create(BlendingMode.OPAQUE)
        reef.setCullingMode(MaterialCullingMode.NONE)
        reef.setBaseColorTexture(TextureResource.load("reef.png",LoadType.FROM_ASSETS))
        node(root,mesh,reef)
        // Solid lips hide the mesh seam and give the portals physical depth.
        for(pool in listOf(false,true)){
            val rx=.50f
            val ry=if(pool).496f else .334f
            val layers=if(pool)1 else 3
            for(j in 0 until layers){
                val width=if(pool).009f else if(j==0).031f else .005f
                val offset=when(j){0->0f;1->-.024f;else->.026f}
                val lip=if(pool).01f else if(j==0).006f else .037f
                val v=FloatArray(97*9*9)
                val idx=ShortArray(96*8*6)
                var pos=0
                var q=0
                for(i in 0..96){
                    val a=6.2831853f*i/96
                    for(k in 0..8){
                        val b=6.2831853f*k/8
                        val r=offset+width*cos(b)
                        val x=(rx+r)*cos(a)
                        val y=(ry+r)*sin(a)
                        val z=lip+width*sin(b)
                        val nx=cos(a)*cos(b)
                        val ny=sin(a)*cos(b)
                        val nz=sin(b)
                        v[pos++]=x;v[pos++]=if(pool)z else y;v[pos++]=if(pool)-y else z
                        v[pos++]=nx;v[pos++]=if(pool)nz else ny;v[pos++]=if(pool)-ny else nz
                        v[pos++]=i/96f;v[pos++]=k/8f;v[pos++]=Float.fromBits(-1)
                        if(i<96 && k<8){
                            val u=i*9+k
                            for(m in intArrayOf(u,u+9,u+1,u+1,u+9,u+10))idx[q++]=m.toShort()
                        }
                    }
                }
                val lipDesc=RawMeshDescriptorBuilder().use{ b->
                    b.streamLayout(RawMeshStreamLayout(0,0,36))
                        .streamAttribute(RawMeshStreamAttribute(MeshVertexAttribute.POSITION,MeshVertexAttributeType.FLOAT3,false,0,0))
                        .streamAttribute(RawMeshStreamAttribute(MeshVertexAttribute.NORMAL,MeshVertexAttributeType.FLOAT3,false,12,0))
                        .streamAttribute(RawMeshStreamAttribute(MeshVertexAttribute.UV0,MeshVertexAttributeType.FLOAT2,false,24,0))
                        .streamAttribute(RawMeshStreamAttribute(MeshVertexAttribute.COLOR,MeshVertexAttributeType.UBYTE4,true,32,0))
                        .vertexCount(v.size/9).indexCount(idx.size).indexType(MeshIndexSizeType.UNSIGNED_SHORT)
                        .boundingBox(BoundingBox(Vector3(0f,0f,0f),Vector3(1f,1f,1f)))
                        .addSubMesh(0,idx.size,0,"rim",PrimitiveType.TRIANGLES).build()
                }
                val rawLip=RawMesh.create(lipDesc)
                check(rawLip.populateVertexBuffer(0,object:RawMeshBufferWriter{
                    override fun write(buffer:ByteBuffer):Boolean{buffer.order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer().put(v);return true}
                }))
                check(rawLip.populateIndicesBuffer(object:RawMeshBufferWriter{
                    override fun write(buffer:ByteBuffer):Boolean{buffer.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().put(idx);return true}
                }))
                val e=node(root,MeshResource.createWithRawMesh(rawLip,"lip$pool$j"),if(pool)silver else if(j==0)blue else brass)
                if(pool)rims+=e else frames+=e
            }
        }
        repeat(16){i->
            val a=i*6.2831853f/16
            frames+=node(root,sphere,brass,TransformComponent().apply{
                position=Vector3(.5f*cos(a),.334f*sin(a),.035f)
                scaleVector=Vector3(.009f,.009f,.006f)
            })
        }
        for(i in 0..7){
            val tr=TransformComponent()
            val e=node(root,sphere,if(i%3==0)brass else blue,tr)
            fish.add(tr)
            val stem=Entity()
            val joint=TransformComponent().apply{position=Vector3(-.87f,0f,0f)}
            stem.components.set(joint)
            tails.add(joint)
            e.addChild(stem)
            node(e,sphere,blue,TransformComponent().apply{
                position=Vector3(-.29f,.8f,0f);scaleVector=Vector3(.33f,.62f,.12f)
                eulerAngles=EulerAngles(0f,0f,24f)
            })
            for(sign in listOf(-1f,1f)){
                node(e,sphere,silver,TransformComponent().apply{
                    position=Vector3(.61f,.22f,sign*.8f)
                    scaleVector=Vector3(.058f,.13f,.15f)
                })
                node(stem,sphere,if(i%3==0)brass else blue,TransformComponent().apply{
                    position=Vector3(-.38f,sign*.52f,0f)
                    scaleVector=Vector3(.49f,.23f,.22f)
                    eulerAngles=EulerAngles(0f,0f,-sign*43f)
                })
            }
        }
        repeat(24){
            val tr=TransformComponent()
            node(root,sphere,silver,tr)
            motes.add(tr)
        }
    }
    private fun surface(t:Float,s:Spell){
        var j=0
        for(y in 0..rows)for(x in 0..cols){
            val u=x.toFloat()/cols
            val v=y.toFloat()/rows
            val a=u-.5f
            val b=v-.5f
            val pool=s==Spell.POOL
            val deep=s==Spell.DEEP
            val ex=a*sqrt(1-2*b*b)
            val ey=b*sqrt(1-2*a*a)
            val w=if(pool)sin(23f*a+cos(14f*b+t)+1.9f*t)+cos(19f*b-1.5f*t+sin(11f*a)) else 0f
            points[j++]=if(deep) .5f*cos(b*3.14f)*sin(6.284f*a) else ex
            points[j++]=if(pool)w*.007f*(1f-4f*(ex*ex+ey*ey))+.01f else if(deep) .5f*sin(b*3.14f) else ey*.667f
            points[j++]=if(pool)-ey*.992f else if(deep) -.5f*cos(b*3.14f)*cos(6.284f*a) else 0f
            points[j++]=0f;points[j++]=if(pool)1f else 0f;points[j++]=if(pool)0f else 1f
            points[j++]=.5f+.96f*(if(deep) .5f-abs(((a+.5f)*3f)%2f-1f) else ex)+.004f*w
            points[j++]=.5f+.96f*(if(deep)atan(4.35f*b)*.435f else ey)+.006f*w
            val g=if(pool) (195+60*(.5f+.5f*cos(w*4f)).pow(4)).toInt() else 255
            points[j++]=Float.fromBits((255 shl 24) or (255 shl 16) or (g shl 8) or g)
        }
    }
    fun step(l:Life,pet:Pet){
        val journey=l.visit==Place.WINDOW && l.spell==null
        val s=if(journey)Spell.SEA else l.spell
        if(s==null){ if(mode!=null){root.enabled=false;mode=null};return }
        val t=if(journey)l.current else l.waterTime
        val pool=s==Spell.POOL
        val deep=s==Spell.DEEP
        val m=if(l.preview || deep)null else l.marks[s.target]
        if(mode!=s || t<last || (journey && gate!=m)){
            opened=t
            gate=m
            facing=if(m==null)pet.faceYaw else atan2(m.x-pet.view.x,pet.view.z-m.z)
            center=if(deep)pet.view else if(m==null)pet.ahead(if(pool)1.85f else if(deep)2.55f else 2.15f,if(pool)-.48f else .04f)
                else if(journey)Site(m.x+.52f*sin(facing),m.y+.05f,m.z-.52f*cos(facing))
                else Site(m.x,m.y,m.z)
            pose.eulerAngles=EulerAngles(0f,-57.29578f*facing,0f)
            rims.forEach{it.enabled=pool}
            frames.forEach{it.enabled=s==Spell.SEA}
            surface(t,s);mesh.updateRawMeshVertexBuffer(0,writer)
            root.enabled=true
            mode=s;last=t
        }
        if(pool && t-last>.04f){
            surface(t,s);mesh.updateRawMeshVertexBuffer(0,writer);last=t
        }
        val width=when(s){Spell.POOL->m?.width?:1.29f; Spell.SEA->m?.width?:1.92f; Spell.DEEP->9.4f}
        val fade=min(1f,min(.02f+1.3f*(t-opened),if(l.preview)max(.02f,(12f-t)*1.6f) else 1f))
        val scale=if(deep)width else width*fade*fade*(3f-2f*fade)
        pose.scaleVector=Vector3(scale,scale,scale)
        pose.position=Vector3(center.x,center.y,center.z)
        for((i,tr) in fish.withIndex()){
            val a=t*.36f+i*.28f
            val x=.338f*sin(a)
            val y=.115f*sin(2.2f*a+i*1.5f)+.016f*sin(i+t*3f)
            val z=.06f+.026f*cos(a)+(if(deep) .19f else 0f)
            val size=(.013f+.003f*cos(i*1.4f))*(if(deep)fade else 1f)
            tails[i].eulerAngles=EulerAngles(0f,28f*sin(t*8f+i),0f)
            tr.position=if(deep)Vector3(x*.78f,y*.8f,-.30f+.036f*cos(a)) else if(pool)Vector3(x,.035f,y*2.3f) else Vector3(x,y,z)
            tr.scaleVector=Vector3(size,size*.35f,size*.22f)
            val heading=atan2(.28f*sin(a),cos(a))*57.29578f
            tr.eulerAngles=EulerAngles(0f,heading+8f*sin(t*8+i),8f*sin(t+i))
        }
        motes.forEachIndexed{i,tr->
            val f=(t*(.09f+.009f*(i%6))+.418f*i)%1f
            val r=.0026f*sin(3.14159f*f)
            tr.scaleVector=Vector3(r,r,r)
            tr.position=Vector3(.32f*sin(7.5f*i)+.013f*cos(2*t+i),if(pool)f*.2f else (f-.5f)*.56f,
                if(pool) .29f*sin(i*1.1f) else if(deep)-.25f else .05f)
        }
    }
}

