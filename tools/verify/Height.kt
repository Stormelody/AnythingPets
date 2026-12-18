package com.ikuka.tide.content

fun main(){
    for(cm in listOf(30,82,150)){
        val ctx=android.content.Context()
        val slot=ctx.getSharedPreferences("trial",0)
        slot.edit().putBoolean("admitted",true).putBoolean("met",true).putInt("mm",cm*10).apply()
        val p=Pet(ctx,slot,false)
        check(p.life.cm==cm)
        var high=-10f
        fun sample(frames:Int){
            repeat(frames){
                p.step(.016f)
                val h=p.pose.y*p.scale-p.view.y
                check(h.isFinite())
                high=maxOf(h,high)
                check(h<.241f){"$cm cm, $h"}
            }
        }
        sample(800)
        p.handSite=Site(0f,1.2f,-.86f)
        p.action(Mood.COME)
        sample(1100)
        check(p.mood==Mood.ROAM)
        p.life.marks[Place.WINDOW]=Point(.25f,1.9f,-1.7f)
        p.life.go(Place.WINDOW)
        repeat(950){if(!p.life.knocking)sample(1)}
        check(p.life.knocking)
        p.life.greet()
        sample(1200)
        p.view=Site(0f,-.55f,.0f)
        repeat(250){p.step(.016f)}
        sample(450)
        check(roomHeight(1.6f,-.55f,1f,0f)<-.30f)
        check(roomHeight(-.7f,0f,.7f,0f)>-.11f)
        check(roomHeight(-.7f,0f,.7f,1.65f)==-.7f)
        println("Height: $cm cm, peak center above eye $high m, raised hand, high window, seated recovery OK")
    }
}
