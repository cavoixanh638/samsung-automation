package vn.samsungautomation

import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant

object BackupCodec {
    const val MAX_BYTES=262144
    fun encode(rules:List<Rule>):String{
        val items=JSONArray()
        rules.forEach{r->items.put(JSONObject().put("id",r.id).put("enabled",r.enabled).put("desired",r.desired)
            .put("hour",r.hour).put("minute",r.minute).put("days",r.days).put("interval",r.repeatMinutes)
            .put("repeat",r.repeat).put("restore",r.restore))}
        return JSONObject().put("schema","samsung-automation-rules-v1").put("rules",items).toString(2)
    }
    fun decode(raw:String,now:Long=System.currentTimeMillis()):List<Rule>{
        require(raw.toByteArray(Charsets.UTF_8).size<=MAX_BYTES)
        val obj=JSONObject(raw)
        require(obj.getString("schema")=="samsung-automation-rules-v1")
        val items=obj.getJSONArray("rules")
        require(items.length()<=500)
        val rules=(0 until items.length()).map{idx->
            val o=items.getJSONObject(idx)
            val id=o.getString("id")
            require(id.matches(Regex("[A-Za-z0-9_-]{1,80}")))
            Rule(id,o.getBoolean("enabled"),o.getBoolean("desired"),o.getInt("hour"),o.getInt("minute"),o.getInt("days"),
                o.getInt("interval"),o.getBoolean("repeat"),o.getBoolean("restore"),now)
        }
        require(rules.map{it.id}.distinct().size==rules.size)
        require(rules.indices.none{i->(i+1 until rules.size).any{j->rules[i].overlaps(rules[j])}})
        return rules
    }
    internal fun csvCell(s:String):String{
        val first=s.trimStart().firstOrNull()
        val safe=if(first in listOf('=','+','-','@')||s.startsWith("\t")||s.startsWith("\r"))"'"+s else s
        return "\"" + safe.replace("\"","\"\"") + "\""
    }
    fun historyCsv(items:JSONArray):String=buildString{
        append('\uFEFF');append("Thời điểm (UTC),Loại,Trước / thực tế,Yêu cầu,Sau,Kết quả,Nguồn,Backend,Số lần\r\n")
        for(i in 0 until items.length()){
            val o=items.getJSONObject(i)
            fun state(key:String)=if(!o.has(key)||o.isNull(key))"" else if(o.optBoolean(key))"Bật" else "Tắt"
            val cells=listOf(Instant.ofEpochMilli(o.optLong("time")).toString(),if(o.optString("kind")=="monitor")"Giám sát" else "Lịch",
                state("actual"),state("desired"),state("after"),o.optString("result"),o.optString("source"),o.optString("backend"),o.optInt("count",1).toString())
            append(cells.joinToString(","){csvCell(it)});append("\r\n")
        }
    }
}
