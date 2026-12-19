package com.ikuka.tide.content

import kotlin.math.*

/** Inward unit normal, in the same gravity-aligned metres as Swim. A plane
 * bounds the swim area, including doors and windows. */
internal class Barrier private constructor(val kind:String,val nx:Float,val ny:Float,val nz:Float,val plane:Float){
    fun gap(x:Float,y:Float,z:Float)=nx*x+ny*y+nz*z-plane
    companion object{
        // A short wall in an alcove should not slice the entire room in two.
        // At a remote end of a wall, separate the viewer from the complete
        // horizontal segment using its closest point. Retain an infinite
        // half-space for the solver, including the ends and all openings.
        fun segment(kind:String,at:Site,normal:Site,inside:Site,halfWidth:Float):Barrier?{
            val length=hypot(normal.x,normal.z)
            if(!halfWidth.isFinite() || halfWidth<.025f || length<.001f)
                return from(kind,at,normal,inside)
            val tx=-normal.z/length
            val tz=normal.x/length
            val along=(inside.x-at.x)*tx+(inside.z-at.z)*tz
            if(abs(along)<=halfWidth)return from(kind,at,normal,inside)
            val end=halfWidth*sign(along)
            val edge=Site(at.x+end*tx,at.y,at.z+end*tz)
            return from(kind,edge,Site(inside.x-edge.x,0f,inside.z-edge.z),inside)
        }
        fun from(kind:String,at:Site,normal:Site,inside:Site):Barrier?{
            val len=sqrt(normal.x*normal.x+normal.y*normal.y+normal.z*normal.z)
            if(!len.isFinite()||len<1e-5f)return null
            val d=((inside.x-at.x)*normal.x+(inside.y-at.y)*normal.y+(inside.z-at.z)*normal.z)/len
            if(!d.isFinite() || abs(d)<.035f)return null
            val k=sign(d)/len
            val x=normal.x*k;val y=normal.y*k;val z=normal.z*k
            return Barrier(kind,x,y,z,x*at.x+y*at.y+z*at.z)
        }
    }
}
internal data class Placement(val center:Site,val size:Float)

/** One scan is an immutable set of constraints. The working support buffer
 * is only used by the scene update. */
internal class Boundaries(val surfaces:List<Barrier>,private val inside:Site){
    private val extent=FloatArray(surfaces.size)
    val active get()=surfaces.isNotEmpty()
    // Use a consistent display scale for a cramped room, instead of breathing
    // in and out with every tail stroke. Growth in the save stays untouched.
    private val comfortableSize by lazy {
        var lo=0f
        var hi=1.51f
        repeat(12){
            val len=(lo+hi)*.5f
            if(solve(inside,.045f+.59f*len,0f)!=null)lo=len else hi=len
        }
        lo
    }
    fun availableSize(size:Float)=if(active)min(size,comfortableSize.coerceAtLeast(.03f)) else size
    fun plus(wall:Barrier)=Boundaries(surfaces+wall,inside)
    // Repeated projection handles corners including non-perpendicular walls.
    private fun solve(p:Site,margin:Float,scale:Float):Site?{
        var x=p.x;var y=p.y;var z=p.z
        repeat(16){
            var worst=0f
            for(i in surfaces.indices){
                val b=surfaces[i]
                val push=margin+(if(scale==0f)0f else scale*extent[i])-b.gap(x,y,z)
                if(push>0f){
                    x+=b.nx*push;y+=b.ny*push;z+=b.nz*push
                    worst=max(worst,push)
                }
            }
            if(worst<.0001f)return Site(x,y,z)
        }
        return null
    }
    fun inset(p:Site,margin:Float):Site{
        if(!active)return p
        return solve(p,margin,0f)?:solve(p,margin*.55f,0f)?:solve(p,.03f,0f)?:inside
    }
    // Reachable goals, plus a look-ahead direction before hitting a wall.
    fun steer(x:Float,z:Float,yaw:Float,length:Float,preferred:Float):Float{
        var closest=1f
        var result=preferred
        for(b in surfaces){
            if(abs(b.ny)>.1f)continue
            val into=cos(yaw)*b.nx-sin(yaw)*b.nz
            if(into<-.18f)continue
            val warning=.17f+.47f*length+max(.19f,length*.55f)*max(0f,into)
            val proximity=b.gap(x,0f,z)/warning
            if(proximity>=closest)continue
            closest=proximity
            val inward=atan2(b.nz,-b.nx)
            val side=if(wrap(preferred-inward)>=0f)1f else -1f
            val tangent=inward+side*(.52f+.86f*proximity.coerceIn(0f,1f))
            result=preferred+wrap(tangent-preferred)*(1.6f*(1f-proximity)).coerceIn(0f,1f)
        }
        return result
    }
    // Exact support of the deformed, yaw-rotated triangles along every wall
    // normal. Fins and flukes are included. Only the origin moves, never
    // individual vertices. In a very tight space uniformly fit the whole calf.
    fun fit(center:Site,yaw:Float,size:Float,vertices:FloatArray):Placement{
        if(!active)return Placement(center,size)
        val c=cos(yaw);val s=sin(yaw)
        for(i in surfaces.indices){
            val b=surfaces[i]
            val x=b.nx*c-b.nz*s;val z=b.nx*s+b.nz*c
            var reach=0f
            var j=0
            while(j<vertices.size){
                reach=max(reach,-(x*vertices[j]+b.ny*vertices[j+1]+z*vertices[j+2]))
                j+=9
            }
            extent[i]=reach
        }
        val padding=.045f
        val scaled=availableSize(size)
        solve(center,padding,scaled)?.let{return Placement(it,scaled)}
        var lo=0f;var hi=scaled
        val pad=if(solve(inside,padding,0f)!=null)padding else .012f
        var best=solve(inside,pad,0f)?:inside
        repeat(10){
            val mid=(lo+hi)*.5f
            val at=solve(center,pad,mid)
            if(at==null)hi=mid else {lo=mid;best=at}
        }
        return Placement(best,lo)
    }
    companion object{val empty=Boundaries(emptyList(),Site(0f,0f,0f))}
}
