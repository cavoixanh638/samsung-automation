package vn.samsungautomation

import java.util.Locale

/** Only retain simple numeric/bool values of explicitly call-record-related
 * system-setting keys; never retain contacts, file paths, or private data. */
object ProbeLogic {
    private val values=setOf("0","1","2","3","true","false","on","off")
    private val rejected=listOf("notif","announce","consent","agree","terms","region","csc","country","path","file","contact","number","list","count","date","time","transcript","audio","mic","permission")
    fun accepts(key:String,value:String?):Boolean{
        val k=key.lowercase(Locale.ROOT)
        return k.matches(Regex("[a-z0-9_.-]{1,100}")) && k.contains("call") && k.contains("record") &&
            rejected.none{k.contains(it)} && value?.lowercase(Locale.ROOT) in values
    }
    data class Candidate(val key:String,val off:String,val on:String)
    fun candidates(off:Map<String,String>,on:Map<String,String>,offAgain:Map<String,String>):List<Candidate> =
        off.keys.sorted().mapNotNull{k->
            val a=off[k];val b=on[k];val c=offAgain[k]
            if(a!=null && b!=null && a==c && a!=b)Candidate(k,a,b)else null
        }
}
