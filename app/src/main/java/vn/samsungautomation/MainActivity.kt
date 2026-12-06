package vn.samsungautomation

import android.app.Activity
import android.app.AlertDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.*
import android.view.View
import java.text.DateFormat
import java.util.Date

class MainActivity:Activity() {
    private lateinit var store:Store
    private lateinit var body:LinearLayout
    private var tab=0
    override fun onCreate(b:Bundle?) { super.onCreate(b); store=Store(this); render() }
    override fun onResume() { super.onResume(); if(::body.isInitialized)render() }
    private fun dp(n:Int)=(n*resources.displayMetrics.density).toInt()
    private fun text(t:String,size:Float=16f):TextView=TextView(this).apply { text=t; textSize=size; setPadding(0,dp(8),0,dp(8)) }
    private fun button(t:String,action:()->Unit)=Button(this).apply { text=t; isAllCaps=false; setOnClickListener { action() } }
    private fun render() {
        val root=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(dp(16),dp(16),dp(16),dp(8)) }
        root.addView(text("Samsung Automation",24f))
        val tabs=LinearLayout(this)
        listOf("Call settings","Lịch tự động","Lịch sử").forEachIndexed { index,name ->
            tabs.addView(button(name){tab=index;render()},LinearLayout.LayoutParams(0,dp(54),1f))
        }
        root.addView(tabs)
        val scroll=ScrollView(this)
        body=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL }
        scroll.addView(body); root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f)); setContentView(root)
        when(tab){0->settings();1->rules();else->history()}
    }
    private fun settings() {
        body.addView(text("Call settings",22f))
        val items=listOf("Block numbers","Bixby text call","Record calls","Call background","Caller information","Call alerts and ringtone","Answering and ending calls","Quick decline messages","Call display while using apps","Wi-Fi Calling","Voicemail")
        items.forEach { name ->
            if(name=="Record calls")body.addView(button("Record calls → Auto record calls"){tab=1;render()})
            else body.addView(text("$name  ·  Chưa hỗ trợ"))
        }
        body.addView(button("Cấp quyền Accessibility"){startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))})
        body.addView(text(if(RecordSettingsService.instance!=null)"Accessibility: đã kết nối" else "Accessibility: chưa kết nối"))
        body.addView(text("Mở Samsung Phone → Settings → Record calls để thử. Bản này không tự mở hoặc vượt qua màn hình khóa."))
    }
    private fun rules() {
        val old=store.rule()
        var h=old.hour; var m=old.minute
        body.addView(text("Record calls / Auto record calls",22f))
        val enabled=Switch(this).apply { text="Bật lịch tự động"; isChecked=old.enabled };body.addView(enabled)
        val desired=Switch(this).apply { text="Giá trị yêu cầu: tự động ghi âm"; isChecked=old.desired };body.addView(desired)
        val time=button(String.format("%02d:%02d",h,m)){}
        time.setOnClickListener { TimePickerDialog(this,{_,hour,minute->h=hour;m=minute;time.text=String.format("%02d:%02d",h,m)},h,m,true).show() }
        body.addView(text("Giờ thực hiện hằng ngày"));body.addView(time)
        val repeat=CheckBox(this).apply { text="Repeat"; isChecked=old.repeat };body.addView(repeat)
        val interval=EditText(this).apply { inputType=android.text.InputType.TYPE_CLASS_NUMBER; setText(old.repeatMinutes.toString()) }
        body.addView(text("Khoảng kiểm tra (1–1440 phút)"));body.addView(interval)
        val restore=CheckBox(this).apply { text="Tự khôi phục khi phát hiện sai khác"; isChecked=old.restore };body.addView(restore)
        body.addView(button("Lưu lịch") {
            val n=interval.text.toString().toIntOrNull()
            if(n==null || n !in 1..1440){interval.error="Nhập 1–1440";return@button}
            val r=Rule(enabled.isChecked,desired.isChecked,h,m,n,repeat.isChecked,restore.isChecked)
            store.save(r); Schedule.reset(this); Toast.makeText(this,"Đã lưu lịch",Toast.LENGTH_SHORT).show();render()
        })
        body.addView(text("Trạng thái: "+store.status()))
        if(store.lastCheck()>0)body.addView(text("Kiểm tra gần nhất: "+DateFormat.getDateTimeInstance().format(Date(store.lastCheck()))))
        body.addView(text("Lịch sử lưu khi sai khác hoặc lỗi. Android có thể trì hoãn lịch chạy. Chỉ kiểm tra được khi màn hình Record calls đang mở."))
        body.addView(button("Hướng dẫn kiểm thử") {
            AlertDialog.Builder(this).setTitle("Thử trên Samsung").setMessage("Bật lịch, chọn giá trị, đặt giờ cách hiện tại vài phút và lưu. Mở Phone → Settings → Record calls, giữ màn hình mở. Quan sát công tắc sau giờ hẹn và xem Lịch sử. Không bỏ qua thông báo xác nhận ghi âm.").setPositiveButton("OK",null).show()
        })
    }
    private fun history() {
        body.addView(text("Lịch sử thay đổi",22f))
        val data=store.history()
        if(data.length()==0)body.addView(text("Chưa có bản ghi"))
        fun value(o:org.json.JSONObject,key:String)=if(o.isNull(key))"Không đọc được" else if(o.optBoolean(key))"Bật" else "Tắt"
        for(i in 0 until data.length()) {
            val o=data.getJSONObject(i)
            body.addView(text(DateFormat.getDateTimeInstance().format(Date(o.optLong("time")))+"\nAuto record calls: "+value(o,"actual")+" → "+value(o,"desired")+"\n"+o.optString("result")))
        }
        body.addView(button("Xóa lịch sử"){AlertDialog.Builder(this).setMessage("Xóa lịch sử trên điện thoại?").setNegativeButton("Hủy",null).setPositiveButton("Xóa"){_,_->store.clearHistory();render()}.show()})
    }
}
