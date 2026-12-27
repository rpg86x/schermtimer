package nl.pixel.screentimer.tests;
import android.app.*;
import android.content.*;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;

public class TimerTest extends Instrumentation {
    private Activity activity;
    private Context context;
    private android.content.SharedPreferences prefs;
    private TextView find(View v, String text) {
        if (v instanceof TextView && text.equals(((TextView)v).getText().toString())) return (TextView)v;
        if (v instanceof ViewGroup) for (int i=0;i<((ViewGroup)v).getChildCount();i++) {
            TextView found=find(((ViewGroup)v).getChildAt(i),text); if(found!=null)return found;
        }
        return null;
    }
    private void check(boolean value, String message) { if(!value)throw new AssertionError(message); }
    private void click(String text) { runOnMainSync(()-> {
        TextView v=find(activity.getWindow().getDecorView(),text); check(v!=null,"Missing button: "+text); check(v.isEnabled(),"Button disabled: "+text); v.performClick();
    }); waitForIdleSync(); }
    private void note(String text) { Bundle b=new Bundle();b.putString("stream",text+"\n");sendStatus(0,b); }
    @Override public void onCreate(Bundle b) { super.onCreate(b); start(); }
    @Override public void onStart() {
        Bundle result=new Bundle(); int original=-1;
        try {
            context=getTargetContext();prefs=context.getSharedPreferences("session",0);
            check(Settings.System.canWrite(context),"WRITE_SETTINGS has not been granted");
            prefs.edit().putString("language","nl").putString("durationInput","1").putBoolean("usbInput",false).commit();
            activity=startActivitySync(new Intent().setClassName(context,"nl.pixel.screentimer.MainActivity").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            getUiAutomation().executeShellCommand("input keyevent KEYCODE_WAKEUP").close();
            waitForIdleSync();SystemClock.sleep(1200);
            original=Settings.System.getInt(context.getContentResolver(),Settings.System.SCREEN_OFF_TIMEOUT,30000);
            click("Start schermtimer"); SystemClock.sleep(1200);
            check(prefs.getBoolean("active",false),"Start button did not start timer");
            long first=prefs.getLong("end",0)-SystemClock.elapsedRealtime();
            check(first>55000 && first<60000,"Incorrect initial countdown");
            SystemClock.sleep(2000);
            long second=prefs.getLong("end",0)-SystemClock.elapsedRealtime();check(second<first-1500,"Countdown does not advance");
            check(Settings.System.getInt(context.getContentResolver(),Settings.System.SCREEN_OFF_TIMEOUT)==120000,"Global timeout was not extended");
            note("PASS: Start button, countdown and global timeout");
            ActivityMonitor monitor=addMonitor("nl.pixel.screentimer.MainActivity",null,false);
            click("EN");Activity next=waitForMonitorWithTimeout(monitor,5000);check(next!=null,"Language activity did not recreate");activity=next;removeMonitor(monitor);waitForIdleSync();
            runOnMainSync(()->check(find(activity.getWindow().getDecorView(),"Start screen timer")!=null,"English translation missing"));
            check(prefs.getBoolean("active",false),"Language change interrupted timer");
            note("PASS: English UI and running timer survive language switch");
            while(prefs.getBoolean("active",false) && prefs.getLong("end",0)-SystemClock.elapsedRealtime()>0) SystemClock.sleep(1000);
            SystemClock.sleep(1500);
            check(!prefs.getBoolean("active",true),"Timer did not finish");
            check(Settings.System.getInt(context.getContentResolver(),Settings.System.SCREEN_OFF_TIMEOUT)==original,"Original timeout was not restored");
            note("PASS: One-minute expiry restores original timeout");
            getUiAutomation().executeShellCommand("input keyevent KEYCODE_WAKEUP").close();SystemClock.sleep(800);
            click("Start screen timer");SystemClock.sleep(1000);check(prefs.getBoolean("active",false),"Second start failed");
            click("Stop and restore screen timeout");SystemClock.sleep(1000);
            check(!prefs.getBoolean("active",true),"Manual stop failed");
            check(Settings.System.getInt(context.getContentResolver(),Settings.System.SCREEN_OFF_TIMEOUT)==original,"Manual stop did not restore timeout");
            prefs.edit().putString("language","nl").putString("durationInput","30").commit();
            note("PASS: Manual stop and restoration");result.putString("stream","All timer device checks passed\n");finish(Activity.RESULT_OK,result);
        } catch(Throwable e) { result.putString("stream","FAIL: "+e+"\n");finish(Activity.RESULT_CANCELED,result); }
    }
}
