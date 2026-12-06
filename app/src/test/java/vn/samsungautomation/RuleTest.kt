package vn.samsungautomation

import org.junit.Assert.*
import org.junit.Test
import java.time.ZonedDateTime

class RuleTest {
    private val now=ZonedDateTime.parse("2026-12-06T06:00:00+07:00[Asia/Bangkok]")
    private fun at(t:ZonedDateTime)=t.toInstant().toEpochMilli()
    private val r=Rule("a",desired=true)
    @Test fun decisions(){
        assertEquals(Decision.MATCH,decide(true,true,true))
        assertEquals(Decision.CHANGE,decide(false,true,true))
        assertEquals(Decision.CHANGE,decide(true,false,true))
        assertEquals(Decision.OBSERVE,decide(false,true,false))
        assertEquals(Decision.UNAVAILABLE,decide(null,true,true))
    }
    @Test fun nextDaily(){
        assertEquals(now.plusHours(1),r.next(now))
        assertEquals(now.plusHours(25),r.next(now.plusHours(1)))
    }
    @Test fun weekdaysAndCreatedAt(){
        val monday=r.copy(days=1,createdAt=at(now))
        assertEquals(now.plusHours(25),monday.next(now))
        assertNull(monday.latest(now))
        assertEquals(now.plusHours(25),monday.latest(now.plusHours(26)))
    }
    @Test fun multipleSchedulesAndRepeat(){
        val morning=r.copy(createdAt=at(now),repeatMinutes=5,restore=false)
        val evening=r.copy(id="b",hour=22,desired=false,createdAt=at(now))
        val at7=now.plusHours(1)
        val p=Planner.plan(listOf(morning,evening),at7,RunState())
        assertTrue(p.due);assertTrue(p.apply);assertEquals("a",p.active!!.rule.id)
        val state=RunState(p.active!!.key,at(at7),true,false)
        val before=Planner.plan(listOf(morning,evening),at7.plusMinutes(4),state)
        assertFalse(before.due);assertEquals(at(at7.plusMinutes(5)),before.wakeAt)
        val repeat=Planner.plan(listOf(morning,evening),at7.plusMinutes(5),state)
        assertTrue(repeat.due);assertFalse(repeat.apply)
        val next=Planner.plan(listOf(morning,evening),now.plusHours(16),state)
        assertEquals("b",next.active!!.rule.id);assertTrue(next.due);assertTrue(next.apply)
    }
    @Test fun deferredSingleRun(){
        val rule=r.copy(repeat=false,createdAt=at(now))
        val t=now.plusHours(1)
        val p=Planner.plan(listOf(rule),t,RunState())
        val state=RunState(p.active!!.key,at(t),false,true)
        assertFalse(Planner.plan(listOf(rule),t.plusMinutes(1),state).due)
        assertTrue(Planner.plan(listOf(rule),t.plusMinutes(1),state,true).due)
        assertTrue(Planner.plan(listOf(rule),t.plusMinutes(1),state,true).apply)
    }
    @Test fun repeatErrorBackoffAndNextRule(){
        val t=now.plusHours(1)
        val first=r.copy(createdAt=at(now),repeatMinutes=1)
        val p=Planner.plan(listOf(first),t,RunState())
        val state=RunState(p.active!!.key,at(t),false,true)
        val early=Planner.plan(listOf(first),t.plusMinutes(1),state,true)
        assertFalse(early.due);assertEquals(at(t.plusMinutes(15)),early.wakeAt)
        assertTrue(Planner.plan(listOf(first),t.plusMinutes(15),state).due)
        val next=first.copy(id="next",minute=3,desired=false)
        assertEquals(at(t.plusMinutes(3)),Planner.plan(listOf(first,next),t.plusMinutes(1),state).wakeAt)
        assertEquals("next",Planner.plan(listOf(first,next),t.plusMinutes(3),state).active!!.rule.id)
        assertTrue(Planner.plan(listOf(first,next),t.plusMinutes(3),state).due)
    }
    @Test fun newRuleDoesNotRetroactivelyRun(){
        val rule=r.copy(createdAt=at(now.plusHours(2)))
        assertNull(Planner.plan(listOf(rule),now.plusHours(2),RunState()).active)
    }
    @Test fun conflict(){
        assertTrue(r.overlaps(r.copy(id="b")))
        assertFalse(r.overlaps(r.copy(id="b",enabled=false)))
        assertFalse(r.overlaps(r.copy(id="b",hour=8)))
        assertFalse(r.copy(days=1).overlaps(r.copy(id="b",days=2)))
    }
    @Test(expected=IllegalArgumentException::class) fun invalidInterval(){r.copy(repeatMinutes=0)}
}
