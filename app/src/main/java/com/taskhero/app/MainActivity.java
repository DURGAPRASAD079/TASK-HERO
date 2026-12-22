package com.taskhero.app;

import android.app.*;
import android.os.Bundle;
import android.content.*;
import android.net.Uri;
import android.graphics.Typeface;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.util.*;
import java.text.SimpleDateFormat;
import java.text.ParseException;

public class MainActivity extends Activity {
    LinearLayout root, list;
    EditText taskInput;
    TextView summary, soundLabel;
    ArrayList<JSONObject> tasks = new ArrayList<>();
    android.content.SharedPreferences prefs;
    static final String STORE="taskhero_store";
    static final int PICK_SOUND=41;
    static final int[] DAYS={Calendar.MONDAY,Calendar.TUESDAY,Calendar.WEDNESDAY,Calendar.THURSDAY,Calendar.FRIDAY,Calendar.SATURDAY,Calendar.SUNDAY};
    static final String[] DAY_NAMES={"Monday","Tuesday","Wednesday","Thursday","Friday","Saturday","Sunday"};

    @Override public void onCreate(Bundle b) {
        super.onCreate(b); prefs=getSharedPreferences(STORE,0); load();
        if (android.os.Build.VERSION.SDK_INT>=33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0)
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},7);
        build();
        if(getIntent()!=null && getIntent().getBooleanExtra("push_time",false)){
            long taskId=getIntent().getLongExtra("task_id",-1L); long occurrence=getIntent().getLongExtra("occurrence",0L);
            getIntent().removeExtra("push_time"); showPushTimeDialog(taskId,occurrence);
        }
        requestExactAlarmAccess();
    }
    @Override protected void onResume(){
        super.onResume();
        if(android.os.Build.VERSION.SDK_INT>=31){
            AlarmManager am=(AlarmManager)getSystemService(ALARM_SERVICE);
            if(am.canScheduleExactAlarms())for(JSONObject o:tasks)schedule(o);
        }
    }
    int dp(int n){return (int)(n*getResources().getDisplayMetrics().density+0.5f);}
    TextView text(String s,int size,boolean bold){
        TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(0xff111111);
        if(bold)t.setTypeface(null,Typeface.BOLD);t.setPadding(0,dp(6),0,dp(6));return t;
    }
    void build(){
        ScrollView sc=new ScrollView(this);root=new LinearLayout(this);root.setOrientation(1);
        root.setPadding(dp(20),dp(24),dp(20),dp(24));root.setBackgroundColor(-1);sc.addView(root);setContentView(sc);
        root.addView(text("TASK HERO",26,true));root.addView(text("One task at a time. You've got this.",14,false));
        summary=text("",16,true);root.addView(summary);root.addView(text("YOUR TASKS",18,true));
        taskInput=new EditText(this);taskInput.setSingleLine(true);taskInput.setHint("Enter a task (e.g. Study SQL)");root.addView(taskInput);
        Button add=button("＋  ADD TASK");root.addView(add);add.setOnClickListener(v->addTask());
        Button personal=button("＋  PERSONAL REMINDER");root.addView(personal);personal.setOnClickListener(v->addPersonal());
        Button sound=button("NOTIFICATION SOUND SETTINGS");root.addView(sound);sound.setOnClickListener(v->soundSettings());
        Button motivation=button("MOTIVATION SETTINGS");root.addView(motivation);motivation.setOnClickListener(v->motivationSettings());
        list=new LinearLayout(this);list.setOrientation(1);root.addView(list);render();
    }
    Button button(String s){Button b=new Button(this);b.setText(s);b.setTextColor(-1);b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xff111111));return b;}
    void addTask(){
        String name=taskInput.getText().toString().trim();if(name.isEmpty()){taskInput.setError("Enter a task");return;}
        Calendar c=Calendar.getInstance();
        new DatePickerDialog(this,(view,y,m,d)->{c.set(y,m,d);
            new TimePickerDialog(this,(tv,h,min)->{c.set(Calendar.HOUR_OF_DAY,h);c.set(Calendar.MINUTE,min);c.set(Calendar.SECOND,0);
                repeatChoices(name,c);
            },c.get(Calendar.HOUR_OF_DAY),c.get(Calendar.MINUTE),false).show();
        },c.get(Calendar.YEAR),c.get(Calendar.MONTH),c.get(Calendar.DAY_OF_MONTH)).show();
    }
    void repeatChoices(String name,Calendar c){
        String[] choices={"One time","Every day","Choose weekdays"};
        new AlertDialog.Builder(this).setTitle("Repeat this task?").setItems(choices,(dlg,which)->{
            if(which==2)chooseDays(name,c);else saveTask(name,c,which==1?new int[]{1,2,3,4,5,6,7}:new int[0],false);
        }).show();
    }
    void chooseDays(String name,Calendar c){
        boolean[] selected=new boolean[7];int first=c.get(Calendar.DAY_OF_WEEK);
        for(int i=0;i<7;i++)selected[i]=(DAYS[i]==first);
        new AlertDialog.Builder(this).setTitle("Repeat on which days?")
          .setMultiChoiceItems(DAY_NAMES,selected,(d,w,checked)->selected[w]=checked)
          .setPositiveButton("Save",(d,w)->{ArrayList<Integer> days=new ArrayList<>();for(int i=0;i<7;i++)if(selected[i])days.add(i+1);
             if(days.isEmpty()){Toast.makeText(this,"Select at least one day",Toast.LENGTH_LONG).show();chooseDays(name,c);return;}
             int[] a=new int[days.size()];for(int i=0;i<a.length;i++)a[i]=days.get(i);saveTask(name,c,a,false);
          }).setNegativeButton("Cancel",null).show();
    }
    void saveTask(String name,Calendar c,int[] days,boolean personal){
        JSONObject o=new JSONObject();try{o.put("id",System.currentTimeMillis());o.put("name",name);o.put("when",c.getTimeInMillis());o.put("done",false);o.put("personal",personal);
            JSONArray a=new JSONArray();for(int day:days)a.put(day);o.put("days",a);o.put("daily",days.length==7);
        }catch(Exception ignored){}
        tasks.add(o);save();schedule(o);taskInput.setText("");render();
    }
    void addPersonal(){
        EditText e=new EditText(this);e.setHint("Reminder message");
        new AlertDialog.Builder(this).setTitle("Personal reminder").setView(e).setPositiveButton("Choose time",(d,w)->{
            String name=e.getText().toString().trim();if(name.isEmpty())return;Calendar c=Calendar.getInstance();
            new DatePickerDialog(this,(v,y,m,day)->{c.set(y,m,day);new TimePickerDialog(this,(v2,h,mi)->{
                c.set(Calendar.HOUR_OF_DAY,h);c.set(Calendar.MINUTE,mi);c.set(Calendar.SECOND,0);saveTask(name,c,new int[0],true);
            },c.get(Calendar.HOUR_OF_DAY),c.get(Calendar.MINUTE),false).show();},c.get(Calendar.YEAR),c.get(Calendar.MONTH),c.get(Calendar.DAY_OF_MONTH)).show();
        }).setNegativeButton("Cancel",null).show();
    }
    void soundSettings(){
        String current=prefs.getString("sound_uri","");
        new AlertDialog.Builder(this).setTitle("Notification sound")
          .setMessage(current.isEmpty()?"Default notification sound selected.":"A custom sound is selected.")
          .setPositiveButton("Choose audio",(d,w)->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("audio/*");i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,PICK_SOUND);})
          .setNeutralButton("Use default",(d,w)->{prefs.edit().remove("sound_uri").apply();recreateChannel();Toast.makeText(this,"Default sound selected",Toast.LENGTH_SHORT).show();})
          .setNegativeButton("Cancel",null).show();
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request==PICK_SOUND&&result==RESULT_OK&&data!=null&&data.getData()!=null){
            Uri uri=data.getData();try{getContentResolver().takePersistableUriPermission(uri,data.getFlags()&Intent.FLAG_GRANT_READ_URI_PERMISSION);}catch(Exception ignored){}
            prefs.edit().putString("sound_uri",uri.toString()).apply();recreateChannel();
            Toast.makeText(this,"Custom notification sound saved",Toast.LENGTH_LONG).show();
        }
    }
    void recreateChannel(){
        if(android.os.Build.VERSION.SDK_INT>=26){NotificationManager nm=getSystemService(NotificationManager.class);nm.deleteNotificationChannel("taskhero");}
    }
    void requestExactAlarmAccess(){
        if(android.os.Build.VERSION.SDK_INT>=31){
            AlarmManager am=(AlarmManager)getSystemService(ALARM_SERVICE);
            if(!am.canScheduleExactAlarms()){
                try{startActivity(new Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM));}
                catch(Exception ignored){}
            }
        }
    }
    void schedule(JSONObject o){ scheduleTask(this,o); }
    static void scheduleTask(Context context,JSONObject o){
        scheduleTask(context,o,System.currentTimeMillis()-1000);
    }
    static void scheduleTask(Context context,JSONObject o,long after){
        long at=nextOccurrence(o,after);
        if(at<=0){cancelTaskAlarm(context,o);return;}
        Intent i=new Intent(context,ReminderReceiver.class);i.putExtra("title",o.optString("name"));
        int id=(int)(o.optLong("id")%Integer.MAX_VALUE);i.putExtra("id",id);i.putExtra("task_id",o.optLong("id"));i.putExtra("occurrence",at);
        JSONArray days=o.optJSONArray("days");i.putExtra("days",days==null?"":days.toString());i.putExtra("personal",o.optBoolean("personal",false));
        PendingIntent pi=PendingIntent.getBroadcast(context,id,i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        AlarmManager am=(AlarmManager)context.getSystemService(Context.ALARM_SERVICE);
        try{
            if(android.os.Build.VERSION.SDK_INT>=31&&!am.canScheduleExactAlarms()){
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at,pi);
            }else if(android.os.Build.VERSION.SDK_INT>=23){am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at,pi);}
            else{am.setExact(AlarmManager.RTC_WAKEUP,at,pi);}
        }catch(Exception ex){am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at,pi);}
    }
    static String dateKey(long millis){return new SimpleDateFormat("yyyyMMdd",Locale.US).format(new Date(millis));}
    static long occurrenceOnDate(JSONObject o,long dateMillis){
        Calendar day=Calendar.getInstance();day.setTimeInMillis(dateMillis);day.set(Calendar.HOUR_OF_DAY,0);day.set(Calendar.MINUTE,0);day.set(Calendar.SECOND,0);day.set(Calendar.MILLISECOND,0);
        long base=o.optLong("when");Calendar original=Calendar.getInstance();original.setTimeInMillis(base);
        JSONArray days=o.optJSONArray("days");
        if(days==null||days.length()==0){
            Calendar baseDay=(Calendar)original.clone();baseDay.set(Calendar.HOUR_OF_DAY,0);baseDay.set(Calendar.MINUTE,0);baseDay.set(Calendar.SECOND,0);baseDay.set(Calendar.MILLISECOND,0);
            if(baseDay.getTimeInMillis()!=day.getTimeInMillis())return 0;
        }else{
            int dow=day.get(Calendar.DAY_OF_WEEK);int index=dow==Calendar.SUNDAY?7:dow-1;boolean match=false;
            for(int j=0;j<days.length();j++)if(days.optInt(j)==index)match=true;if(!match)return 0;
        }
        JSONObject overrides=o.optJSONObject("overrides");String key=dateKey(day.getTimeInMillis());
        if(overrides!=null&&overrides.has(key))return overrides.optLong(key);
        day.set(Calendar.HOUR_OF_DAY,original.get(Calendar.HOUR_OF_DAY));day.set(Calendar.MINUTE,original.get(Calendar.MINUTE));
        return day.getTimeInMillis();
    }
    void showPushTimeDialog(long taskId,long occurrence){
        JSONObject current=null;for(JSONObject o:tasks)if(o.optLong("id")==taskId){current=o;break;}
        if(current==null)return;
        final String[] choices={"15 minutes","30 minutes","45 minutes","1 hour","90 minutes","2 hours","Custom"};
        final int[] minutes={15,30,45,60,90,120,0};
        JSONObject target=current;
        new AlertDialog.Builder(this).setTitle("Push your schedule")
          .setMessage("How much extra time do you need for “"+target.optString("name")+"”? All unfinished tasks scheduled after it today will move by the same amount. Future recurring days will not change.")
          .setItems(choices,(dialog,which)->{if(which==6){EditText input=new EditText(this);input.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);input.setHint("Minutes");new AlertDialog.Builder(this).setTitle("Extra minutes").setView(input).setPositiveButton("Apply",(d,w)->{try{int m=Integer.parseInt(input.getText().toString().trim());if(m>0&&m<=720)pushSchedule(taskId,occurrence,m);else Toast.makeText(this,"Enter 1 to 720 minutes",Toast.LENGTH_LONG).show();}catch(Exception ex){Toast.makeText(this,"Enter a valid number",Toast.LENGTH_LONG).show();}}).setNegativeButton("Cancel",null).show();}else pushSchedule(taskId,occurrence,minutes[which]);}).setNegativeButton("Cancel",null).show();
    }
    void pushSchedule(long taskId,long occurrence,int minutes){
        Calendar day=Calendar.getInstance();day.setTimeInMillis(occurrence);day.set(Calendar.HOUR_OF_DAY,0);day.set(Calendar.MINUTE,0);day.set(Calendar.SECOND,0);day.set(Calendar.MILLISECOND,0);
        long date=day.getTimeInMillis();String key=dateKey(date);long delta=minutes*60L*1000L;boolean shifted=false;
        for(JSONObject o:tasks){if(isDoneForDate(o,date))continue;long at=occurrenceOnDate(o,date);if(at>=occurrence&&at>0){try{JSONObject overrides=o.optJSONObject("overrides");if(overrides==null)overrides=new JSONObject();overrides.put(key,at+delta);o.put("overrides",overrides);shifted=true;}catch(Exception ignored){}}}
        if(shifted){save();for(JSONObject o:tasks)schedule(o);render();Toast.makeText(this,"Today's remaining schedule moved by "+minutes+" minutes",Toast.LENGTH_LONG).show();}
    }
    static boolean isRecurring(JSONObject o){JSONArray days=o.optJSONArray("days");return days!=null&&days.length()>0;}
    static boolean isDoneForDate(JSONObject o,long dateMillis){
        if(!isRecurring(o))return o.optBoolean("done",false);
        JSONObject completed=o.optJSONObject("completedDates");
        return completed!=null&&completed.optBoolean(dateKey(dateMillis),false);
    }
    static long nextOccurrence(JSONObject o,long after){
        long base=o.optLong("when");JSONArray days=o.optJSONArray("days");
        if(days==null||days.length()==0){long at=occurrenceOnDate(o,base);return at>after&&!isDoneForDate(o,at)?at:0;}
        Calendar c=Calendar.getInstance();c.setTimeInMillis(Math.max(after,base-86400000L));
        c.set(Calendar.HOUR_OF_DAY,0);c.set(Calendar.MINUTE,0);c.set(Calendar.SECOND,0);c.set(Calendar.MILLISECOND,0);
        for(int k=0;k<3660;k++){
            long at=occurrenceOnDate(o,c.getTimeInMillis());
            if(at>after&&!isDoneForDate(o,at))return at;
            c.add(Calendar.DAY_OF_MONTH,1);
        }
        return 0;
    }
    void markTaskDone(JSONObject o,boolean value){
        try{
            if(isRecurring(o)){
                JSONObject completed=o.optJSONObject("completedDates");if(completed==null)completed=new JSONObject();
                String key=dateKey(System.currentTimeMillis());completed.put(key,value);o.put("completedDates",completed);
            }else{o.put("done",value);}
        }catch(Exception ignored){}
        save();schedule(o);render();
    }
    static void cancelTaskAlarm(Context context,JSONObject o){
        int id=(int)(o.optLong("id")%Integer.MAX_VALUE);
        Intent i=new Intent(context,ReminderReceiver.class);
        PendingIntent pi=PendingIntent.getBroadcast(context,id,i,PendingIntent.FLAG_NO_CREATE|PendingIntent.FLAG_IMMUTABLE);
        if(pi!=null){((AlarmManager)context.getSystemService(Context.ALARM_SERVICE)).cancel(pi);pi.cancel();}
    }
    void render(){
        list.removeAllViews();int done=0;
        for(JSONObject o:tasks){
            boolean checked=isDoneForDate(o,System.currentTimeMillis());if(checked)done++;
            LinearLayout row=new LinearLayout(this);row.setOrientation(0);row.setGravity(Gravity.CENTER_VERTICAL);
            CheckBox cb=new CheckBox(this);cb.setButtonTintList(android.content.res.ColorStateList.valueOf(0xff111111));cb.setChecked(checked);
            String repeat=o.optJSONArray("days")==null?"":(o.optJSONArray("days").length()==0?"":"  • "+(o.optJSONArray("days").length()==7?"Daily":"Weekly"));
            TextView label=text(o.optString("name")+(o.optBoolean("personal")?"  • Personal":"")+repeat,16,false);
            label.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));
            cb.setOnCheckedChangeListener((b,v)->markTaskDone(o,v));
            Button del=new Button(this);del.setText("×");del.setOnClickListener(v->{cancelTaskAlarm(this,o);tasks.remove(o);save();render();});
            row.addView(cb);row.addView(label);row.addView(del);list.addView(row);
            long displayedTime=occurrenceOnDate(o,System.currentTimeMillis());
            if(displayedTime<=0)displayedTime=o.optLong("when");
            TextView when=text(new SimpleDateFormat("EEE, d MMM  •  h:mm a",Locale.getDefault()).format(new Date(displayedTime)),12,false);
            when.setPadding(dp(42),0,0,dp(8));list.addView(when);
            JSONArray days=o.optJSONArray("days");if(days!=null&&days.length()>0&&days.length()<7){
                StringBuilder names=new StringBuilder();for(int j=0;j<days.length();j++){int n=days.optInt(j);if(n>=1&&n<=7){if(names.length()>0)names.append(", ");names.append(DAY_NAMES[n-1]);}}
                list.addView(text("Repeats: "+names,12,false));
            }
        }
        summary.setText("⭐ "+done+" completed  •  "+tasks.size()+" saved tasks");
        if(tasks.isEmpty())list.addView(text("No tasks yet. Add your first task above.",14,false));
    }
    void motivationSettings(){
        String[] opts={"Every 1 hour","Every 2 hours","Turn off"};
        new AlertDialog.Builder(this).setTitle("Motivation reminders").setItems(opts,(d,w)->{
            prefs.edit().putInt("motivation",w).apply();Toast.makeText(this,w==2?"Motivation reminders off":"Motivation preference saved.",Toast.LENGTH_LONG).show();
        }).show();
    }
    void save(){JSONArray a=new JSONArray();for(JSONObject o:tasks)a.put(o);prefs.edit().putString("tasks",a.toString()).apply();}
    void load(){try{JSONArray a=new JSONArray(prefs.getString("tasks","[]"));for(int i=0;i<a.length();i++)tasks.add(a.getJSONObject(i));}catch(Exception ignored){}}
}
