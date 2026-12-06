package vn.samsungautomation

import org.junit.Assert.*
import org.junit.Test
class BackgroundEngineTest {
    private class Fake(var state:Boolean=false,var readAllowed:Boolean=true,var writeAllowed:Boolean=true,var applies:Boolean=true,var failVerify:Boolean=false):CallSettingBackend{
        override val name="test"
        var reads=0;var writes=0
        override fun health()=Capability(readAllowed,writeAllowed,"unavailable")
        override fun read():ReadResult{
            reads++
            return if(!readAllowed || (failVerify && reads>1))ReadResult.Failure("read failed") else ReadResult.Value(state)
        }
        override fun write(value:Boolean):WriteResult{writes++;if(applies)state=value;return WriteResult.Accepted}
    }
    @Test fun matchDoesNotWrite(){val f=Fake();val x=BackgroundEngine.check(f,false,true);assertFalse(x.error);assertEquals(0,f.writes)}
    @Test fun driftWritesOnceAndVerifies(){val f=Fake();val x=BackgroundEngine.check(f,true,true);assertFalse(x.error);assertEquals(true,x.after);assertEquals(1,f.writes);assertEquals(2,f.reads)}
    @Test fun observesWithoutWriting(){val f=Fake();val x=BackgroundEngine.check(f,true,false);assertFalse(x.error);assertEquals(false,x.after);assertEquals(0,f.writes)}
    @Test fun unsupportedNeverWrites(){val f=Fake(readAllowed=false);assertTrue(BackgroundEngine.check(f,true,true).error);assertEquals(0,f.writes)}
    @Test fun readOnlyNeverWrites(){val f=Fake(writeAllowed=false);assertTrue(BackgroundEngine.check(f,true,true).error);assertEquals(0,f.writes)}
    @Test fun noVerifyNoSuccess(){val f=Fake(applies=false);val x=BackgroundEngine.check(f,true,true);assertTrue(x.error);assertEquals(1,f.writes);assertEquals(false,x.after)}
    @Test fun verifyFailureNoSuccess(){val f=Fake(failVerify=true);val x=BackgroundEngine.check(f,true,true);assertTrue(x.error);assertNull(x.after);assertEquals(1,f.writes)}
    @Test fun invalidatedRuleStopsWrite(){val f=Fake();var calls=0;val x=BackgroundEngine.check(f,true,true){++calls==1};assertTrue(x.error);assertEquals(0,f.writes)}
    @Test fun productionUnverified(){assertFalse(BackendRegistry.recordCalls.health().canRead);assertFalse(BackendRegistry.recordCalls.health().canWrite);assertTrue(BackgroundEngine.check(BackendRegistry.recordCalls,true,true).error)}
}
