package android.content

// In-memory stand-in for JVM logic tests only. Never packaged with the app.
class SharedPreferences {
    inner class Editor {
        fun clear()=apply{values.clear()}
        fun putBoolean(k:String,v:Boolean)=apply { values[k]=v }
        fun putInt(k:String,v:Int)=apply { values[k]=v }
        fun putLong(k:String,v:Long)=apply { values[k]=v }
        fun apply()=Unit
    }
    private val values=mutableMapOf<String, Any>()
    fun edit()=Editor()
    fun getBoolean(k:String, v:Boolean)=values[k] as? Boolean ?: v
    fun getInt(k:String, v:Int)=values[k] as? Int ?: v
    fun getLong(k:String, v:Long)=values[k] as? Long ?: v
    fun putBoolean(k:String,v:Boolean)=apply { values[k]=v }
    fun putInt(k:String,v:Int)=apply { values[k]=v }
    fun putLong(k:String,v:Long)=apply { values[k]=v }
    fun apply()=Unit
}

class Context {
    private val slots=mutableMapOf<String,SharedPreferences>()
    fun getSharedPreferences(name:String,mode:Int)=slots.getOrPut(name){ SharedPreferences() }
}
