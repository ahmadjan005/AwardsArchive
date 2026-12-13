package com.janajreh.awards;
import android.app.*;
import android.content.*;
import android.os.Build;
public class NotifReceiver extends BroadcastReceiver {
  @Override public void onReceive(Context c, Intent i){
    NotificationManager nm=(NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE);
    if(Build.VERSION.SDK_INT>=26){ nm.createNotificationChannel(new NotificationChannel("awards","Awards updates",NotificationManager.IMPORTANCE_DEFAULT)); }
    Intent open=new Intent(c,MainActivity.class);open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);
    PendingIntent pi=PendingIntent.getActivity(c,0,open,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
    Notification.Builder b=Build.VERSION.SDK_INT>=26?new Notification.Builder(c,"awards"):new Notification.Builder(c);
    b.setSmallIcon(R.mipmap.ic_launcher).setContentTitle(i.getStringExtra("title")).setContentText(i.getStringExtra("text")).setStyle(new Notification.BigTextStyle().bigText(i.getStringExtra("text"))).setAutoCancel(true).setContentIntent(pi);
    nm.notify(i.getIntExtra("id",1),b.build());
  }
}
