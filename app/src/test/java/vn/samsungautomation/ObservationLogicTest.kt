package vn.samsungautomation
import org.junit.Assert.*
import org.junit.Test
class ObservationLogicTest {
    @Test fun firstReadingIsBaseline(){assertFalse(ObservationLogic.changed(null,false));assertFalse(ObservationLogic.changed(null,true))}
    @Test fun unchangedDoesNotLog(){assertFalse(ObservationLogic.changed(false,false));assertFalse(ObservationLogic.changed(true,true))}
    @Test fun bothDirectionsLog(){assertTrue(ObservationLogic.changed(false,true));assertTrue(ObservationLogic.changed(true,false))}
    @Test fun eventDoesNotPushDueTime(){assertEquals(300000L,ObservationLogic.nextElapsed(10000L,300000L,5,false))}
    @Test fun overdueAndReset(){assertEquals(600000L,ObservationLogic.nextElapsed(300000L,300000L,5,false));assertEquals(120000L,ObservationLogic.nextElapsed(60000L,300000L,1,true))}
}
