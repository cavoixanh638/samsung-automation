package vn.samsungautomation

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import java.time.ZonedDateTime

object Schedule {
    const val RUN="vn.samsungautomation.RUN"
    private var running=false
    private fun pending(c:Context,action:String=RUN,code:Int=10)=PendingIntent.getBroadcast(c,code,Intent(c,ScheduleReceiver::class.java).setAction(action),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    private fun alarm(c:Context)=c.getSystemService(AlarmManager::class.java)
    fun exact(c:Context)=Build.VERSION.SDK_INT<31 || alarm(c).canScheduleExactAlarms()
    fun cancel(c:Context){
        alarm(c).cancel(pending(c))
        alarm(c).cancel(pending(c,"vn.samsungautomation.DAILY",1))
        alarm(c).cancel(pending(c,"vn.samsungautomation.REPEAT",2))
    }
    private fun arm(c:Context,at:Long?) {
        cancel(c)
        if(at==null)return
        val time=maxOf(System.currentTimeMillis()+1000,at)
        val am=alarm(c)
        if(exact(c)) {
            try { am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,time,pending(c));return }
            catch(_:SecurityException){}
        }
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,time,pending(c))
    }
    fun current(c:Context):Plan {
        val s=Store(c)
        return Planner.plan(if(s.paused)emptyList() else s.rules(),ZonedDateTime.now(),s.state())
    }
    fun evaluate(context:Context,retryDeferred:Boolean=false) {
        val c=context.applicationContext
        val s=Store(c);s.migrate()
        if(s.paused){cancel(c);return}
        if(running)return
        val state=s.state()
        val p=Planner.plan(s.rules(),ZonedDateTime.now(),state,retryDeferred)
        val occ=p.active
        if(!p.due || occ==null){arm(c,p.wakeAt);return}
        val first=state.key!=occ.key || !state.initialDone
        val rule=occ.rule
        val attempt=System.currentTimeMillis()
        s.setState(RunState(occ.key,attempt,!first,false))
        running=true
        val valid={
            val nowStore=Store(c)
            !nowStore.paused && nowStore.rules().any{it==rule} && current(c).active?.key==occ.key && (!rule.desired || nowStore.consent)
        }
        val done:(CheckResult)->Unit={ result->
            running=false
            if(valid()){
                s.record(rule,result,if(first)"Lịch hẹn" else "Repeat")
                s.setState(RunState(occ.key,System.currentTimeMillis(),!first || !result.deferred,result.deferred))
                StatusNotice.show(c,result)
            }
            evaluate(c)
        }
        val service=RecordSettingsService.instance
        if(!valid())done(CheckResult(null,null,"Lịch đã thay đổi hoặc chưa xác nhận quyền",error=true))
        else if(service==null)done(CheckResult(null,null,"Accessibility chưa kết nối",deferred=true))
        else service.check(rule,p.apply,s.autoOpen,valid,done)
    }
    fun manual(context:Context,rule:Rule,apply:Boolean) {
        val c=context.applicationContext
        val s=Store(c)
        if(running)return
        val service=RecordSettingsService.instance
        if(service==null){s.record(rule,CheckResult(null,null,"Accessibility chưa kết nối",error=true),"Kiểm tra ngay");return}
        running=true
        service.check(rule,apply,true,{(!rule.desired || s.consent) && s.rules().any{it==rule}}){ result ->
            running=false;s.record(rule,result,"Kiểm tra ngay");StatusNotice.show(c,result);evaluate(c)
        }
    }
}
class ScheduleReceiver:BroadcastReceiver(){
    override fun onReceive(c:Context,i:Intent){if(i.action==Schedule.RUN)Schedule.evaluate(c)}
}
class BootReceiver:BroadcastReceiver(){
    override fun onReceive(c:Context,i:Intent){Schedule.evaluate(c,true)}
}
