package vn.samsungautomation
import org.junit.Assert.*
import org.junit.Test
class RecordWriteGateTest{
    @Test fun exactDevice(){assertTrue(RecordWriteGate.supported("Samsung","SM-G780G",33,"14.7.60","14.5.01.56"));assertFalse(RecordWriteGate.supported("Samsung","SM-G780G",33,"14.7.61","14.5.01.56"))}
    @Test fun binaryOnly(){assertEquals(false,RecordWriteGate.parse("0"));assertEquals(true,RecordWriteGate.parse("1"));assertNull(RecordWriteGate.parse("2"));assertNull(RecordWriteGate.parse(null))}
    @Test fun gates(){assertNull(RecordWriteGate.reject(true,true,false,true,true));assertNotNull(RecordWriteGate.reject(false,true,false,true,true));assertNotNull(RecordWriteGate.reject(true,false,false,true,true));assertNotNull(RecordWriteGate.reject(true,true,null,true,true));assertNotNull(RecordWriteGate.reject(true,true,true,true,true));assertNotNull(RecordWriteGate.reject(true,true,false,true,false))}
}
