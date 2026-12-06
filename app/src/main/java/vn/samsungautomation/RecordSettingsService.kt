package vn.samsungautomation

import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.telecom.TelecomManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import java.util.Locale

class RecordSettingsService:AccessibilityService(){
    companion object {
        var instance:RecordSettingsService?=null
            private set
        private val packages=listOf("com.samsung.android.app.telephonyui","com.samsung.android.dialer","com.android.phone")
        private val callPage=setOf("call settings","cài đặt cuộc gọi")
        private val recordPage=setOf("record calls","ghi âm cuộc gọi")
        private val autoPage=setOf("auto record calls","tự động ghi âm cuộc gọi")
        private val blocked=setOf("confirm","agree","accept","terms and conditions","xác nhận","đồng ý","chấp nhận","điều khoản và điều kiện")
    }
    private val handler=Handler(Looper.getMainLooper())
    private var busy=false
    private var registered=false
    private var lastReady=0L
    private val ready=Runnable {
        if(!busy && Store(this).state().deferred && safe()) {
            val current=screen()
            if(current!=null && current.any{matches(it,callPage)||matches(it,recordPage)||matches(it,autoPage)} && !blockedScreen(current)){
                lastReady=android.os.SystemClock.elapsedRealtime()
                Schedule.evaluate(this,true)
            }
        }
    }
    private var callback:((CheckResult)->Unit)?=null
    private val unlocked=object:BroadcastReceiver(){
        override fun onReceive(c:Context,i:Intent){if(i.action==Intent.ACTION_USER_PRESENT)Schedule.evaluate(c,true)}
    }
    override fun onServiceConnected(){
        super.onServiceConnected();instance=this
        if(!registered){
            if(Build.VERSION.SDK_INT>=33)registerReceiver(unlocked,IntentFilter(Intent.ACTION_USER_PRESENT),Context.RECEIVER_NOT_EXPORTED)
            else @Suppress("UnspecifiedRegisterReceiverFlag") registerReceiver(unlocked,IntentFilter(Intent.ACTION_USER_PRESENT))
            registered=true
        }
        handler.post{Schedule.evaluate(this,true)}
    }
    override fun onDestroy(){
        if(instance===this)instance=null
        if(registered){unregisterReceiver(unlocked);registered=false}
        handler.removeCallbacksAndMessages(null)
        finish(CheckResult(null,null,"Accessibility đã ngắt",deferred=true))
        super.onDestroy()
    }
    override fun onAccessibilityEvent(e:AccessibilityEvent?){
        if(busy || e?.packageName?.toString() !in packages || !Store(this).state().deferred)return
        if(android.os.SystemClock.elapsedRealtime()-lastReady<10000)return
        handler.removeCallbacks(ready);handler.postDelayed(ready,650)
    }
    override fun onInterrupt(){handler.removeCallbacksAndMessages(null);finish(CheckResult(null,null,"Accessibility bị gián đoạn",deferred=true))}
    private fun finish(result:CheckResult){busy=false;val f=callback;callback=null;f?.invoke(result)}
    private fun nodes(root:AccessibilityNodeInfo):List<AccessibilityNodeInfo>{
        val list=ArrayList<AccessibilityNodeInfo>()
        fun visit(n:AccessibilityNodeInfo,depth:Int){
            if(depth>26 || list.size>=600)return
            list.add(n)
            for(i in 0 until n.childCount)n.getChild(i)?.let{visit(it,depth+1)}
        }
        visit(root,0);return list
    }
    private fun norm(s:CharSequence?)=s?.toString()?.trim()?.lowercase(Locale.ROOT).orEmpty()
    private fun matches(n:AccessibilityNodeInfo,labels:Set<String>)=n.isVisibleToUser && (norm(n.text) in labels || norm(n.contentDescription) in labels)
    private fun isSwitch(n:AccessibilityNodeInfo):Boolean {
        val c=n.className?.toString().orEmpty()
        return n.isCheckable && n.isEnabled && n.isVisibleToUser && (c.endsWith("Switch") || c.endsWith("SwitchCompat") || c.endsWith("SwitchMaterial"))
    }
    private fun safe():Boolean = getSystemService(PowerManager::class.java).isInteractive &&
        !getSystemService(KeyguardManager::class.java).isKeyguardLocked &&
        getSystemService(AudioManager::class.java).mode==AudioManager.MODE_NORMAL
    private fun screen():List<AccessibilityNodeInfo>? {
        val root=rootInActiveWindow?:return null
        if(root.packageName?.toString() !in packages)return null
        return nodes(root)
    }
    private fun blockedScreen(all:List<AccessibilityNodeInfo>)=all.any{matches(it,blocked) || it.className?.toString()?.contains("Dialog")==true}
    private fun toggle(all:List<AccessibilityNodeInfo>):AccessibilityNodeInfo? {
        val titles=all.filter{matches(it,autoPage)}
        if(titles.isEmpty() || blockedScreen(all))return null
        val found=mutableListOf<AccessibilityNodeInfo>()
        for(label in titles){
            var n:AccessibilityNodeInfo?=label
            for(depth in 0..3){
                val current=n?:break
                val sub=nodes(current)
                val switches=sub.filter(::isSwitch)
                // Do not climb through a list containing other settings: a nearby
                // notification switch must never be mistaken for Auto record calls.
                val texts=sub.filter{it.isVisibleToUser}.map{norm(it.text)}.filter{it.isNotBlank()}
                if(switches.size>1 || !RecordSelector.safeRow(texts))break
                if(switches.size==1){
                    if(switches.single() !in found)found.add(switches.single())
                    break
                }
                n=current.parent
            }
        }
        if(found.size==1)return found.single()
        // Samsung may render the detail page's switch separately from its title.
        // Require a known recording-mode label, an explicit on/off state and no
        // other settings, not just the presence of one arbitrary switch.
        if(found.isEmpty()){
            val switches=all.filter(::isSwitch)
            val texts=all.filter{it.isVisibleToUser}.map{norm(it.text)}.filter{it.isNotBlank()}
            if(switches.size==1 && RecordSelector.safeDetail(texts))return switches.single()
        }
        return null
    }
    private fun clickRow(all:List<AccessibilityNodeInfo>,labels:Set<String>):Boolean{
        val rows=all.filter{matches(it,labels)}
        if(rows.size!=1)return false
        var n:AccessibilityNodeInfo?=rows.single()
        repeat(3){
            val current=n?:return false
            if(current.isVisibleToUser && current.isEnabled && current.isClickable && nodes(current).count{matches(it,labels)}==1)
                return current.performAction(AccessibilityNodeInfo.ACTION_CLICK)
            n=current.parent
        }
        return false
    }
    private fun hasDialerTabs(all:List<AccessibilityNodeInfo>):Boolean{
        val keys=setOf("keypad","bàn phím")
        val recents=setOf("recents","gần đây")
        val contacts=setOf("contacts","danh bạ")
        return listOf(keys,recents,contacts).count{labels->all.any{matches(it,labels)}}>=2
    }
    private fun openDialer():Boolean {
        val i=Intent(Intent.ACTION_DIAL).setPackage("com.samsung.android.dialer").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try { startActivity(i);true } catch(_:Exception){false}
    }
    private fun openCallSettings():Boolean{
        for(p in packages){
            val intent=Intent(TelecomManager.ACTION_SHOW_CALL_SETTINGS).setPackage(p).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try{startActivity(intent);return true}catch(_:Exception){}
        }
        return false
    }
    fun check(rule:Rule,apply:Boolean,allowOpen:Boolean,valid:()->Boolean,done:(CheckResult)->Unit){
        if(busy){done(CheckResult(null,null,"Đang thực hiện lượt khác",deferred=true));return}
        busy=true;callback=done
        var opened=false;var dialOpened=false;var overflowClicked=false;var menuClicked=false
        var callClicked=false;var recordClicked=false;var tries=0;var launchWait=0
        fun attempt(){
            if(!busy)return
            if(!valid()){finish(CheckResult(null,null,"Lịch đã thay đổi; dừng thao tác",error=true));return}
            if(!safe()){finish(CheckResult(null,null,"Màn hình khóa/tắt hoặc đang gọi; chờ mở khóa",deferred=true));return}
            val all=screen()
            if(all!=null && blockedScreen(all)){finish(CheckResult(null,null,"Cần người dùng xử lý hộp thoại xác nhận của Samsung",error=true));return}
            val node=all?.let(::toggle)
            val actual=node?.isChecked
            when(decide(actual,rule.desired,apply)){
                Decision.MATCH->{finish(CheckResult(actual,actual,"Đúng giá trị yêu cầu"));return}
                Decision.OBSERVE->{finish(CheckResult(actual,actual,"Phát hiện sai khác – chỉ giám sát"));return}
                Decision.CHANGE->{
                    if(node==null || !node.isClickable || !valid() || !safe() || !node.performAction(AccessibilityNodeInfo.ACTION_CLICK)){
                        finish(CheckResult(actual,null,"Không thể điều chỉnh công tắc; cần kiểm tra",error=true));return
                    }
                    var checks=0
                    fun verify(){
                        if(!busy)return
                        if(!valid() || !safe()){finish(CheckResult(actual,null,"Thao tác chưa xác minh; lịch hoặc màn hình đã đổi",error=true));return}
                        val current=screen()
                        if(current!=null && blockedScreen(current)){finish(CheckResult(actual,null,"Cần xác nhận thủ công trong Samsung Phone",error=true));return}
                        val after=current?.let(::toggle)?.isChecked
                        if(after==rule.desired){finish(CheckResult(actual,after,"Đã tự động chỉnh và xác minh"));return}
                        if(++checks<4)handler.postDelayed({verify()},400)
                        else finish(CheckResult(actual,after,"Không xác minh được thay đổi; không bấm lại",error=true))
                    }
                    handler.postDelayed({verify()},500);return
                }
                Decision.UNAVAILABLE->{}
            }
            if(++tries>20){finish(CheckResult(null,null,"Không tìm thấy công tắc Auto record calls; hãy mở mục này thủ công",deferred=true));return}
            if(all!=null && all.any{matches(it,recordPage)} && !recordClicked && all.any{matches(it,autoPage)}){
                recordClicked=true
                if(!clickRow(all,autoPage)){finish(CheckResult(null,null,"Cần mở mục Auto record calls thủ công",deferred=true));return}
            } else if(all!=null && all.any{matches(it,callPage)} && !callClicked && all.any{matches(it,recordPage)}){
                callClicked=true
                if(!clickRow(all,recordPage)){finish(CheckResult(null,null,"Cần mở mục Record calls thủ công",deferred=true));return}
            } else if(all!=null && !callClicked && !recordClicked && overflowClicked && !menuClicked && all.any{matches(it,setOf("settings","cài đặt"))}){
                menuClicked=true
                if(!clickRow(all,setOf("settings","cài đặt"))){finish(CheckResult(null,null,"Không mở được Settings trong Phone",deferred=true));return}
            } else if(all!=null && !callClicked && !recordClicked && !overflowClicked && hasDialerTabs(all)){
                if(!allowOpen){finish(CheckResult(null,null,"Mở Call settings hoặc cho phép tự mở",deferred=true));return}
                overflowClicked=true
                if(!clickRow(all,setOf("more options","more","tùy chọn khác","thêm tùy chọn","thêm"))){
                    finish(CheckResult(null,null,"Cần mở menu ba chấm của Samsung Phone thủ công",deferred=true));return
                }
            } else if(!opened && !callClicked && !recordClicked && !overflowClicked){
                if(!allowOpen){finish(CheckResult(null,null,"Mở Call settings hoặc cho phép tự mở",deferred=true));return}
                opened=true
                if(!openCallSettings()){
                    dialOpened=true
                    if(!openDialer()){finish(CheckResult(null,null,"Samsung không mở Call settings/Phone; cần mở thủ công",deferred=true));return}
                }
            } else if(opened && !dialOpened && !callClicked && !recordClicked && !overflowClicked && ++launchWait>=4){
                dialOpened=true
                if(!allowOpen || !openDialer()){finish(CheckResult(null,null,"Không mở được Phone; hãy mở Call settings thủ công",deferred=true));return}
            }
            handler.postDelayed({attempt()},650)
        }
        handler.post{attempt()}
    }
}
