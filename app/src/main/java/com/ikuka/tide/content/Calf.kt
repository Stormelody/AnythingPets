package com.ikuka.tide.content

import android.content.Context
import com.pico.spatial.core.ecs.*
import com.pico.spatial.core.ecs.resource.*
import com.pico.spatial.core.math.Vector3
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.*

/** Arc-length spine skinning. Reuse the same index and UV layout through growth. */
internal class Calf(context: Context, meshName:String="juvenile") {
    private val source: FloatArray
    private val target: FloatArray
    private val spine = FloatArray(257 * 12)
    private val mesh: MeshResource
    val entity: ModelEntity
    private val writeVertices = object : RawMeshBufferWriter {
        override fun write(buffer: ByteBuffer): Boolean {
            buffer.order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer().put(target)
            return true
        }
    }
    init {
        val data = ByteBuffer.wrap(context.assets.open("calf.bin").use { it.readBytes() })
            .order(ByteOrder.LITTLE_ENDIAN)
        val count=data.int
        val n=data.int
        source=FloatArray(count*9)
        data.asFloatBuffer().get(source)
        data.position(8+count*36)
        val indices=ByteArray(n*2)
        data.get(indices)
        target=FloatArray(count*9)
        deform(0f,1f,0f,0f)
        val desc=RawMeshDescriptorBuilder().use { builder ->
            builder.streamLayout(RawMeshStreamLayout(0,0,36))
                .streamAttribute(RawMeshStreamAttribute(MeshVertexAttribute.POSITION,MeshVertexAttributeType.FLOAT3,false,0,0))
                .streamAttribute(RawMeshStreamAttribute(MeshVertexAttribute.NORMAL,MeshVertexAttributeType.FLOAT3,false,12,0))
                .streamAttribute(RawMeshStreamAttribute(MeshVertexAttribute.UV0,MeshVertexAttributeType.FLOAT2,false,24,0))
                .streamAttribute(RawMeshStreamAttribute(MeshVertexAttribute.COLOR,MeshVertexAttributeType.UBYTE4,true,32,0))
                .vertexCount(count).indexCount(n).indexType(MeshIndexSizeType.UNSIGNED_SHORT)
                .isDynamic(true).boundingBox(BoundingBox(Vector3(0f,0f,0f),Vector3(.75f,.8f,.76f)))
                .addSubMesh(0,n,0,"calf",PrimitiveType.TRIANGLES).build()
        }
        val raw=RawMesh.create(desc)
        check(raw.populateVertexBuffer(0,writeVertices))
        check(raw.populateIndicesBuffer(object : RawMeshBufferWriter {
            override fun write(buffer:ByteBuffer):Boolean {buffer.put(indices);return true}
        }))
        mesh=MeshResource.createWithRawMesh(raw,meshName)
        val skin=PhysicallyBasedMaterial.create(BlendingMode.OPAQUE)
        skin.setBaseColorTexture(TextureResource.load("calf.png",LoadType.FROM_ASSETS))
        skin.setRoughness(.55f)
        skin.setMetallic(0f)
        skin.setCullingMode(MaterialCullingMode.NONE)
        entity=ModelEntity(mesh,skin)
        entity.setName("Blue Whale")
    }
    fun move(phase:Float, curl:Float, eye:Float, stroke:Float, bite:Float=0f, bank:Float=0f,swim:Swim?=null,lean:Float=0f,ex:Expression?=null) {
        deform(phase,curl,eye,stroke,bite,bank,swim,lean,ex)
        mesh.updateRawMeshVertexBuffer(0,writeVertices)
    }
    private fun deform(phase:Float,curl:Float,eye:Float,stroke:Float,bite:Float=0f,bank:Float=0f,swim:Swim?=null,lean:Float=0f,ex:Expression?=null){
        var z=0f
        var x=-.5f
        var y=.11f*curl
        for(i in 0..256){
            val u=i/256f
            // A stiff rostrum, flexible peduncle and delayed fluke pitch.
            val beat=phase-4.85f*u
            val fluke=((u-.84f)*7.2f).coerceIn(0f,1f)
            val wave=(.065f+.90f*u*u)*sin(beat)+.085f*u*sin(2f*beat+.5f)-
                fluke*.67f*sin(beat+.92f)
            val a=(swim?.spineTilt?.get(i)?:0f)+stroke*wave +
                curl*(.42f-3.42f*((u-.33f)/.67f).coerceAtLeast(0f).pow(1.28f))
            val c=cos(a)
            val s=sin(a)
            val h=(swim?.spineYaw?.get(i)?:0f)+.078f*u*u*sin(phase*.48f-3.2f*u)
            val ch=cos(h)
            val sh=sin(h)
            val roll=lean*(1f-.48f*u)+.079f*sin(phase*.54f-2.9f*u)+
                (ex?.bank?:0f)*(1f-.66f*u*u)+(ex?.spiral?:0f)+(ex?.lag?:0f)*u
            val cr=cos(roll)
            val sr=sin(roll)
            val k=i*12
            spine[k]=x+.107f*curl
            spine[k+1]=y-.31f*curl
            spine[k+2]=z
            // Tangent, dorsal and lateral basis, shared by positions and normals.
            spine[k+3]=ch*c
            spine[k+4]=s
            spine[k+5]=-sh*c
            spine[k+6]=-ch*s*cr+sh*sr
            spine[k+7]=c*cr
            spine[k+8]=sh*s*cr+ch*sr
            spine[k+9]=sh*cr+ch*s*sr
            spine[k+10]=-c*sr
            spine[k+11]=ch*cr-sh*s*sr
            x+=ch*c/256f
            y+=s/256f
            z-=sh*c/256f
        }
        // Keep the shoulder at the path anchor. Nodding and looking now move
        // the snout in space instead of leaving it fixed and swinging the tail.
        val weight=if(swim==null)0f else 1f-curl
        val px=weight*(-.23046875f-spine[69*12])
        val py=-weight*spine[69*12+1]
        val pz=-weight*spine[69*12+2]
        val flap=.41f*sin(phase+.6f)*stroke+.62f*curl+.165f*cos(phase*.43f)-.29f+(ex?.fan?:0f)
        val lx=cos(flap+bank)
        val ly=sin(flap+bank)
        val rx=cos(flap-bank)
        val ry=sin(flap-bank)
        var j=0
        for(i in source.indices step 9){
            val u=((source[i]+.5f)*256f).coerceIn(0f,255.9999f)
            val b=u.toInt()
            val f=u-b
            val k=b*12
            var vy=source[i+1]
            var vz=source[i+2]
            val nx=source[i+3]
            var ny=source[i+4]
            var nz=source[i+5]
            val part=source[i+8]
            if(part==2f){
                vy=-.008f+(vy+.008f)*(.07f+.93f*eye)
                vz*=.979f+.021f*eye
            }
            else if(part!=0f){
                val fc=if(part>0) lx else rx
                val fs=if(part>0) ly else ry
                val dy=vy+.037f
                val dz=(vz*part-.060f)*1.22f
                vy=-.037f+dy*fc+dz*fs+.016f*(dz/.10f).pow(2)*sin(phase-1.7f*dz/.10f+part*.46f)
                vz=part*(.060f+dz*fc-dy*fs)
                val original=ny
                ny=ny*fc+nz*part*fs
                nz=nz*fc-original*part*fs
            }
            if(part==0f && u>218f) {
                val tip=(abs(vz)*6.6f).coerceIn(0f,1f)
                vy+=tip*tip*.032f*stroke*sin(phase-5.85f)
            }
            if (bite>0f && u<56f && part==0f) {
                val lower=((.021f-vy)*37f).coerceIn(0f,1f)
                vy-=bite*lower*.036f*(1f-u/56f)
            }
            val delta=f/256f
            target[j++]=px+spine[k]+spine[k+3]*delta+spine[k+6]*vy+spine[k+9]*vz
            target[j++]=py+spine[k+1]+spine[k+4]*delta+spine[k+7]*vy+spine[k+10]*vz
            target[j++]=pz+spine[k+2]+spine[k+5]*delta+spine[k+8]*vy+spine[k+11]*vz
            for(axis in k..k+2)
                target[j++]=spine[axis+3]*nx+spine[axis+6]*ny+spine[axis+9]*nz
            target[j++]=source[i+6]
            target[j++]=1f-source[i+7]
            target[j++]=Float.fromBits(-1)
        }
    }
}

