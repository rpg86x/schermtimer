package nl.pixel.screentimer;

import android.app.*;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.os.*;
import android.provider.Settings;
import android.widget.Toast;

public class TimerService extends Service {
    static boolean running;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean registered;
    private static final String CHANNEL = "timer";
    private final BroadcastReceiver receiver = new BroadcastReceiver() {
        public void onReceive(Context c, Intent i) {
            if (Intent.ACTION_SCREEN_OFF.equals(i.getAction()) || (Intent.ACTION_BATTERY_CHANGED.equals(i.getAction())
                    && Session.prefs(c).getBoolean("usb", false)
                    && (i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) & BatteryManager.BATTERY_PLUGGED_USB) == 0)) stopSelf();
        }
    };
    private final Runnable tick = new Runnable() {
        public void run() {
            if (!Session.active(TimerService.this) || Session.remaining(TimerService.this) == 0
                    || !Settings.System.canWrite(TimerService.this)) { stopSelf(); return; }
            getSystemService(NotificationManager.class).notify(1, notification());
            handler.postDelayed(this, 1000);
        }
    };
    private Notification notification() {
        PendingIntent open = PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
        PendingIntent stop = PendingIntent.getService(this, 1, new Intent(this, TimerService.class).setAction("STOP"), PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Builder(this, CHANNEL).setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle(Language.text(this, "Schermtimer actief", "Screen timer active"))
                .setContentText(Language.text(this, "Resterend: ", "Remaining: ") + Session.time(Session.remaining(this)))
                .setContentIntent(open).setOngoing(true).setOnlyAlertOnce(true)
                .addAction(new Notification.Action.Builder(null, "Stop", stop).build()).build();
    }
    @Override public void onCreate() {
        super.onCreate();
        getSystemService(NotificationManager.class).createNotificationChannel(
                new NotificationChannel(CHANNEL, Language.text(this, "Schermtimer", "Screen Timer"), NotificationManager.IMPORTANCE_LOW));
    }
    @Override public int onStartCommand(Intent intent, int flags, int id) {
        android.util.Log.i("ScreenTimer", "Service command; interactive=" + getSystemService(PowerManager.class).isInteractive() + "; permission=" + Settings.System.canWrite(this));
        if (Build.VERSION.SDK_INT >= 34) startForeground(1, notification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        else startForeground(1, notification());
        if (intent == null || "STOP".equals(intent.getAction())) { stopSelf(); return START_NOT_STICKY; }
        if (running) return START_NOT_STICKY;
        int minutes = intent.getIntExtra("minutes", 30);
        if (minutes < 1 || minutes > 720 || !getSystemService(PowerManager.class).isInteractive()
                || !Session.begin(this, minutes, intent.getBooleanExtra("usb", false))) {
            Toast.makeText(this, Language.text(this, "Timer kon niet starten. Controleer de toestemming en scherminstellingen.", "Timer could not start. Check permission and display settings."), Toast.LENGTH_LONG).show();
            stopSelf(); return START_NOT_STICKY;
        }
        running = true;
        IntentFilter filter = new IntentFilter(Intent.ACTION_SCREEN_OFF); filter.addAction(Intent.ACTION_BATTERY_CHANGED);
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED);
        else registerReceiver(receiver, filter);
        registered = true;
        handler.post(tick);
        return START_NOT_STICKY;
    }
    @Override public void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        if (registered) unregisterReceiver(receiver);
        Session.restore(this); running = false;
        stopForeground(STOP_FOREGROUND_REMOVE); super.onDestroy();
    }
    @Override public IBinder onBind(Intent intent) { return null; }
}
