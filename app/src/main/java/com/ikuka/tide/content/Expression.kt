package com.ikuka.tide.content

import kotlin.math.*

/** Additive movement in the animal's coordinate system. The swimming path,
 * transient gesture, and delayed fin/tail response run on separate clocks. */
internal enum class Act(val duration:Float){
    FLOAT(4.8f), SOUND(4.35f), SURFACE(3.8f), BANK(4.3f), COAST(4.8f),
    LISTEN(2.25f), CHECK(2.2f), RECOGNISE(2f), THANK(1.8f), SALUTE(2.1f),
    NOTICE(1.35f), PRESS(3.2f), OFFER(2.8f), HOVER(3.6f), ASK(2.4f),
    SPIRAL(2.65f), BRAKE(2.3f), TURN_CHEEK(2.7f), PRESENT(2.5f),
    LEAN(2.1f), RUB(2.25f), ROLL_OVER(2.6f), GULP(1.35f), SCOOP(1.5f),
    LOW(1.6f), HIGH(1.55f), TRILL(1.8f), LEAVE(1.9f), STRETCH(2.65f), PEEK(2.1f)
}
private fun smooth(x:Float)=x.coerceIn(0f,1f).let{it*it*(3f-2f*it)}
private fun bell(x:Float,mean:Float,width:Float):Float {
    val a=(x-mean)/width
    return exp(-a*a)
}
// Closed-form critically damped spring, stable even on a long render frame.
private class Follower(private val w:Float){
    var x=0f
    private var v=0f
    fun step(target:Float,dt:Float):Float{
        val e=exp(-w*dt)
        val d=x-target
        val t=(v+w*d)*dt
        x=target+(d+t)*e
        v=(v-w*t)*e
        return x
    }
}
internal class Expression {
    var act=Act.FLOAT
        private set
    private var elapsed=0f
    private var spin=4f
    private var spinDir=1f
    private var side=1f
    private var route=0
    private var contact=0
    private var arrivals=0
    private var feeding=0
    private var contactOffset=0
    private var arrivalOffset=0
    private var wasTouching=false
    private var wasStill=false
    private var wasSea=false
    private var wasAtWindow=false
    private var wasWaiting=false
    private var previousNote=0
    private var wasPetted=false
    private var previous=Mood.NAP
    private var oldTraining=-1
    private var refusals=0
    private var wasLooking=false
    private var checked=false
    private var turningSide=1f
    private var tempo=1f
    private val left=Follower(9f)
    private val right=Follower(8.4f)
    private val follow=Follower(6f)
    var leftFin=0f;var rightFin=0f;var attention=0f
    private var t=0f
    private val rise=Follower(13f)
    private val drift=Follower(10f)
    private val surge=Follower(14f)
    private val pitch=Follower(16f)
    private val turn=Follower(12f)
    private val roll=Follower(11f)
    private val fins=Follower(10f)
    private val push=Follower(12f)
    private val look=Follower(18f)
    var lift=0f;var front=0f;var lateral=0f
    var nod=0f;var bend=0f;var bank=0f;var fan=0f;var kick=0f
    var closed=0f;var mouth=0f;var spiral=0f;var lag=0f
    val cruiseSpeed get()=when(act){
        Act.SOUND->1.28f;Act.COAST->.64f;Act.LEAVE->1.34f
        Act.LISTEN,Act.CHECK,Act.RECOGNISE->.40f
        Act.SPIRAL->1.18f;else->1f
    }
    private fun begin(next:Act){
        act=next;elapsed=0f;turningSide=side
        tempo=if(next==Act.SPIRAL)1f else .98f+.07f*sin(t*1.37f)
        if(next==Act.SPIRAL && turnFinished){spin=0f;spinDir=side}
    }
    // A commanded turn waits for any previous tail follow-through to finish.
    val turnFinished get()=spin>=Act.SPIRAL.duration
    fun startTurn(direction:Float):Boolean{
        if(!turnFinished)return false
        begin(Act.SPIRAL)
        spinDir=if(direction==0f)side else direction
        return true
    }
    fun step(p:Pet,dt:Float){
        val l=p.life
        val training=l.learn.values.sum()
        val pat=l.patTime>0f
        val resting=p.swim.arrived
        val eating=p.mood==Mood.EAT
        val learning=l.lesson!=null
        val sea=l.spell==Spell.DEEP
        val window=l.knocking
        val moving=p.mood==Mood.ROAM
        val facing=cos(p.swim.yaw+p.faceYaw)
        if(abs(facing)>.25f && elapsed>.4f && !pat)side=if(facing>0)1f else -1f
        val looking=l.visits.watching
        val offer=p.invitation
        val toward=atan2(p.view.z-p.swim.z,p.swim.x-p.view.x)
        val offset=wrap(toward-p.swim.yaw).coerceIn(-1.2f,1.2f)
        attention=follow.step(if(looking || offer!=null)offset*(if(resting).27f else .19f) else 0f,dt)
        val friendly=l.g.bond>=31 || l.g.style>=4
        when{
            p.mood==Mood.ROLL && p.turning->Unit
            looking && !wasLooking->begin(Act.NOTICE)
            p.replaying && p.sung>previousNote->begin(when(p.sung){1->Act.LOW;2->Act.HIGH;else->Act.TRILL})
            p.firstPat && !wasPetted->begin(Act.TURN_CHEEK)
            p.mood==Mood.WAKE && previous!=Mood.WAKE ->begin(Act.STRETCH)
            pat && !wasTouching->{
                if(contact==0)contactOffset=if(friendly)1 else 0
                val pick=when((contact++ + contactOffset)%3){
                    0->Act.LEAN;1->Act.RUB;else->Act.ROLL_OVER
                }
                begin(pick)
            }
            l.refusal!=refusals ->begin(if(l.happy<50)Act.LEAVE else if(l.g.brain<40)Act.LISTEN else Act.CHECK)
            training>oldTraining && oldTraining>=0 ->begin(when(training%3){
                1->Act.THANK;2->Act.SALUTE;else->Act.RECOGNISE
            })
            sea && !wasSea->begin(Act.SPIRAL)
            window && !wasAtWindow->begin(Act.PEEK)
            l.waiting && !wasWaiting->begin(when(l.beats){0->Act.LOW;1->Act.HIGH;else->Act.TRILL})
            offer!=null && resting && (!wasStill || (p.checkingIn && !checked) || elapsed>act.duration)->{
                val pick=when{
                    p.checkingIn && !checked->Act.ASK
                    wasStill->if(act==Act.HOVER)Act.LISTEN else Act.HOVER
                    offer.wish==Wish.CHEEK->Act.PRESS
                    offer.wish==Wish.DUET->Act.LOW
                    offer.wish==Wish.TURN->Act.OFFER
                    offer.wish==Wish.RETURN->Act.PEEK
                    else->Act.SCOOP
                }
                begin(pick)
            }
            resting && !wasStill && eating->begin(if(feeding++%2==0)Act.GULP else Act.SCOOP)
            resting && !wasStill && p.mood==Mood.COME->{
                if(arrivals==0)arrivalOffset=if(friendly)1 else 0
                val pick=when((arrivals++ + arrivalOffset)%3){
                    0->Act.BRAKE;1->Act.TURN_CHEEK;else->Act.PRESENT
                }
                begin(pick)
            }
            moving && l.visits.waitingFor!=null && (previous!=Mood.ROAM || elapsed>act.duration)->
                begin(if(previous!=Mood.ROAM || act==Act.HOVER)Act.LISTEN else Act.HOVER)
            moving && previous!=Mood.ROAM && previous!=Mood.WAKE && !pat->begin(Act.LEAVE)
            moving && !learning && !window && !pat && elapsed>act.duration->{
                val sequence=if(sea)deep else if(friendly)close else wild
                var pick=sequence[route++%sequence.size]
                if(pick==act)pick=sequence[route++%sequence.size]
                begin(pick)
            }
        }
        previousNote=p.sung;wasPetted=p.firstPat
        wasTouching=pat;wasStill=resting && !moving;previous=p.mood;oldTraining=training
        wasAtWindow=window;refusals=l.refusal;wasWaiting=l.waiting;wasSea=sea
        wasLooking=looking;checked=p.checkingIn
        elapsed+=dt*tempo;t+=dt;spin+=dt
        val u=(elapsed/act.duration).coerceAtMost(1f)
        val a=sin(PI.toFloat()*u).coerceAtLeast(0f)
        val b=sin(2f*PI.toFloat()*u)*a
        val e=bell(u,.29f,.15f)
        val f=bell(u,.67f,.19f)
        val v=a*a
        var y=0f;var x=0f;var forward=0f;var chin=0f;var yaw=0f
        var shoulder=0f;var flap=0f;var stroke=0f;var lid=0f
        mouth=0f
        when(act){
            Act.NOTICE->{chin=.18f*e;shoulder=.21f*a;stroke=-.48f*e+.40f*f;flap=-.3f*v;lid=.43f*e}
            Act.PRESS->{chin=.14f*e;forward=.058f*a;x=.038f*b;shoulder=-.57f*v;yaw=.28f*e;lid=.68f*f;flap=-.41f*v}
            Act.OFFER->{shoulder=1.13f*e-.41f*f;flap=.57f*f;chin=.19f*a;stroke=.34f*e;y=.068f*v}
            Act.HOVER->{forward=.021f*b;chin=.084f*b;flap=.17f*b;shoulder=.15f*b;lid=.82f*bell(u,.59f,.045f)}
            Act.ASK->{forward=.043f*e;chin=.19f*e-.07f*f;shoulder=.34f*f;flap=-.46f*f;stroke=.24f*e}
            Act.FLOAT->{y=.048f*a;chin=.13f*b;shoulder=.17f*b}
            Act.SOUND->{y=-.116f*v;chin=-.36f*b;flap=.38f*a;stroke=.58f*e}
            Act.SURFACE->{y=.114f*v;chin=.39f*b;stroke=.48f*e;flap=-.49f*f}
            Act.BANK->{shoulder=.88f*a;yaw=.29f*b;flap=-.40f*a;stroke=.34f*f}
            Act.COAST->{y=.063f*b;stroke=-.45f*a;flap=.42f*a;lid=.6f*f}
            Act.LISTEN->{chin=.42f*e-.15f*f;shoulder=.60f*f;y=.054f*a;yaw=.34f*f;flap=-.56f*e}
            Act.CHECK->{yaw=.55f*b;shoulder=.51f*b;y=.050f*b;flap=.44f*f;lid=.82f*e}
            Act.RECOGNISE->{chin=.38f*b;forward=.071f*v;y=.052f*v;stroke=.64f*e;flap=-.42f*f}
            Act.THANK->{chin=-.34f*b;y=-.050f*b;lid=.95f*v;stroke=.52f*f}
            Act.SALUTE->{shoulder=-.90f*v;flap=.80f*e-.57f*f;chin=.30f*a;y=.073f*v}
            Act.SPIRAL->{y=.102f*v;chin=.34f*b;stroke=.55f*e;flap=-.43f*v}
            Act.BRAKE->{forward=.065f*e-.014f*f;chin=.26f*b;y=.047f*v;flap=-.72f*e;stroke=-.28f*f}
            Act.TURN_CHEEK->{yaw=.46f*a;shoulder=-.57f*v;x=.061f*b;y=.06f*v;chin=.22f*b;flap=-.66f*f}
            Act.PRESENT->{y=.089f*v;chin=.34f*a;forward=.063f*v;flap=-.71f*a;shoulder=.36f*b}
            Act.LEAN->{forward=.085f*a;chin=.38f*v;shoulder=.74f*v;y=.083f*v;lid=a;flap=-.62f*f}
            Act.RUB->{x=.079f*b;forward=.065f*a;y=.073f*v;yaw=.46f*b;shoulder=-.64f*b;chin=.27f*a;lid=a;flap=-.43f*a}
            Act.ROLL_OVER->{shoulder=1.54f*v;y=.071f*a;chin=.27f*b;stroke=.64f*f;lid=.94f*v;flap=.51f*v}
            Act.GULP->{chin=-.27f*b;forward=.047f*e;y=.031f*f;lid=.83f*e;mouth=.75f*e;flap=-.55f*e}
            Act.SCOOP->{chin=.34f*b;y=.062f*b;mouth=.87f*e;shoulder=.57f*v;flap=.28f*b}
            Act.LOW->{chin=-.32f*b;y=-.052f*v;flap=.27f*a;mouth=.65f*a}
            Act.HIGH->{chin=.43f*v;y=.095f*a;flap=-.70f*v;mouth=.84f*a}
            Act.TRILL->{chin=.23f*sin(u*15f)*a;y=.061f*v;shoulder=.57f*b;flap=.56f*b;mouth=.62f*v}
            Act.LEAVE->{chin=-.31f*b;y=-.054f*v;shoulder=.54f*a;stroke=.79f*e;flap=.47f*f}
            Act.STRETCH->{y=.042f*v;chin=.33f*f;flap=-.72f*f;mouth=.50f*f;stroke=.53f*f}
            Act.PEEK->{yaw=.31f*b;chin=.36f*e;forward=.064f*e;flap=-.62f*e}
        }
        val hold=if(resting && !eating)1f else 0f
        val awake=if(p.mood==Mood.NAP || p.mood==Mood.REST)0f else 1f
        lift=rise.step((y+hold*.026f*sin(2.28f*t))*awake,dt)
        lateral=drift.step(x*turningSide*awake,dt)
        front=surge.step((forward+hold*.019f*cos(t*1.61f))*awake,dt)
        nod=pitch.step((chin+hold*.11f*sin(t*2.15f))*awake,dt)
        bend=turn.step((yaw*turningSide+attention+hold*.072f*sin(t*1.9f))*awake,dt)
        bank=roll.step(shoulder*turningSide*awake,dt)
        val speed=p.swim.speed/p.scale
        val braking=if(!moving && !resting && (p.mood==Mood.COME || eating || p.mood==Mood.ROLL))
            smooth((.39f-speed)/.30f)*smooth(p.swim.tailRelax*4.5f) else 0f
        fan=fins.step((flap+.27f*braking)*awake,dt)
        val rudder=(p.swim.lean*.74f+attention*.53f+bank*.16f).coerceIn(-.46f,.46f)
        leftFin=left.step((rudder+.058f*sin(t*1.68f+.4f))*awake,dt)
        rightFin=right.step((-rudder+.047f*sin(t*1.34f-.9f))*awake,dt)
        kick=push.step(stroke*awake,dt)
        closed=look.step(lid*awake,dt)
        spiral=6.2831853f*spinDir*smooth(spin/2.18f)
        lag=6.2831853f*spinDir*smooth((spin-.44f)/2.18f)-spiral
        if(spin>2.63f){spiral=0f;lag=0f}
    }
    private val close=arrayOf(Act.SURFACE,Act.COAST,Act.BANK,Act.FLOAT,Act.SOUND)
    private val wild=arrayOf(Act.SOUND,Act.BANK,Act.SURFACE,Act.COAST)
    private val deep=arrayOf(Act.SURFACE,Act.BANK,Act.SOUND,Act.SPIRAL,Act.COAST)
}
