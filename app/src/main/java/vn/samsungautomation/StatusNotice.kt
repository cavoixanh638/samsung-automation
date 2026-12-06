package vn.samsungautomation

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build

object StatusNotice {
    fun show(c:Context,result:CheckResult){
        if(!result.error && !result.deferred && result.actual==result.after)return
        if(Build.VERSION.SDK_INT>=33 && c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)return
        val nm=c.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("status","Kết quả Call settings",NotificationManager.IMPORTANCE_LOW))
        val open=PendingIntent.getActivity(c,0,Intent(c,MainActivity::class.java),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val n=Notification.Builder(c,"status").setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle("Samsung Automation – Auto record calls").setContentText(result.status).setStyle(Notification.BigTextStyle().bigText(result.status)).setContentIntent(open).setAutoCancel(true).build()
        try{nm.notify(1,n)}catch(_:SecurityException){}
    }
}
