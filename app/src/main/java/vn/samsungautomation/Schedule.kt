package vn.samsungautomation
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import java.time.ZonedDateTime

object Schedule {
    const val DAILY="vn.samsungautomation.DAILY"
    const val REPEAT="vn.samsungautomation.REPEAT"
    private fun pending(c:Context,action:String)=PendingIntent.getBroadcast(c,if(action==DAILY) 1 else 2,Intent(c,ScheduleReceiver::class.java).setAction(action),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    private fun alarm(c:Context)=c.getSystemService(AlarmManager::class.java)
    fun cancel(c:Context) { alarm(c).cancel(pending(c,DAILY)); alarm(c).cancel(pending(c,REPEAT)) }
    fun daily(c:Context) {
        val r=Store(c).rule()
        if(r.enabled) alarm(c).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,r.nextDaily(ZonedDateTime.now()).toInstant().toEpochMilli(),pending(c,DAILY))
    }
    fun repeat(c:Context) {
        val s=Store(c); val r=s.rule()
        if(r.enabled && r.repeat && s.active()) alarm(c).setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP,android.os.SystemClock.elapsedRealtime()+r.repeatMinutes*60000L,pending(c,REPEAT))
    }
    fun reset(c:Context) { cancel(c); Store(c).setActive(false); daily(c) }
}
class ScheduleReceiver:BroadcastReceiver() {
    override fun onReceive(c:Context,i:Intent) {
        val s=Store(c); val r=s.rule()
        if(!r.enabled)return
        when(i.action) {
            Schedule.DAILY -> { s.setActive(true); Schedule.daily(c) }
            Schedule.REPEAT -> if(!s.active() || !r.repeat)return
            else -> return
        }
        val service=RecordSettingsService.instance
        if(service!=null) service.check(r,if(i.action==Schedule.DAILY) true else r.restore)
        else { s.checked("Accessibility chưa kết nối"); s.log(null,r.desired,"Không có quyền Accessibility") }
        Schedule.repeat(c)
    }
}
class BootReceiver:BroadcastReceiver() {
    override fun onReceive(c:Context,i:Intent) { Schedule.cancel(c); Schedule.daily(c); Schedule.repeat(c) }
}
