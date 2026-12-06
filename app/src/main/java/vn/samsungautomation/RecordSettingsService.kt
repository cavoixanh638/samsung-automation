package vn.samsungautomation

import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class RecordSettingsService:AccessibilityService() {
    companion object {
        var instance:RecordSettingsService?=null
            private set
        private val packages=setOf("com.samsung.android.dialer","com.samsung.android.app.telephonyui","com.android.phone")
    }
    private val handler=Handler(Looper.getMainLooper())
    private var busy=false
    override fun onServiceConnected() { super.onServiceConnected(); instance=this }
    override fun onDestroy() { if(instance===this)instance=null; handler.removeCallbacksAndMessages(null); super.onDestroy() }
    override fun onAccessibilityEvent(event:AccessibilityEvent?) {}
    override fun onInterrupt() {}
    private fun nodes(root:AccessibilityNodeInfo):List<AccessibilityNodeInfo> {
        val list=mutableListOf<AccessibilityNodeInfo>()
        fun visit(n:AccessibilityNodeInfo,depth:Int) { if(depth>30 || list.size>=500)return; list.add(n); for(i in 0 until n.childCount) n.getChild(i)?.let { visit(it,depth+1) } }
        visit(root,0); return list
    }
    private fun label(n:AccessibilityNodeInfo)=n.text?.toString()?.trim().orEmpty()
    private fun target():AccessibilityNodeInfo? {
        if(getSystemService(KeyguardManager::class.java).isKeyguardLocked || !getSystemService(PowerManager::class.java).isInteractive)return null
        val root=rootInActiveWindow?:return null
        if(root.packageName?.toString() !in packages)return null
        val all=nodes(root)
        if(all.none { label(it).equals("Record calls",true) || label(it)=="Ghi âm cuộc gọi" })return null
        // A confirmation/dialog is not an allowed setting screen.
        if(all.any { it.className?.toString()?.contains("Dialog")==true })return null
        val labels=all.filter { label(it).equals("Auto record calls",true) || label(it)=="Tự động ghi âm cuộc gọi" }
        if(labels.size!=1)return null
        var n:AccessibilityNodeInfo?=labels.single()
        repeat(3) {
            val current=n?:return null
            val switches=nodes(current).filter { it.isCheckable && it.isEnabled && it.isVisibleToUser }
            if(switches.size==1)return switches.single()
            if(switches.size>1)return null
            n=current.parent
        }
        return null
    }
    fun check(r:Rule,apply:Boolean=r.restore) {
        if(busy)return
        val s=Store(this)
        val node=target(); val actual=node?.isChecked
        when(decide(actual,r.desired,apply)) {
            Decision.MATCH -> s.checked("Đúng giá trị yêu cầu")
            Decision.UNAVAILABLE -> { s.checked("Cần mở Phone → Settings → Record calls"); s.log(null,r.desired,"Không đọc được công tắc; không thao tác") }
            Decision.OBSERVE -> { s.checked("Phát hiện sai khác"); s.log(actual,r.desired,"Chỉ giám sát") }
            Decision.CHANGE -> {
                if(node==null)return
                // Only click the actual checkable control, not arbitrary rows.
                if(!node.isClickable || !node.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                    s.checked("Không thể chỉnh"); s.log(actual,r.desired,"Công tắc không cho phép bấm"); return
                }
                busy=true
                handler.postDelayed({
                    val verified=target()?.isChecked
                    val result=if(verified==r.desired)"Đã chỉnh và xác minh" else "Chưa xác minh được; cần kiểm tra thủ công"
                    s.checked(result); s.log(actual,r.desired,result); busy=false
                },900)
            }
        }
    }
}
