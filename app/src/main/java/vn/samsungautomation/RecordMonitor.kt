package vn.samsungautomation

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import java.util.concurrent.Executors

/** Opt-in read-only monitoring. The observer exists only while this process lives. */
object RecordMonitor {
    const val ACTION="vn.samsungautomation.MONITOR"
    private val worker=Executors.newSingleThreadExecutor()
    private val handler=Handler(Looper.getMainLooper())
    private var observer:ContentObserver?=null
    private var debounce:Runnable?=null
    private fun pending(c:Context)=PendingIntent.getBroadcast(c,31,Intent(c,MonitorReceiver::class.java).setAction(ACTION),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    private fun alarm(c:Context)=c.getSystemService(AlarmManager::class.java)
    private fun unregister(c:Context){
        handler.post{debounce?.let{handler.removeCallbacks(it)};debounce=null}
        observer?.let{try{c.contentResolver.unregisterContentObserver(it)}catch(_:Exception){}}
        observer=null
    }
    private fun observe(c:Context){
        if(observer!=null)return
        val created=object:ContentObserver(handler){
            override fun onChange(selfChange:Boolean){
                debounce?.let{handler.removeCallbacks(it)}
                val next=Runnable{sync(c,"Thông báo thay đổi",onlyWhenEnabled=true)}
                debounce=next;handler.postDelayed(next,300)
            }
        }
        try{
            c.contentResolver.registerContentObserver(Settings.System.getUriFor(RecordWriteGate.KEY),false,created)
            observer=created
        }catch(_:Exception){/* Polling remains available. */}
    }
    private fun arm(c:Context,s:Store,config:Store.MonitorConfig,reset:Boolean,readable:Boolean){
        if(!config.enabled || !readable){
            alarm(c).cancel(pending(c));s.setMonitorNext(0,0);return
        }
        val now=SystemClock.elapsedRealtime()
        val next=ObservationLogic.nextElapsed(now,s.monitorNextElapsed(),config.minutes,reset)
        val wall=System.currentTimeMillis()+next-now
        val a=alarm(c)
        if(Schedule.exact(c)){
            try{a.setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP,next,pending(c));s.setMonitorNext(next,wall);return}
            catch(_:SecurityException){}
        }
        a.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP,next,pending(c))
        s.setMonitorNext(next,wall)
    }
    fun sync(context:Context,source:String="Kiểm tra ngay",reset:Boolean=false,onlyWhenEnabled:Boolean=false,done:()->Unit={}){
        val c=context.applicationContext
        worker.execute{
            try{
                val s=Store(c)
                val cfg=s.monitorConfig()
                val backend=BackendRegistry.recordCalls(c)
                val readable=backend.health().canRead
                if(cfg.enabled && readable)observe(c) else unregister(c)
                if(!onlyWhenEnabled || cfg.enabled)s.recordObservation(cfg,backend.read(),source)
                val latest=s.monitorConfig()
                if(latest.generation==cfg.generation){
                    if(!latest.enabled)unregister(c)
                    arm(c,s,latest,reset,readable)
                }else if(!latest.enabled){
                    unregister(c);arm(c,s,latest,true,false)
                }
            }finally{done()}
        }
    }
}
class MonitorReceiver:BroadcastReceiver(){
    override fun onReceive(c:Context,i:Intent){
        if(i.action!=RecordMonitor.ACTION)return
        val p=goAsync()
        RecordMonitor.sync(c,"Repeat",reset=true,onlyWhenEnabled=true,done={p.finish()})
    }
}
