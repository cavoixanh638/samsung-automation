package vn.samsungautomation

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class BackupCodecTest {
    private val rule=Rule("test-1",true,true,7,30,127,5,true,true,1)
    @Test fun roundTripResetsCreatedTime(){
        assertEquals(listOf(rule.copy(createdAt=1000)),BackupCodec.decode(BackupCodec.encode(listOf(rule)),1000))
    }
    @Test(expected=IllegalArgumentException::class)
    fun duplicatesRejected(){BackupCodec.decode(BackupCodec.encode(listOf(rule,rule)))}
    @Test(expected=IllegalArgumentException::class)
    fun overlapsRejected(){BackupCodec.decode(BackupCodec.encode(listOf(rule,rule.copy(id="test-2"))))}
    @Test(expected=IllegalArgumentException::class)
    fun badSchemaRejected(){BackupCodec.decode("""{"schema":"unknown","rules":[]}""")}
    @Test(expected=IllegalArgumentException::class)
    fun oversizedRejected(){BackupCodec.decode(" ".repeat(BackupCodec.MAX_BYTES+1))}
    @Test fun csvEscapesAndProtectsFormula(){
        assertEquals("\"a,\"\"b\"\"\"",BackupCodec.csvCell("a,\"b\""))
        assertEquals("\"'=1+1\"",BackupCodec.csvCell("=1+1"))
        val row=JSONObject().put("time",0L).put("kind","monitor").put("actual",false).put("desired",JSONObject.NULL).put("after",true)
        val csv=BackupCodec.historyCsv(JSONArray().put(row))
        assertTrue(csv.startsWith("\uFEFF"))
        assertTrue(csv.contains("\"Giám sát\",\"Tắt\",\"\",\"Bật\""))
    }
}
