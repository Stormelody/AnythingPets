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
    private val skinning:Skin
    val vertices get()=target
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
        skinning=Skin(source,target)
        skinning.deform(0f,1f,0f,0f)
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
        skinning.deform(phase,curl,eye,stroke,bite,bank,swim,lean,ex)
        mesh.updateRawMeshVertexBuffer(0,writeVertices)
    }
}
