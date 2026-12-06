package vn.samsungautomation

import java.time.ZonedDateTime

data class Rule(val enabled:Boolean=false,val desired:Boolean=false,val hour:Int=7,val minute:Int=0,val repeatMinutes:Int=5,val repeat:Boolean=true,val restore:Boolean=true) {
    init { require(hour in 0..23 && minute in 0..59 && repeatMinutes in 1..1440) }
    fun nextDaily(now:ZonedDateTime):ZonedDateTime {
        val candidate = now.toLocalDate().atTime(hour,minute).atZone(now.zone)
        return if(candidate.isAfter(now)) candidate else now.toLocalDate().plusDays(1).atTime(hour,minute).atZone(now.zone)
    }
}
enum class Decision { MATCH, CHANGE, OBSERVE, UNAVAILABLE }
fun decide(actual:Boolean?, desired:Boolean, restore:Boolean):Decision = when {
    actual == null -> Decision.UNAVAILABLE
    actual == desired -> Decision.MATCH
    restore -> Decision.CHANGE
    else -> Decision.OBSERVE
}
