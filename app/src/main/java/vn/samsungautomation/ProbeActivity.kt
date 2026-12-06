package vn.samsungautomation

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.*
import org.json.JSONObject
import java.util.concurrent.Executors

class ProbeActivity:Activity(){
    private val io=Executors.newSingleThreadExecutor()
    private lateinit var report:TextView
    private lateinit var buttons:List<Button>
    private var busy=false
    private val prefs by lazy{getSharedPreferences("record_probe",MODE_PRIVATE)}
    private fun dp(n:Int)=(n*resources.displayMetrics.density).toInt()
    override fun onCreate(b:Bundle?){
        super.onCreate(b)
        val scroll=ScrollView(this)
        val body=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(18),dp(16),dp(18),dp(16))}
        scroll.addView(body);setContentView(scroll)
        body.addView(TextView(this).apply{text="Chẩn đoán Auto record calls";textSize=22f})
        body.addView(TextView(this).apply{
            text="Chỉ đọc các bảng Settings mà Android cho phép ứng dụng truy cập. Không thay đổi cài đặt, không tự mở Phone. Không cần Accessibility hay root. Bạn tự mở Samsung Phone, chỉnh công tắc rồi quay lại đây. Thử Tắt → Bật → Tắt, sau đó trả về trạng thái ban đầu. Chỉ bật ghi âm nếu đã đáp ứng yêu cầu thông báo/đồng ý."
            textSize=15f;setPadding(0,dp(10),0,dp(10))
        })
        buttons=listOf("1. Chụp trạng thái TẮT","2. Chụp trạng thái BẬT","3. Chụp lại trạng thái TẮT").mapIndexed{i,title->
            Button(this).apply{text=title;isAllCaps=false;setOnClickListener{capture(i)}}.also{body.addView(it)}
        }
        report=TextView(this).apply{textSize=14f;setTextIsSelectable(true);setPadding(0,dp(12),0,dp(12))}
        body.addView(report)
        body.addView(Button(this).apply{text="Sao chép báo cáo";isAllCaps=false;setOnClickListener{
            if(!busy){getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("Samsung Automation diagnostics",report.text));Toast.makeText(this@ProbeActivity,"Đã sao chép báo cáo",Toast.LENGTH_SHORT).show()}
        }})
        body.addView(Button(this).apply{text="Xóa kết quả chẩn đoán";isAllCaps=false;setOnClickListener{if(!busy){prefs.edit().clear().apply();refresh()}}})
        refresh()
    }
    private fun snapshot():Pair<JSONObject,JSONObject>{
        val data=JSONObject();val access=JSONObject()
        val tables=listOf("system" to Settings.System.CONTENT_URI,"secure" to Settings.Secure.CONTENT_URI,"global" to Settings.Global.CONTENT_URI)
        for((name,uri) in tables){
            try{
                val cursor=contentResolver.query(uri,arrayOf("name","value"),null,null,null)
                if(cursor==null){access.put(name,"Không có kết quả");continue}
                cursor.use{
                    val k=it.getColumnIndex("name");val v=it.getColumnIndex("value")
                    if(k<0 || v<0){access.put(name,"Không có cột phù hợp");return@use}
                    var n=0
                    while(it.moveToNext()){
                        val key=it.getString(k)?:continue
                        val value=it.getString(v)
                        if(ProbeLogic.accepts(key,value)){data.put(name+":"+key,value);n++}
                    }
                    access.put(name,"Đọc được; "+n+" khóa ứng viên")
                }
            }catch(_:SecurityException){access.put(name,"Android từ chối truy cập")}
            catch(_:Exception){access.put(name,"Không hỗ trợ truy vấn")}
        }
        return data to access
    }
    private fun capture(index:Int){
        if(busy || (index>0 && !prefs.contains("snapshot"+(index-1))))return
        busy=true;buttons.forEach{it.isEnabled=false};report.text="Đang đọc cài đặt được phép..."
        io.execute{
            val (data,access)=snapshot()
            val edit=prefs.edit().putString("snapshot"+index,data.toString()).putString("access"+index,access.toString())
            for(i in index+1..2)edit.remove("snapshot"+i).remove("access"+i)
            edit.apply()
            runOnUiThread{if(!isDestroyed){busy=false;refresh()}}
        }
    }
    private fun read(key:String):JSONObject=try{JSONObject(prefs.getString(key,"{}")?:"{}")}catch(_:Exception){JSONObject()}
    private fun map(o:JSONObject)=o.keys().asSequence().associateWith{o.getString(it)}
    @Suppress("DEPRECATION")
    private fun version(p:String)=try{packageManager.getPackageInfo(p,0).versionName?:"?"}catch(_:Exception){"Không xác định"}
    private fun refresh(){
        buttons.forEachIndexed{i,b->b.isEnabled=!busy && (i==0 || prefs.contains("snapshot"+(i-1)))}
        val sb=StringBuilder("Samsung Automation 0.3-alpha · báo cáo chỉ đọc\n")
        sb.append("Model: ").append(Build.MODEL).append("\nAndroid: ").append(Build.VERSION.RELEASE).append("\nSamsung Phone: ").append(version("com.samsung.android.dialer")).append("\nTelephony UI: ").append(version("com.samsung.android.app.telephonyui")).append("\n")
        for(i in 0..2){
            sb.append(listOf("Tắt","Bật","Tắt lại")[i]).append(": ")
            if(!prefs.contains("snapshot"+i)){sb.append("Chưa chụp\n");continue}
            val access=read("access"+i);sb.append(access.keys().asSequence().joinToString("; "){it+"="+access.optString(it)}).append("\n")
        }
        if((0..2).all{prefs.contains("snapshot"+it)}){
            val found=ProbeLogic.candidates(map(read("snapshot0")),map(read("snapshot1")),map(read("snapshot2")))
            sb.append("\nỨng viên đổi theo Tắt → Bật → Tắt: ").append(found.size).append("\n")
            found.forEach{sb.append(it.key).append(": ").append(it.off).append(" → ").append(it.on).append(" → ").append(it.off).append("\n")}
            sb.append(if(found.isEmpty())"Không tìm thấy ứng viên trong các bảng được phép đọc; chưa kết luận mọi backend đều bất khả thi." else "Chỉ là tương quan, chưa xác nhận khóa chính thức hoặc quyền ghi. Ứng dụng không sử dụng ứng viên để tự chỉnh.")
        }else sb.append("\nHoàn thành 3 lần chụp để đối chiếu.")
        report.text=sb.toString()
    }
    override fun onDestroy(){io.shutdown();super.onDestroy()}
}
