package vn.samsungautomation

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.*
import java.text.DateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class MainActivity:Activity(){
    private lateinit var store:Store
    private lateinit var body:LinearLayout
    private var tab=0
    private var historyFilter=0
    private val fileWorker=java.util.concurrent.Executors.newSingleThreadExecutor()
    private val accent=Color.rgb(35,100,187)
    private val ink=Color.rgb(25,33,46)
    private val muted=Color.rgb(86,94,108)
    private val dayNames=listOf("T2","T3","T4","T5","T6","T7","CN")
    override fun onCreate(b:Bundle?){super.onCreate(b);store=Store(this);store.migrateBackground();tab=b?.getInt("tab")?:0;render()}
    override fun onSaveInstanceState(b:Bundle){super.onSaveInstanceState(b);b.putInt("tab",tab)}
    override fun onResume(){
        super.onResume()
        if(::store.isInitialized){
            Schedule.evaluate(this)
            render()
            RecordMonitor.sync(this,"Mở ứng dụng",done={runOnUiThread{if(!isFinishing && !isDestroyed && tab==0)render()}})
        }
    }
    override fun onDestroy(){fileWorker.shutdown();super.onDestroy()}
    private fun dp(n:Int)=(n*resources.displayMetrics.density).toInt()
    private fun rounded(fill:Int,stroke:Int=fill)=GradientDrawable().apply{setColor(fill);cornerRadius=dp(14).toFloat();setStroke(dp(1),stroke)}
    private fun text(s:String,size:Float=16f,bold:Boolean=false,color:Int=ink)=TextView(this).apply{
        text=s;textSize=size;setTextColor(color);if(bold)setTypeface(typeface,Typeface.BOLD);setPadding(0,dp(5),0,dp(5))
    }
    private fun button(s:String,action:()->Unit)=Button(this).apply{text=s;isAllCaps=false;setOnClickListener{action()}}
    private fun col()=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
    private fun row()=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=android.view.Gravity.CENTER_VERTICAL}
    private fun card(parent:LinearLayout):LinearLayout=col().apply{
        background=rounded(Color.WHITE,Color.rgb(222,228,236));setPadding(dp(14),dp(10),dp(14),dp(10))
        parent.addView(this,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=dp(10)})
    }
    private fun section(s:String){body.addView(text(s,20f,true))}
    private fun small(parent:LinearLayout,s:String){parent.addView(text(s,13f,false,muted))}
    private fun time(r:Rule)=String.format(Locale.ROOT,"%02d:%02d",r.hour,r.minute)
    private fun days(r:Rule)=if(r.days==127)"Hằng ngày" else dayNames.filterIndexed{i,_->r.days and (1 shl i)!=0}.joinToString(", ")
    private fun duration(r:Rule)=if(!r.repeat)"Không Repeat" else if(r.repeatMinutes%60==0)"Mỗi ${r.repeatMinutes/60} giờ" else "Mỗi ${r.repeatMinutes} phút"
    private fun format(ms:Long)=DateFormat.getDateTimeInstance(DateFormat.SHORT,DateFormat.MEDIUM).format(Date(ms))
    private fun open(i:Intent){try{startActivity(i)}catch(_:Exception){Toast.makeText(this,"Thiết bị không hỗ trợ mở trực tiếp",Toast.LENGTH_LONG).show()}}
    private fun render(){
        val root=col().apply{setBackgroundColor(Color.rgb(245,247,250));setPadding(dp(16),dp(10),dp(16),dp(8))}
        root.addView(text("Samsung Automation",24f,true))
        small(root,"Call settings · Background · 0.3-alpha3")
        val nav=row()
        listOf("Call settings","Lịch tự động","Lịch sử").forEachIndexed{i,name->
            val b=button(name){tab=i;render()}
            b.setTextColor(if(tab==i)Color.WHITE else ink)
            b.background=rounded(if(tab==i)accent else Color.rgb(230,234,241))
            nav.addView(b,LinearLayout.LayoutParams(0,dp(52),1f).apply{marginEnd=dp(4)})
        }
        root.addView(nav)
        val scroll=ScrollView(this).apply{isFillViewport=true}
        body=col().apply{setPadding(0,dp(10),0,dp(10))}
        scroll.addView(body);root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f));setContentView(root)
        when(tab){0->settings();1->schedules();else->history()}
    }
    private fun settings(){
        section("Record calls")
        val primary=card(body)
        primary.addView(text("Auto record calls",19f,true))
        val enabled=store.rules().count{it.enabled}
        small(primary,"$enabled lịch đã bật · ${if(store.paused)"Lịch tạm dừng" else "Lịch chỉ kiểm tra"}")
        primary.addView(button("Quản lý lịch ghi âm tự động"){tab=1;render()})
        primary.addView(button("Chẩn đoán chỉ đọc"){open(Intent(this,ProbeActivity::class.java))})
        small(primary,"Chỉ đọc công tắc ghi âm có sẵn. Không truy cập tệp hoặc nội dung cuộc gọi.")
        section("Giám sát thay đổi")
        val monitor=card(body)
        val config=store.monitorConfig()
        val current=store.monitorCurrent()
        monitor.addView(text("Trạng thái: "+when(current){true->"Bật";false->"Tắt";null->"Chưa xác định"},21f,true,
            when(current){true->Color.rgb(24,113,75);false->ink;null->muted}))
        small(monitor,store.monitorStatus())
        if(store.monitorLastCheck()>0)small(monitor,"Kiểm tra gần nhất: "+format(store.monitorLastCheck()))
        val watch=Switch(this).apply{text="Giám sát định kỳ trong nền";isChecked=config.enabled;isEnabled=BackendRegistry.recordCalls(this@MainActivity).health().canRead || config.enabled}
        monitor.addView(watch)
        watch.setOnCheckedChangeListener{_,v->store.configureMonitor(v,config.minutes);refreshMonitor(true)}
        val intervalLabel=if(config.minutes%60==0)"${config.minutes/60} giờ" else "${config.minutes} phút"
        monitor.addView(button("Repeat: "+intervalLabel){editMonitorInterval()})
        if(config.enabled && store.monitorNextWall()>0)small(monitor,"Lần kiểm tra dự kiến: "+format(store.monitorNextWall()))
        monitor.addView(button("Kiểm tra ngay"){refreshMonitor(false)})
        small(monitor,"Chỉ ghi lịch sử khi giá trị đổi hoặc phát sinh lỗi mới. Không tự bật/tắt. ContentObserver nhận thay đổi khi tiến trình còn hoạt động; Repeat bù khi hệ thống cho phép.")
        section("Quyền và chẩn đoán")
        val permissions=card(body)
        val health=BackendRegistry.recordCalls(this@MainActivity).health()
        permissions.addView(text("Backend: "+health.message,16f,true))
        small(permissions,"Đọc: "+if(health.canRead)"Có" else "Chưa xác minh")
        small(permissions,"Chỉnh: "+if(health.canWrite)"Có" else "Bị khóa – đang chờ kết quả ADB")
        small(permissions,"Không sử dụng Accessibility; không tự mở Phone, không đánh thức màn hình.")
        permissions.addView(text(if(Schedule.exact(this))"Hẹn giờ: Đã cấp quyền chính xác" else "Hẹn giờ: Chưa cấp quyền chính xác"))
        if(Build.VERSION.SDK_INT>=31 && !Schedule.exact(this))permissions.addView(button("Cho phép hẹn giờ chính xác"){open(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,Uri.parse("package:"+packageName)))})
        if(Build.VERSION.SDK_INT>=33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)
            permissions.addView(button("Cho phép thông báo kết quả"){requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS),12)})
        permissions.addView(button("Cài đặt tối ưu pin"){open(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))})
        small(permissions,"Android có thể trì hoãn Repeat khi Doze/tiết kiệm pin. Không cần Shizuku, WRITE_SETTINGS hoặc Accessibility để giám sát bản này.")
        section("Các mục Call settings khác")
        val other=card(body)
        val names=listOf("Block numbers","Bixby text call","Call background","Caller information","Call alerts and ringtone","Answering and ending calls","Quick decline messages","Call display while using apps","Wi-Fi Calling","Voicemail")
        names.forEach{other.addView(text(it+" · Chưa triển khai",15f,false,muted))}
    }
    private fun refreshMonitor(reset:Boolean){
        RecordMonitor.sync(this,if(reset)"Đổi cấu hình" else "Kiểm tra ngay",reset=reset,done={runOnUiThread{if(!isFinishing && !isDestroyed)render()}})
    }
    private fun editMonitorInterval(){
        val cfg=store.monitorConfig()
        val amount=EditText(this).apply{inputType=android.text.InputType.TYPE_CLASS_NUMBER;setText(cfg.minutes.toString())}
        val dialog=AlertDialog.Builder(this).setTitle("Repeat giám sát (1–1440 phút)").setView(amount)
            .setNegativeButton("Hủy",null).setPositiveButton("Lưu",null).create()
        dialog.setOnShowListener{
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener{
                val n=amount.text.toString().toIntOrNull()
                if(n==null || n !in 1..1440){amount.error="Nhập 1–1440 phút";return@setOnClickListener}
                store.configureMonitor(cfg.enabled,n);dialog.dismiss();refreshMonitor(true)
            }
        }
        dialog.show()
    }
    private fun schedules(){
        section("Lịch tự động")
        val status=card(body)
        val pause=Switch(this).apply{text="Tạm dừng toàn bộ lịch";isChecked=store.paused;isEnabled=BackendRegistry.recordCalls(this@MainActivity).health().canRead || !store.paused}
        status.addView(pause)
        pause.setOnCheckedChangeListener{_,v->store.paused=v;if(v)Schedule.cancel(this)else Schedule.evaluate(this,true);render()}
        val p=Schedule.current(this)
        status.addView(text("Trạng thái: "+store.status(),16f,true))
        small(status,"Chế độ chỉ đọc: lịch so sánh giá trị thực tế với mục tiêu, không điều chỉnh công tắc.")
        if(!BackendRegistry.recordCalls(this@MainActivity).health().canRead)small(status,"Các lịch được giữ nguyên. Chưa chạy tự động vì chưa xác minh quyền đọc/ghi Auto record calls.")
        p.active?.let{small(status,"Lịch đang duy trì: "+time(it.rule)+" · "+if(it.rule.desired)"Bật" else "Tắt")}
        small(status,if(!BackendRegistry.recordCalls(this@MainActivity).health().canRead)"Chưa có lần chạy tự động: chờ xác minh backend" else if(store.paused)"Lịch đang tạm dừng" else if(p.due)"Có lượt kiểm tra đến hạn" else p.wakeAt?.let{"Lần kiểm tra/hẹn tiếp theo: "+format(it)}?:"Chưa có lịch")
        if(store.lastCheck()>0)small(status,"Kiểm tra gần nhất: "+format(store.lastCheck()))
        status.addView(button("Làm mới"){Schedule.evaluate(this,true);render()})
        body.addView(button("+ Thêm lịch kiểm tra"){edit(null)})
        if(store.rules().isEmpty())small(body,"Chưa có lịch. Thêm giờ kiểm tra trạng thái mong muốn, chọn ngày và Repeat.")
        store.rules().forEach{r->
            val c=card(body)
            c.addView(text(time(r)+"  •  "+if(r.desired)"Bật tự động ghi âm" else "Tắt tự động ghi âm",19f,true))
            small(c,days(r)+" · "+duration(r))
            if(r.repeat)small(c,"Chỉ kiểm tra sai khác · chưa hỗ trợ tự khôi phục")
            val toggle=Switch(this).apply{text=if(r.enabled)"Đang bật" else "Đang tắt";isChecked=r.enabled}
            c.addView(toggle)
            toggle.setOnCheckedChangeListener{_,v->
                val replacement=r.copy(enabled=v,createdAt=System.currentTimeMillis())
                if(v && store.rules().any{it.overlaps(replacement)}){Toast.makeText(this,"Trùng giờ và ngày của lịch khác",Toast.LENGTH_LONG).show();render()}
                else save(replacement)
            }
            val actions=row()
            actions.addView(button("Sửa"){edit(r)},LinearLayout.LayoutParams(0,dp(48),1f))
            actions.addView(button("Kiểm tra"){Schedule.manual(this,r,false){runOnUiThread{if(!isFinishing && !isDestroyed)render()}}},LinearLayout.LayoutParams(0,dp(48),1f))
            c.addView(actions)
            c.addView(button("Xóa lịch"){AlertDialog.Builder(this).setMessage("Xóa lịch "+time(r)+"?").setNegativeButton("Hủy",null).setPositiveButton("Xóa"){_,_->store.saveRules(store.rules().filter{it.id!=r.id});Schedule.evaluate(this);render()}.show()})
        }
        small(body,"Lịch có giờ gần nhất đã đến sẽ được ưu tiên. Khi lịch tiếp theo đến hạn, Repeat của lịch trước kết thúc. Lịch mới bắt đầu từ lần hẹn kế tiếp. Bản này không ghi cài đặt.")
        body.addView(button("Sao lưu lịch hẹn (JSON)"){createFile("application/json","samsung-automation-rules.json",41)})
        body.addView(button("Khôi phục lịch hẹn từ JSON"){openBackup()})
    }
    private fun save(r:Rule){
        store.saveRules(store.rules().filter{it.id!=r.id}+r)
        Schedule.evaluate(this);render()
    }
    private fun edit(existing:Rule?){
        val old=existing?:Rule(UUID.randomUUID().toString())
        var hour=old.hour;var minute=old.minute
        val wrap=ScrollView(this);val form=col().apply{setPadding(dp(20),dp(8),dp(20),dp(8))};wrap.addView(form)
        val enabled=Switch(this).apply{text="Bật lịch";isChecked=old.enabled};form.addView(enabled)
        val desired=Switch(this).apply{text="Auto record calls: Bật";isChecked=old.desired}
        desired.text=if(old.desired)"Auto record calls: Bật" else "Auto record calls: Tắt"
        desired.setOnCheckedChangeListener{_,v->desired.text=if(v)"Auto record calls: Bật" else "Auto record calls: Tắt"}
        form.addView(desired)
        form.addView(text("Thời gian thực hiện",15f,true))
        val clock=button(time(old)){}
        clock.setOnClickListener{TimePickerDialog(this,{_,h,m->hour=h;minute=m;clock.text=String.format(Locale.ROOT,"%02d:%02d",h,m)},hour,minute,true).show()}
        form.addView(clock);form.addView(text("Ngày trong tuần",15f,true))
        val checks=dayNames.mapIndexed{i,n->CheckBox(this).apply{text=n;isChecked=old.days and (1 shl i)!=0}}
        val dayRow1=row();val dayRow2=row()
        checks.forEachIndexed{i,c->(if(i<4)dayRow1 else dayRow2).addView(c,LinearLayout.LayoutParams(0,-2,1f))}
        form.addView(dayRow1);form.addView(dayRow2)
        val repeat=CheckBox(this).apply{text="Repeat – kiểm tra định kỳ";isChecked=old.repeat};form.addView(repeat)
        val repeatBox=col();form.addView(repeatBox)
        val timeRow=row()
        val hours=old.repeatMinutes%60==0
        val amount=EditText(this).apply{inputType=android.text.InputType.TYPE_CLASS_NUMBER;setText((if(hours)old.repeatMinutes/60 else old.repeatMinutes).toString());hint="Khoảng lặp"}
        val unit=Spinner(this).apply{adapter=ArrayAdapter(this@MainActivity,android.R.layout.simple_spinner_dropdown_item,listOf("Phút","Giờ"));setSelection(if(hours)1 else 0)}
        timeRow.addView(amount,LinearLayout.LayoutParams(0,-2,1f));timeRow.addView(unit,LinearLayout.LayoutParams(0,-2,1f));repeatBox.addView(timeRow)
        val restore=CheckBox(this).apply{text="Tự chỉnh lại (chưa hỗ trợ)";isChecked=old.restore;isEnabled=false};repeatBox.addView(restore)
        repeatBox.visibility=if(repeat.isChecked)View.VISIBLE else View.GONE
        repeat.setOnCheckedChangeListener{_,v->repeatBox.visibility=if(v)View.VISIBLE else View.GONE}
        small(form,"Cả lần hẹn đầu tiên và Repeat chỉ đọc/so sánh. Tùy chọn tự chỉnh vẫn được lưu cho phiên bản sau nhưng không thực thi.")
        val dialog=AlertDialog.Builder(this).setTitle(if(existing==null)"Thêm lịch" else "Sửa lịch").setView(wrap).setNegativeButton("Hủy",null).setPositiveButton("Lưu",null).create()
        dialog.setOnShowListener{
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener{
                val days=checks.mapIndexed{i,c->if(c.isChecked)1 shl i else 0}.sum()
                if(days==0){Toast.makeText(this,"Chọn ít nhất một ngày",Toast.LENGTH_SHORT).show();return@setOnClickListener}
                val raw=amount.text.toString().toLongOrNull()?:0
                val mins=if(!repeat.isChecked)old.repeatMinutes.toLong() else if(unit.selectedItemPosition==1 && raw in 1..24)raw*60 else if(unit.selectedItemPosition==0)raw else 0
                if(mins !in 1..1440){amount.error="1–1440 phút hoặc 1–24 giờ";return@setOnClickListener}
                val rule=Rule(old.id,enabled.isChecked,desired.isChecked,hour,minute,days,mins.toInt(),repeat.isChecked,restore.isChecked,System.currentTimeMillis())
                if(store.rules().any{it.overlaps(rule)}){Toast.makeText(this,"Không thể lưu: trùng ngày và giờ với lịch khác",Toast.LENGTH_LONG).show();return@setOnClickListener}
                dialog.dismiss()
                save(rule)
            }
        }
        dialog.show()
    }
    private fun history(){
        section("Lịch sử thay đổi")
        val all=store.history()
        val filter=Spinner(this).apply{adapter=ArrayAdapter(this@MainActivity,android.R.layout.simple_spinner_dropdown_item,listOf("Tất cả","Thay đổi","Lỗi / Chưa thực hiện"));setSelection(historyFilter)}
        body.addView(filter)
        filter.onItemSelectedListener=object:android.widget.AdapterView.OnItemSelectedListener{
            override fun onItemSelected(parent:android.widget.AdapterView<*>?,view:View?,position:Int,id:Long){if(historyFilter!=position){historyFilter=position;render()}}
            override fun onNothingSelected(parent:android.widget.AdapterView<*>?){}
        }
        fun value(o:org.json.JSONObject,key:String)=if(!o.has(key)||o.isNull(key))"Chưa xác định" else if(o.optBoolean(key))"Bật" else "Tắt"
        var visible=0
        for(i in 0 until all.length()){
            val o=all.getJSONObject(i)
            val error=o.optBoolean("error",o.isNull("actual"))
            if(historyFilter==1 && error || historyFilter==2 && !error)continue
            visible++
            val c=card(body)
            c.addView(text(format(o.optLong("time")),14f,true))
            c.addView(text("Auto record calls",16f,true))
            if(o.optString("kind")=="monitor"){
                c.addView(text("Giám sát: "+value(o,"actual")+" → "+value(o,"after")))
            }else{
                c.addView(text("Thực tế: "+value(o,"actual")+"  •  Yêu cầu: "+value(o,"desired")))
                c.addView(text("Sau kiểm tra: "+value(o,"after"),14f))
            }
            c.addView(text(o.optString("result"),14f,true,if(error)Color.rgb(156,49,45)else Color.rgb(24,113,75)))
            val count=o.optInt("count",1)
            small(c,o.optString("source","Lịch hẹn")+" · "+o.optString("backend","Phiên bản cũ")+(if(count>1)" · Lặp $count lần · Từ "+format(o.optLong("firstTime")) else ""))
        }
        if(visible==0)small(body,"Chưa có bản ghi phù hợp")
        small(body,"Lưu tối đa 500 bản ghi trên thiết bị. Thời gian là lúc phát hiện/kiểm tra, không phải lúc người khác thực sự chỉnh. Không xác định người đã chỉnh.")
        body.addView(button("Làm mới lịch sử"){render()})
        body.addView(button("Xuất toàn bộ lịch sử CSV"){createFile("text/csv","samsung-automation-history.csv",42)})
        body.addView(button("Xóa lịch sử"){AlertDialog.Builder(this).setMessage("Xóa toàn bộ lịch sử lưu trên máy?").setNegativeButton("Hủy",null).setPositiveButton("Xóa"){_,_->store.clearHistory();render()}.show()})
    }
    private fun createFile(mime:String,name:String,request:Int){
        try{startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(mime).putExtra(Intent.EXTRA_TITLE,name),request)}
        catch(_:Exception){Toast.makeText(this,"Không mở được trình chọn tệp",Toast.LENGTH_LONG).show()}
    }
    private fun openBackup(){
        try{startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("application/json"),43)}
        catch(_:Exception){Toast.makeText(this,"Không mở được trình chọn tệp",Toast.LENGTH_LONG).show()}
    }
    private fun toast(s:String){runOnUiThread{if(!isFinishing && !isDestroyed)Toast.makeText(this,s,Toast.LENGTH_LONG).show()}}
    @Deprecated("Legacy Activity result for standalone Android UI")
    override fun onActivityResult(requestCode:Int,resultCode:Int,data:Intent?){
        super.onActivityResult(requestCode,resultCode,data)
        if(resultCode!=RESULT_OK || requestCode !in 41..43)return
        val uri=data?.data?:return
        fileWorker.execute{
            try{
                if(requestCode==43){
                    val bytes=contentResolver.openInputStream(uri)?.use{input->
                        val out=java.io.ByteArrayOutputStream();val buffer=ByteArray(4096)
                        while(true){
                            val n=input.read(buffer);if(n<0)break;if(n==0)continue
                            require(out.size()+n<=BackupCodec.MAX_BYTES);out.write(buffer,0,n)
                        }
                        out.toByteArray()
                    }?:error("No input")
                    val rules=BackupCodec.decode(bytes.toString(Charsets.UTF_8))
                    runOnUiThread{
                        if(!isFinishing && !isDestroyed)AlertDialog.Builder(this).setTitle("Khôi phục ${rules.size} lịch?")
                            .setMessage("Thay thế danh sách lịch hiện tại. Lịch được tạm dừng sau khôi phục; lịch sử vẫn giữ nguyên.")
                            .setNegativeButton("Hủy",null).setPositiveButton("Khôi phục"){_,_->store.restoreRules(rules);Schedule.cancel(this);render()}.show()
                    }
                }else{
                    val content=if(requestCode==41)store.backupJson() else BackupCodec.historyCsv(store.history())
                    contentResolver.openOutputStream(uri,"wt")?.use{it.write(content.toByteArray(Charsets.UTF_8))}?:error("No output")
                    toast("Đã lưu tệp")
                }
            }catch(_:Exception){toast("Không thể xử lý tệp; kiểm tra định dạng, kích thước và quyền truy cập")}
        }
    }

}
