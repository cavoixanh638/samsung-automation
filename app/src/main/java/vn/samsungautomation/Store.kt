package vn.samsungautomation

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class Store(context:Context) {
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
    @Synchronized fun record(rule:Rule,result:CheckResult,source:String) {
        val now=System.currentTimeMillis()
        prefs.edit().putLong("lastCheck",now).putString("status",result.status).apply()
        if(!result.error && !result.deferred && result.actual==rule.desired)return
        val old=history()
        val item=JSONObject().put("time",now).put("firstTime",now).put("actual",result.actual?:JSONObject.NULL).put("desired",rule.desired).put("after",result.after?:JSONObject.NULL).put("result",result.status).put("source",source).put("backend",result.backend).put("error",result.error || result.deferred).put("count",1)
        val prev=old.optJSONObject(0)
        val sameError=prev!=null && result.actual==null && prev.isNull("actual") && prev.optString("result")==result.status && prev.optString("backend")==result.backend && prev.optBoolean("desired")==rule.desired
        if(sameError && prev!=null) { item.put("firstTime",prev.optLong("firstTime",prev.optLong("time",now)));item.put("count",prev.optInt("count",1)+1) }
        val next=JSONArray().put(item)
        for(i in (if(sameError)1 else 0) until minOf(old.length(),if(sameError)500 else 499))next.put(old.getJSONObject(i))
        prefs.edit().putString("history",next.toString()).apply()
    }
    @Synchronized fun clearHistory(){prefs.edit().remove("history").apply()}
}
