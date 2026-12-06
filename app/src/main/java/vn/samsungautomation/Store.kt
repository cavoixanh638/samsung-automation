package vn.samsungautomation

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class Store(context:Context) {
    companion object { private val historyLock=Any() }
    private val prefs=context.getSharedPreferences("rules",Context.MODE_PRIVATE)
    private fun parseArray(key:String):JSONArray=try { JSONArray(prefs.getString(key,"[]")) } catch(_:Exception){JSONArray()}
    fun rules():List<Rule> {
        val arr=parseArray("rulesV2")
        return (0 until arr.length()).mapNotNull { i ->
            try {
                val o=arr.getJSONObject(i)
                Rule(o.getString("id"),o.optBoolean("enabled",false),o.optBoolean("desired",false),o.getInt("hour"),o.getInt("minute"),o.getInt("days"),o.getInt("interval"),o.optBoolean("repeat",true),o.optBoolean("restore",true),o.optLong("createdAt",0))
            } catch(_:Exception){null}
        }.sortedWith(compareBy<Rule>{it.hour}.thenBy{it.minute}.thenBy{it.id})
    }
    fun saveRules(rules:List<Rule>) {
        val a=JSONArray()
        rules.forEach { r->a.put(JSONObject().put("id",r.id).put("enabled",r.enabled).put("desired",r.desired).put("hour",r.hour).put("minute",r.minute).put("days",r.days).put("interval",r.repeatMinutes).put("repeat",r.repeat).put("restore",r.restore).put("createdAt",r.createdAt)) }
        prefs.edit().putString("rulesV2",a.toString()).apply()
    }
    fun migrate() {
        if(prefs.contains("rulesV2"))return
        val old=if(prefs.contains("hour"))listOf(Rule("v1",false,prefs.getBoolean("desired",false),prefs.getInt("hour",7).coerceIn(0,23),prefs.getInt("minute",0).coerceIn(0,59),127,prefs.getInt("interval",5).coerceIn(1,1440),prefs.getBoolean("repeat",true),prefs.getBoolean("restore",true),System.currentTimeMillis())) else emptyList()
        saveRules(old)
    }
    fun state()=RunState(prefs.getString("runKey","").orEmpty(),prefs.getLong("attempt",0),prefs.getBoolean("initialDone",false),prefs.getBoolean("deferred",false))
    fun setState(s:RunState) { prefs.edit().putString("runKey",s.key).putLong("attempt",s.lastAttempt).putBoolean("initialDone",s.initialDone).putBoolean("deferred",s.deferred).apply() }
    var paused:Boolean
        get()=prefs.getBoolean("paused",false)
        set(v){prefs.edit().putBoolean("paused",v).apply()}
    @Synchronized fun migrateBackground() {
        migrate()
        if(prefs.getBoolean("backgroundMigrated",false))return
        prefs.edit().putBoolean("backgroundMigrated",true).remove("autoOpen").putBoolean("paused",true)
            .remove("runKey").remove("attempt").remove("initialDone").remove("deferred")
            .putString("status","Chờ xác minh backend chạy ngầm").apply()
    }
    fun setStatus(message:String){prefs.edit().putString("status",message).apply()}
    var consent:Boolean
        get()=prefs.getBoolean("consent",false)
        set(v){prefs.edit().putBoolean("consent",v).apply()}
    fun lastCheck()=prefs.getLong("lastCheck",0)
    fun status()=prefs.getString("status","Chưa kiểm tra").orEmpty()
    fun history()=parseArray("history")
    fun record(rule:Rule,result:CheckResult,source:String) = synchronized(historyLock) {
        val now=System.currentTimeMillis()
        prefs.edit().putLong("lastCheck",now).putString("status",result.status).apply()
        if(!result.error && !result.deferred && result.actual==rule.desired){prefs.edit().remove("lastScheduleEvent").apply();return@synchronized}
        val signature=listOf(rule.id,source,result.actual,rule.desired,result.after,result.status,result.backend).joinToString("|")
        if(!result.error && !result.deferred && prefs.getString("lastScheduleEvent","")==signature)return@synchronized
        prefs.edit().putString("lastScheduleEvent",signature).apply()
        val old=history()
        val item=JSONObject().put("kind","schedule").put("time",now).put("firstTime",now).put("actual",result.actual?:JSONObject.NULL).put("desired",rule.desired).put("after",result.after?:JSONObject.NULL).put("result",result.status).put("source",source).put("backend",result.backend).put("error",result.error || result.deferred).put("count",1)
        val prev=old.optJSONObject(0)
        val sameError=prev!=null && result.actual==null && prev.isNull("actual") && prev.optString("result")==result.status && prev.optString("backend")==result.backend && prev.optBoolean("desired")==rule.desired
        if(sameError && prev!=null) { item.put("firstTime",prev.optLong("firstTime",prev.optLong("time",now)));item.put("count",prev.optInt("count",1)+1) }
        val next=JSONArray().put(item)
        for(i in (if(sameError)1 else 0) until minOf(old.length(),if(sameError)500 else 499))next.put(old.getJSONObject(i))
        prefs.edit().putString("history",next.toString()).apply()
    }
    fun clearHistory()=synchronized(historyLock){prefs.edit().remove("history").remove("lastScheduleEvent").apply();Unit}
    data class MonitorConfig(val enabled:Boolean,val minutes:Int,val generation:Long)
    fun monitorConfig()=MonitorConfig(prefs.getBoolean("monitorEnabled",false),prefs.getInt("monitorMinutes",5).coerceIn(1,1440),prefs.getLong("monitorGeneration",0))
    fun configureMonitor(enabled:Boolean,minutes:Int)=synchronized(historyLock){
        require(minutes in 1..1440)
        val old=monitorConfig()
        val edit=prefs.edit().putBoolean("monitorEnabled",enabled).putInt("monitorMinutes",minutes)
            .putLong("monitorGeneration",old.generation+1).remove("monitorNextElapsed").remove("monitorNextWall")
        if(enabled!=old.enabled)edit.remove("monitorBaseline").remove("monitorError")
        edit.apply()
    }
    fun backupJson()=BackupCodec.encode(rules())
    fun restoreRules(rules:List<Rule>){
        paused=true
        setState(RunState())
        consent=false
        saveRules(rules)
    }
    fun monitorNextElapsed()=prefs.getLong("monitorNextElapsed",0)
    fun monitorNextWall()=prefs.getLong("monitorNextWall",0)
    fun setMonitorNext(elapsed:Long,wall:Long){prefs.edit().putLong("monitorNextElapsed",elapsed).putLong("monitorNextWall",wall).apply()}
    fun monitorLastCheck()=prefs.getLong("monitorLastCheck",0)
    fun monitorCurrent()=RecordWriteGate.parse(prefs.getString("monitorCurrent",null))
    fun monitorStatus()=prefs.getString("monitorStatus","Chưa kiểm tra").orEmpty()
    fun recordObservation(config:MonitorConfig,result:ReadResult,source:String)=synchronized(historyLock){
        if(monitorConfig().generation!=config.generation)return@synchronized
        val now=System.currentTimeMillis()
        val baseline=RecordWriteGate.parse(prefs.getString("monitorBaseline",null))
        val oldError=prefs.getString("monitorError",null)
        val e=prefs.edit().putLong("monitorLastCheck",now)
        var item:JSONObject?=null
        when(result){
            is ReadResult.Value->{
                val value=result.enabled
                val raw=if(value)"1" else "0"
                e.putString("monitorCurrent",raw).putString("monitorStatus","Đã đọc · "+source)
                if(config.enabled){
                    e.putString("monitorBaseline",raw).remove("monitorError")
                    if(ObservationLogic.changed(baseline,value)){
                        item=JSONObject().put("kind","monitor").put("actual",baseline).put("after",value)
                            .put("desired",JSONObject.NULL).put("error",false)
                            .put("result",if(oldError!=null)"Khác lần đọc gần nhất sau gián đoạn" else "Phát hiện thay đổi trạng thái")
                    }
                }
            }
            is ReadResult.Failure->{
                e.remove("monitorCurrent").putString("monitorStatus",result.message)
                if(config.enabled){
                    e.putString("monitorError",result.message)
                    if(oldError!=result.message)item=JSONObject().put("kind","monitor").put("actual",JSONObject.NULL)
                        .put("after",JSONObject.NULL).put("desired",JSONObject.NULL).put("error",true).put("result",result.message)
                }
            }
        }
        if(item!=null){
            item.put("time",now).put("firstTime",now).put("source",source).put("backend","Settings.System · chỉ đọc").put("count",1)
            val old=history()
            val next=JSONArray().put(item)
            for(i in 0 until minOf(old.length(),499))next.put(old.getJSONObject(i))
            e.putString("history",next.toString())
        }
        e.apply()
    }
}
