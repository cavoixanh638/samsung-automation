package vn.samsungautomation

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import java.time.ZonedDateTime
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

object Schedule {
    const val RUN="vn.samsungautomation.RUN"
    private val worker=Executors.newSingleThreadExecutor()
    private val evaluating=AtomicBoolean(false)
    private val rerun=AtomicBoolean(false)
    private val retry=AtomicBoolean(false)
    private fun pending(c:Context,action:String=RUN,code:Int=10)=PendingIntent.getBroadcast(c,code,Intent(c,ScheduleReceiver::class.java).setAction(action),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    private fun alarm(c:Context)=c.getSystemService(AlarmManager::class.java)
    fun exact(c:Context)=Build.VERSION.SDK_INT<31 || alarm(c).canScheduleExactAlarms()
    fun cancel(c:Context){
        alarm(c).cancel(pending(c))
        alarm(c).cancel(pending(c,"vn.samsungautomation.DAILY",1))
        alarm(c).cancel(pending(c,"vn.samsungautomation.REPEAT",2))
    }
    private fun arm(c:Context,at:Long?){
        cancel(c)
        if(at==null || Store(c).paused)return
        val time=maxOf(System.currentTimeMillis()+1000,at)
        val am=alarm(c)
        if(exact(c))try{am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,time,pending(c));return}catch(_:SecurityException){}
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,time,pending(c))
    }
    fun current(c:Context):Plan{
        val s=Store(c)
        return Planner.plan(if(s.paused || !BackendRegistry.recordCalls(c).health().canRead)emptyList() else s.rules(),ZonedDateTime.now(),s.state())
    }
    fun evaluate(context:Context,retryDeferred:Boolean=false,done:()->Unit={}){
        val c=context.applicationContext
        if(retryDeferred)retry.set(true)
        if(!evaluating.compareAndSet(false,true)){rerun.set(true);done();return}
        worker.execute{
            try{
                do{
                    rerun.set(false)
                    evaluateOnce(c,retry.getAndSet(false))
                }while(rerun.get())
            }finally{
                evaluating.set(false)
                done()
                if(rerun.get())evaluate(c)
            }
        }
    }
    private fun evaluateOnce(c:Context,retryDeferred:Boolean){
        val s=Store(c);s.migrateBackground()
        val backend=BackendRegistry.recordCalls(c)
        val health=backend.health()
        if(!health.canRead){
            cancel(c)
            s.setStatus(health.message)
            // No polling for unsupported endpoints. A future verified reconnect
            // listener may call evaluate() when the capability becomes available.
            return
        }
        if(s.paused){cancel(c);return}
        val p=Planner.plan(s.rules(),ZonedDateTime.now(),s.state(),retryDeferred)
        val occ=p.active
        if(!p.due || occ==null){arm(c,p.wakeAt);return}
        val state=s.state()
        val rule=occ.rule
        val first=state.key!=occ.key || !state.initialDone
        val valid={
            val current=Store(c)
            !current.paused && current.rules().any{it==rule} &&
            Planner.plan(current.rules(),ZonedDateTime.now(),current.state()).active?.key==occ.key &&
            true
        }
        s.setState(RunState(occ.key,System.currentTimeMillis(),!first,true))
        val result=BackgroundEngine.check(backend,rule.desired,false,valid)
        // Keep evidence even if the schedule was changed while a write was in flight.
        s.record(rule,result,if(first)"Lịch hẹn" else "Repeat")
        s.setState(RunState(occ.key,System.currentTimeMillis(),!result.error && !result.deferred,result.deferred))
        StatusNotice.show(c,result)
        val next=Planner.plan(s.rules(),ZonedDateTime.now(),s.state())
        val wake=next.wakeAt
        val delay=if((result.error || result.deferred) && rule.repeat) System.currentTimeMillis()+maxOf(15,rule.repeatMinutes)*60000L else wake
        // Do not delay a new rule's due time for an earlier rule's retry.
        val nextRule=s.rules().mapNotNull{it.next(ZonedDateTime.now())?.toInstant()?.toEpochMilli()}.minOrNull()
        arm(c,listOfNotNull(delay?.takeIf{it!=Long.MAX_VALUE},nextRule,if(next.due && next.active?.key!=occ.key)System.currentTimeMillis()+1000 else null).minOrNull())
    }
    fun manual(context:Context,rule:Rule,apply:Boolean,done:()->Unit={}){
        val c=context.applicationContext
        worker.execute{
            try{
                val s=Store(c);s.migrateBackground()
                val result=BackgroundEngine.check(BackendRegistry.recordCalls(c),rule.desired,false){
                    s.rules().any{it==rule}
                }
                s.record(rule,result,"Kiểm tra ngay")
                StatusNotice.show(c,result)
            }finally{done()}
        }
    }
}
class ScheduleReceiver:BroadcastReceiver(){
    override fun onReceive(c:Context,i:Intent){
        if(i.action!=Schedule.RUN)return
        val pending=goAsync()
        Schedule.evaluate(c,done={pending.finish()})
    }
}
class BootReceiver:BroadcastReceiver(){
    override fun onReceive(c:Context,i:Intent){
        val pending=goAsync()
        val remaining=java.util.concurrent.atomic.AtomicInteger(2)
        val done:()->Unit={if(remaining.decrementAndGet()==0)pending.finish()}
        Schedule.evaluate(c,true,done)
        RecordMonitor.sync(c,"Hệ thống khởi động / đổi cấu hình",reset=true,done=done)
    }
}
