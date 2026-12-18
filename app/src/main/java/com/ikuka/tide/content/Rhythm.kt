package com.ikuka.tide.content

import android.content.SharedPreferences
import androidx.compose.runtime.*
import kotlin.math.roundToInt

/** Only a complete response replaces the last song. Times are scene seconds,
 * so headset pauses are excluded. Compress an unusually long missed beat. */
internal data class Rhythm(val first:Int,val second:Int){
    val duration get()=(first+second)*.001f
    fun at(i:Int)=when(i){0->0f;1->first*.001f;else->duration}
}
internal class Duet(private val db:SharedPreferences){
    private val a=db.getInt("songA",0)
    private val b=db.getInt("songB",0)
    var saved by mutableStateOf(if(a in 1250..6000 && b in 1250..6000) Rhythm(a,b) else null)
        private set
    private var last=0f
    private var gap=0
    fun answer(index:Int,now:Float){
        val ms=((now-last)*1000).roundToInt().coerceIn(1250,6000)
        when(index){
            0->gap=0
            1->gap=ms
            2->if(gap>0){
                saved=Rhythm(gap,ms)
                db.edit().putInt("songA",gap).putInt("songB",ms).apply()
                gap=0
            }
        }
        last=now
    }
}
