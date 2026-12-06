package vn.samsungautomation
import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class Store(context:Context) {
    private val prefs=context.getSharedPreferences("rules",Context.MODE_PRIVATE)
    fun rule()=Rule(prefs.getBoolean("enabled",false),prefs.getBoolean("desired",false),prefs.getInt("hour",7),prefs.getInt("minute",0),prefs.getInt("interval",5),prefs.getBoolean("repeat",true),prefs.getBoolean("restore",true))
    fun save(r:Rule) { prefs.edit().putBoolean("enabled",r.enabled).putBoolean("desired",r.desired).putInt("hour",r.hour).putInt("minute",r.minute).putInt("interval",r.repeatMinutes).putBoolean("repeat",r.repeat).putBoolean("restore",r.restore).apply() }
    fun active()=prefs.getBoolean("active",false)
    fun setActive(value:Boolean) { prefs.edit().putBoolean("active",value).apply() }
    fun lastCheck()=prefs.getLong("lastCheck",0)
    fun status()=prefs.getString("status","Chưa kiểm tra").orEmpty()
    fun checked(status:String) { prefs.edit().putLong("lastCheck",System.currentTimeMillis()).putString("status",status).apply() }
    fun history():JSONArray=try { JSONArray(prefs.getString("history","[]")) } catch (_:Exception) { JSONArray() }
    fun log(actual:Boolean?,desired:Boolean,result:String) {
        val old=history()
        val next=JSONArray()
        next.put(JSONObject().put("time",System.currentTimeMillis()).put("actual",actual?:JSONObject.NULL).put("desired",desired).put("result",result))
        for(i in 0 until minOf(old.length(),499)) next.put(old.getJSONObject(i))
        prefs.edit().putString("history",next.toString()).apply()
    }
    fun clearHistory() { prefs.edit().remove("history").apply() }
}
