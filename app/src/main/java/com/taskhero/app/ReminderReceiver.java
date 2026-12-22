package com.taskhero.app;

import android.app.*;
import android.content.*;
import android.os.Build;
import android.net.Uri;
import org.json.JSONArray;
import org.json.JSONObject;

public class ReminderReceiver extends BroadcastReceiver {
 @Override public void onReceive(Context c,Intent i){
  if("com.taskhero.app.PUSH_TIME".equals(i.getAction())){
   Intent open=new Intent(c,MainActivity.class);
   open.putExtra("push_time",true);
   open.putExtra("task_id",i.getLongExtra("task_id",-1L));
   open.putExtra("occurrence",i.getLongExtra("occurrence",0L));
   open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);
   c.startActivity(open);return;
  }
  String title=i.getStringExtra("title");if(title==null)title="Task reminder";
  NotificationManager nm=(NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE);
  if(Build.VERSION.SDK_INT>=26){
   NotificationChannel channel=new NotificationChannel("taskhero","Task Hero reminders",NotificationManager.IMPORTANCE_HIGH);
   String sound=c.getSharedPreferences("taskhero_store",0).getString("sound_uri","");
   if(!sound.isEmpty())channel.setSound(Uri.parse(sound),new android.media.AudioAttributes.Builder().setUsage(android.media.AudioAttributes.USAGE_NOTIFICATION).setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION).build());
   nm.createNotificationChannel(channel);
  }
  long taskId=i.getLongExtra("task_id",-1L);long occurrence=i.getLongExtra("occurrence",System.currentTimeMillis());
  Intent open=new Intent(c,MainActivity.class);open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);
  PendingIntent content=PendingIntent.getActivity(c,0,open,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
  Notification.Builder b=Build.VERSION.SDK_INT>=26?new Notification.Builder(c,"taskhero"):new Notification.Builder(c);
  b.setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle("Task Hero").setContentText("It's time for: "+title).setContentIntent(content).setAutoCancel(true);
  if(!i.getBooleanExtra("personal",false)){
   Intent push=new Intent(c,MainActivity.class);push.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);
   push.putExtra("push_time",true);push.putExtra("task_id",taskId);push.putExtra("occurrence",occurrence);
   PendingIntent action=PendingIntent.getActivity(c,(int)(taskId%Integer.MAX_VALUE)+100000,push,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
   b.addAction(new Notification.Action.Builder(null,"Push Time",action).build());
  }
  nm.notify(i.getIntExtra("id",1),b.build());
  // Schedule the next occurrence from the saved task data. Overrides are date-specific,
  // so shifting today's schedule never changes the next week's recurring time.
  try{
   JSONArray saved=new JSONArray(c.getSharedPreferences("taskhero_store",0).getString("tasks","[]"));
   for(int n=0;n<saved.length();n++){
    JSONObject task=saved.getJSONObject(n);
    if(task.optLong("id")==taskId){MainActivity.scheduleTask(c,task,occurrence+1000L);break;}
   }
  }catch(Exception ignored){}
 }
}
