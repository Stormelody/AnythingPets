package androidx.compose.runtime
import kotlin.properties.Delegates
fun <T> mutableStateOf(value:T)=Delegates.observable(value){_,_,_->}
fun mutableIntStateOf(value:Int)=mutableStateOf(value)
fun <K,V> mutableStateMapOf()=mutableMapOf<K,V>()
