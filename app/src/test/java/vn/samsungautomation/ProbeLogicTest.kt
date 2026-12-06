package vn.samsungautomation

import org.junit.Assert.*
import org.junit.Test
class ProbeLogicTest{
    @Test fun candidateFilter(){assertTrue(ProbeLogic.accepts("auto_record_calls","1"));assertFalse(ProbeLogic.accepts("call_record_notification","1"));assertFalse(ProbeLogic.accepts("call_recording_path","/sdcard/a"));assertFalse(ProbeLogic.accepts("call_recording_terms","1"));assertFalse(ProbeLogic.accepts("random","1"))}
    @Test fun reversibleChangesOnly(){val a=mapOf("system:key" to "0","system:fixed" to "1","system:unreliable" to "0");val b=mapOf("system:key" to "1","system:fixed" to "1","system:unreliable" to "1");val c=mapOf("system:key" to "0","system:fixed" to "1","system:unreliable" to "2");assertEquals(listOf(ProbeLogic.Candidate("system:key","0","1")),ProbeLogic.candidates(a,b,c))}
}
