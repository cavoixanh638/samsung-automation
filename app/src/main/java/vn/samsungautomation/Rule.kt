package vn.samsungautomation

import java.time.ZonedDateTime
import java.time.Instant

data class Rule(
    val id:String, val enabled:Boolean=true, val desired:Boolean=false,
    val hour:Int=7, val minute:Int=0, val days:Int=127,
    val repeatMinutes:Int=5, val repeat:Boolean=true, val restore:Boolean=true,
    val createdAt:Long=0L
) {
    init { require(id.isNotBlank() && hour in 0..23 && minute in 0..59 && days in 1..127 && repeatMinutes in 1..1440 && createdAt>=0) }
    fun allows(day:Int)=days and (1 shl (day-1)) != 0
    fun next(now:ZonedDateTime):ZonedDateTime? {
        if(!enabled)return null
        for(i in 0..7) {
            val date=now.toLocalDate().plusDays(i.toLong())
            if(!allows(date.dayOfWeek.value))continue
            val t=date.atTime(hour,minute).atZone(now.zone)
            if(t.isAfter(now) && t.toInstant().toEpochMilli()>=createdAt)return t
        }
        return null
    }
    fun latest(now:ZonedDateTime):ZonedDateTime? {
        if(!enabled)return null
        for(i in 0..7) {
            val date=now.toLocalDate().minusDays(i.toLong())
            if(!allows(date.dayOfWeek.value))continue
            val t=date.atTime(hour,minute).atZone(now.zone)
            if(!t.isAfter(now) && t.toInstant().toEpochMilli()>=createdAt)return t
        }
        return null
    }
    fun overlaps(other:Rule)=enabled && other.enabled && id!=other.id && hour==other.hour && minute==other.minute && days and other.days!=0
}
data class Occurrence(val rule:Rule,val at:Long) {
    val key:String get()=rule.id+":"+at
}
data class RunState(val key:String="",val lastAttempt:Long=0,val initialDone:Boolean=false,val deferred:Boolean=false)
data class Plan(val active:Occurrence?,val due:Boolean,val apply:Boolean,val wakeAt:Long?)
object Planner {
    fun plan(rules:List<Rule>, now:ZonedDateTime, state:RunState, retryDeferred:Boolean=false):Plan {
        val ms=now.toInstant().toEpochMilli()
        val active=rules.mapNotNull { r->r.latest(now)?.let{Occurrence(r,it.toInstant().toEpochMilli())} }
            .maxWithOrNull(compareBy<Occurrence>{it.at}.thenBy{it.rule.id})
        val next=rules.mapNotNull{it.next(now)?.toInstant()?.toEpochMilli()}.minOrNull()
        if(active==null)return Plan(null,false,false,next)
        val same=state.key==active.key
        val initial=!same || !state.initialDone
        val interval=(if(same && state.deferred)maxOf(15,active.rule.repeatMinutes) else active.rule.repeatMinutes)*60000L
        val retryAt=if(same && active.rule.repeat) state.lastAttempt+interval else null
        val due=!same || (same && state.deferred && retryDeferred && !active.rule.repeat) || (retryAt!=null && ms>=retryAt)
        val wake=listOfNotNull(next,retryAt?.takeIf{it>ms}).minOrNull()
        return Plan(active,due,initial || active.rule.restore,wake)
    }
    fun zone(ms:Long,now:ZonedDateTime)=Instant.ofEpochMilli(ms).atZone(now.zone)
}
enum class Decision { MATCH, CHANGE, OBSERVE, UNAVAILABLE }
fun decide(actual:Boolean?, desired:Boolean, restore:Boolean):Decision = when {
    actual==null->Decision.UNAVAILABLE
    actual==desired->Decision.MATCH
    restore->Decision.CHANGE
    else->Decision.OBSERVE
}
data class CheckResult(val actual:Boolean?,val after:Boolean?,val status:String,val deferred:Boolean=false,val error:Boolean=false,val backend:String="Background")
