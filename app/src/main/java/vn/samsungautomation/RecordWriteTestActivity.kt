package vn.samsungautomation

import android.app.Activity
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.Executors

/**
 * Manual, foreground diagnostic only. Never reachable from scheduled execution.
 * Exactly one existing, allowlisted Settings.System key; no arbitrary shell or key writes.
 */
class RecordWriteTestActivity:Activity(){
    private val worker=Executors.newSingleThreadExecutor()
    private val prefs by lazy{getSharedPreferences("record_write_test",MODE_PRIVATE)}
    private lateinit var report:TextView
    private lateinit var permission:Button
    private lateinit var on:Button
    private lateinit var off:Button
    private lateinit var yes:Button
    private lateinit var no:Button
    private var busy=false
    private fun dp(n:Int)=(n*resources.displayMetrics.density).toInt()
    @Suppress("DEPRECATION")
    private fun version(p:String)=try{packageManager.getPackageInfo(p,0).versionName.orEmpty()}catch(_:Exception){""}
    private fun supported()=RecordWriteGate.supported(Build.MANUFACTURER,Build.MODEL,Build.VERSION.SDK_INT,version("com.samsung.android.dialer"),version("com.samsung.android.app.telephonyui"))
    private fun raw():String?=try{Settings.System.getString(contentResolver,RecordWriteGate.KEY)}catch(_:Exception){null}
    private fun idle()=try{getSystemService(AudioManager::class.java).mode==AudioManager.MODE_NORMAL}catch(_:Exception){false}
    private fun state(v:String?)=when(v){"0"->"0 (Tắt)";"1"->"1 (Bật)";else->"Không đọc được / ngoài phạm vi"}
    private fun permissionGranted()=Settings.System.canWrite(this)
    private fun log():JSONArray=try{JSONArray(prefs.getString("log","[]"))}catch(_:Exception){JSONArray()}
    private fun last()=log().let{it.optJSONObject(it.length()-1)}
    private fun saveLog(item:JSONObject){
        val old=log();val next=JSONArray()
        for(i in maxOf(0,old.length()-19) until old.length())next.put(old.getJSONObject(i))
        next.put(item);prefs.edit().putString("log",next.toString()).apply()
    }
    private fun confirmUI(match:Boolean){
        if(busy)return
        val logs=log();val item=logs.optJSONObject(logs.length()-1)?:return
        if(!item.optBoolean("providerVerified") || item.has("ui"))return
        val desired=item.optString("desired")
        if(match && raw()!=desired){
            Toast.makeText(this,"Giá trị đọc lại không còn khớp; kiểm tra lại trước khi xác nhận",Toast.LENGTH_LONG).show();return
        }
        item.put("ui",if(match)"Khớp giao diện Samsung (người dùng xác nhận)" else "Không khớp giao diện Samsung")
        prefs.edit().putString("log",logs.toString()).apply();refresh()
    }
    private fun label(s:String,size:Float=15f)=TextView(this).apply{text=s;textSize=size;setPadding(0,dp(6),0,dp(6))}
    private fun action(s:String,click:()->Unit)=Button(this).apply{text=s;isAllCaps=false;setOnClickListener{click()}}
    override fun onCreate(b:Bundle?){
        super.onCreate(b)
        val scroll=ScrollView(this)
        val body=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(18),dp(16),dp(18),dp(16))}
        scroll.addView(body);setContentView(scroll)
        body.addView(label("Thử ghi Auto record calls",23f))
        body.addView(label("Bản kiểm tra thủ công 0.3-alpha2. Chỉ chỉnh khóa đã phát hiện, không tự mở Phone và chưa bật lịch. Không thay đổi cài đặt khi đang gọi. Chỉ thử bật nếu đã chấp nhận điều khoản của Samsung và có quyền ghi âm, thông báo/đồng ý khi cần."))
        permission=action("1. Cấp quyền sửa đổi cài đặt hệ thống"){
            try{startActivity(Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS,Uri.parse("package:"+packageName)))}
            catch(_:Exception){Toast.makeText(this,"Thiết bị không mở được trang cấp quyền",Toast.LENGTH_LONG).show()}
        }
        body.addView(permission)
        body.addView(label("2. Thử Bật hoặc Tắt (chọn giá trị khác trạng thái hiện tại)."))
        on=action("Thử BẬT (1)"){request(true)}
        off=action("Thử TẮT (0)"){request(false)}
        body.addView(on);body.addView(off)
        body.addView(label("3. Sau khi app báo đọc lại đúng, tự vào Samsung Phone → Settings → Record calls → Auto record calls để xem công tắc, KHÔNG chỉnh công tắc ở Phone. Quay lại app và xác nhận. Thử cả hai chiều rồi trả về trạng thái ban đầu."))
        yes=action("Đã xem: công tắc KHỚP"){confirmUI(true)}
        no=action("Đã xem: công tắc KHÔNG KHỚP"){confirmUI(false)}
        body.addView(yes);body.addView(no)
        report=label("",14f).apply{setTextIsSelectable(true)}
        body.addView(report)
        body.addView(action("Sao chép báo cáo thử ghi"){if(!busy){
            getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("Samsung Automation write test",report.text))
            Toast.makeText(this,"Đã sao chép",Toast.LENGTH_SHORT).show()
        }})
        body.addView(action("Xóa báo cáo"){if(!busy){prefs.edit().clear().apply();refresh()}})
        refresh()
    }
    override fun onResume(){super.onResume();if(::report.isInitialized && !busy)refresh()}
    private fun refresh(){
        val modelOK=supported();val allowed=permissionGranted();val value=raw()
        permission.isEnabled=!busy && modelOK && !allowed
        val pending=last()?.let{it.optBoolean("providerVerified") && !it.has("ui")}==true
        on.isEnabled=!busy && !pending && modelOK && allowed && value=="0"
        off.isEnabled=!busy && !pending && modelOK && allowed && value=="1"
        yes.isEnabled=!busy && pending;no.isEnabled=!busy && pending
        val sb=StringBuilder("Samsung Automation 0.3-alpha2 · thử ghi thủ công\n")
        sb.append("Model: ").append(Build.MODEL).append("\nAndroid: ").append(Build.VERSION.RELEASE)
            .append("\nSamsung Phone: ").append(version("com.samsung.android.dialer"))
            .append("\nTelephony UI: ").append(version("com.samsung.android.app.telephonyui"))
            .append("\nModel/phiên bản phù hợp: ").append(modelOK)
            .append("\nWRITE_SETTINGS: ").append(allowed)
            .append("\nKhóa: system:").append(RecordWriteGate.KEY)
            .append("\nGiá trị hiện tại: ").append(state(value)).append("\n")
        val history=log()
        for(i in 0 until history.length()){
            val item=history.getJSONObject(i)
            sb.append("\nLần ").append(i+1).append(": ").append(item.optString("before"))
                .append(" → ").append(item.optString("desired"))
                .append("\nKết quả: ").append(item.optString("outcome"))
                .append("\nĐọc lại: ").append(item.optString("after","Không xác định"))
                .append("\nGiao diện: ").append(item.optString("ui","Chưa xác nhận")).append("\n")
        }
        if(history.length()==0)sb.append("\nChưa thử ghi.")
        if(pending)sb.append("\nCần xác nhận công tắc Samsung trước lần thử tiếp theo.")
        report.text=sb.toString()
    }
    private fun request(desired:Boolean){
        if(busy)return
        val error=RecordWriteGate.reject(supported(),permissionGranted(),RecordWriteGate.parse(raw()),desired,idle())
        if(error!=null){Toast.makeText(this,error,Toast.LENGTH_LONG).show();refresh();return}
        AlertDialog.Builder(this).setTitle(if(desired)"Thử bật ghi âm tự động?" else "Thử tắt ghi âm tự động?")
            .setMessage(if(desired)"Bạn xác nhận đã bật tính năng này thủ công trước đây, đã chấp nhận điều khoản của Samsung và sẽ thông báo/xin đồng ý ghi âm khi cần. Ứng dụng chỉ thử ghi một lần; sau đó hãy đối chiếu công tắc Samsung." else "Ứng dụng chỉ thử ghi một lần; sau đó hãy đối chiếu công tắc Samsung. Không làm khi đang có cuộc gọi.")
            .setNegativeButton("Hủy",null).setPositiveButton("Thử ghi"){_,_->execute(desired)}.show()
    }
    private fun execute(desired:Boolean){
        if(busy)return
        busy=true;refresh();report.text="Đang thử ghi và đọc lại..."
        worker.execute{
            val before=raw()
            val target=if(desired)"1" else "0"
            val entry=JSONObject().put("before",before?:"Không đọc được").put("desired",target)
            val rejection=RecordWriteGate.reject(supported(),permissionGranted(),RecordWriteGate.parse(before),desired,idle())
            var accepted=false
            var outcome=rejection?:""
            if(rejection==null){
                try{
                    accepted=Settings.System.putInt(contentResolver,RecordWriteGate.KEY,if(desired)1 else 0)
                    outcome=if(accepted)"Provider chấp nhận lệnh ghi" else "Provider trả về false"
                }catch(_:SecurityException){outcome="SecurityException: Samsung/Android từ chối quyền ghi"}
                catch(_:IllegalArgumentException){outcome="IllegalArgumentException: khóa riêng không được phép ghi"}
                catch(e:Exception){outcome="Lỗi ghi: "+e.javaClass.simpleName}
            }
            val after=raw()
            if(accepted && after!=target)outcome+="; đọc lại không khớp"
            if(accepted && after==target)outcome+="; đọc lại khớp, cần đối chiếu UI Samsung"
            entry.put("after",after?:"Không đọc được").put("outcome",outcome)
                .put("providerVerified",accepted && after==target)
            saveLog(entry)
            runOnUiThread{if(!isDestroyed){busy=false;refresh()}}
        }
    }
    override fun onDestroy(){worker.shutdown();super.onDestroy()}
}
