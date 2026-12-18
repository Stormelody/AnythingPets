@file:Suppress("UNUSED_PARAMETER")
package android.media
class AudioAttributes {
    companion object { const val USAGE_GAME=1 }
    class Builder{
        fun setUsage(usage:Int)=this
        fun build()=AudioAttributes()
    }
}
class SoundPool {
    class Builder {
        fun setMaxStreams(n:Int)=this
        fun setAudioAttributes(a:AudioAttributes)=this
        fun build()=SoundPool()
    }
    fun load(ctx:android.content.Context,id:Int,priority:Int)=id
    fun play(id:Int,left:Float,right:Float,priority:Int,loop:Int,rate:Float){
        check(left in 0f..1f && right in 0f..1f)
    }
    fun release()=Unit
}
