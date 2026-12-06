package vn.samsungautomation
import org.junit.Assert.*
import org.junit.Test
import java.time.ZonedDateTime
class RuleTest {
    @Test fun decisions() {
        assertEquals(Decision.MATCH,decide(true,true,true))
        assertEquals(Decision.CHANGE,decide(false,true,true))
        assertEquals(Decision.CHANGE,decide(true,false,true))
        assertEquals(Decision.OBSERVE,decide(false,true,false))
        assertEquals(Decision.UNAVAILABLE,decide(null,true,true))
    }
    @Test fun dailyFuture() {
        val now=ZonedDateTime.parse("2026-12-06T06:00:00+07:00[Asia/Bangkok]")
        assertEquals(now.plusHours(1),Rule().nextDaily(now))
        assertEquals(now.plusHours(25),Rule().nextDaily(now.plusHours(1)))
    }
    @Test(expected=IllegalArgumentException::class) fun invalidInterval() { Rule(repeatMinutes=0) }
}
