package nl.pixel.screentimer;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.View;
import android.widget.*;

public class MainActivity extends Activity {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private TextView status;
    private EditText minutes;
    private CheckBox usb;
    private Button start;
    private int pendingMinutes;
    private boolean pendingUsb;
    private String tr(String nl, String en) { return Language.text(this, nl, en); }
    private final Runnable refresh = new Runnable() {
        public void run() {
            boolean active = Session.active(MainActivity.this);
            status.setText(active ? (Session.remaining(MainActivity.this) > 0
                    ? tr("Scherm blijft aan\n", "Screen stays on\n") + Session.time(Session.remaining(MainActivity.this))
                    : tr("Herstellen van schermtimeout…", "Restoring screen timeout…")) :
                    tr("Klaar om te starten", "Ready to start"));
            start.setEnabled(!active);
            handler.postDelayed(this, 250);
        }
    };
    private int dp(int value) { return (int)(value * getResources().getDisplayMetrics().density); }
    private TextView text(String value, int size) {
        TextView t = new TextView(this); t.setText(value); t.setTextSize(size);
        t.setTextColor(Color.rgb(233, 239, 247)); t.setPadding(0, dp(10), 0, dp(10)); return t;
    }
    private Button button(String value, LinearLayout parent, View.OnClickListener action) {
        Button b = new Button(this); b.setText(value); b.setOnClickListener(action); parent.addView(b); return b;
    }
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        if (state != null) {
            pendingMinutes = state.getInt("pendingMinutes"); pendingUsb = state.getBoolean("pendingUsb");
        }
        getWindow().setStatusBarColor(Color.rgb(15, 23, 42));
        getWindow().setNavigationBarColor(Color.rgb(15, 23, 42));
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        LinearLayout root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(24), dp(28), dp(24), dp(28)); root.setBackgroundColor(Color.rgb(15, 23, 42));
        scroll.addView(root); setContentView(scroll);
        LinearLayout languages = new LinearLayout(this); root.addView(languages);
        for (String code : new String[]{"nl", "en"}) {
            Button language = button(code.toUpperCase(java.util.Locale.ROOT), languages, v -> {
                Session.prefs(this).edit().putString("language", code).apply();
                remember(); recreate();
            });
            language.setEnabled(!code.equals(Language.get(this)));
        }
        root.addView(text(tr("Schermtimer", "Screen Timer"), 32));
        root.addView(text(tr("Houd je Pixel wakker, ook wanneer je andere apps gebruikt.", "Keep your Pixel awake while using any app."), 17));
        status = text("", 26); root.addView(status);
        root.addView(text(tr("Hoeveel minuten? (1–720)", "How many minutes? (1–720)"), 16));
        minutes = new EditText(this); minutes.setTextColor(Color.WHITE);
        minutes.setInputType(android.text.InputType.TYPE_CLASS_NUMBER); minutes.setSingleLine(true);
        minutes.setText(Session.prefs(this).getString("durationInput", "30")); root.addView(minutes);
        LinearLayout presets = new LinearLayout(this); root.addView(presets);
        for (final int n : new int[]{15, 30, 60}) {
            Button b = button(n + " min", presets, v -> minutes.setText(Integer.toString(n)));
            b.setLayoutParams(new LinearLayout.LayoutParams(0, dp(56), 1));
        }
        usb = new CheckBox(this); usb.setText(tr("Stop bij wegvallen van USB-voeding", "Stop when USB power disconnects"));
        usb.setChecked(Session.prefs(this).getBoolean("usbInput", false));
        usb.setTextColor(Color.WHITE); root.addView(usb);
        root.addView(text(tr("Zonder vinkje blijft de timer ook zonder kabel actief. USB-voeding kan van een computer of oplader komen.", "Leave unchecked to keep running without a cable. USB power can come from a computer or charger."), 14));
        button(tr("Toestemming voor schermtimeout", "Allow screen timeout changes"), root, v -> startActivity(new Intent(
                Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:" + getPackageName()))));
        start = button(tr("Start schermtimer", "Start screen timer"), root, v -> {
            int duration;
            try { duration = Integer.parseInt(minutes.getText().toString()); }
            catch (NumberFormatException e) { duration = 0; }
            if (duration < 1 || duration > 720) { minutes.setError(tr("Kies 1 tot 720 minuten", "Choose 1 to 720 minutes")); return; }
            remember(); pendingMinutes = duration; pendingUsb = usb.isChecked();
            if (!Settings.System.canWrite(this)) {
                Toast.makeText(this, tr("Sta wijzigen toe en ga terug; de timer start daarna.", "Allow changes and return; the timer will then start."), Toast.LENGTH_LONG).show();
                startActivity(new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:" + getPackageName())));
            } else beginPending();
        });
        button(tr("Stop en herstel schermtimeout", "Stop and restore screen timeout"), root, v -> {
            pendingMinutes = 0;
            stopService(new Intent(this, TimerService.class));
            if (!Session.restore(this)) Toast.makeText(this, tr("Geef opnieuw toestemming en druk op Stop om te herstellen.", "Grant permission again and press Stop to restore."), Toast.LENGTH_LONG).show();
        });
        root.addView(text(tr("De aan-uitknop blijft werken en stopt de sessie. De app ontgrendelt je telefoon niet. Na de timer geldt weer je normale schermtimeout; het scherm wordt niet geforceerd uitgezet.", "The power button still works and stops the session. This app does not unlock your phone. After the timer, your normal screen timeout applies; the screen is not forcibly turned off."), 14));
        root.addView(text(tr("Na geforceerd stoppen: open de app opnieuw om je vorige timeout te herstellen. Werk- of beheerde telefoons kunnen een maximale timeout afdwingen.", "After a force stop, reopen the app to restore your previous timeout. Managed phones may enforce a maximum timeout."), 14));
    }
    private void remember() {
        if (minutes != null && usb != null) Session.prefs(this).edit().putString("durationInput", minutes.getText().toString()).putBoolean("usbInput", usb.isChecked()).apply();
    }
    private void beginPending() {
        if (pendingMinutes == 0) return;
        Intent intent = new Intent(this, TimerService.class).putExtra("minutes", pendingMinutes).putExtra("usb", pendingUsb);
        pendingMinutes = 0;
        try { startForegroundService(intent); }
        catch (RuntimeException e) { android.util.Log.e("ScreenTimer", "Service start failed", e); Toast.makeText(this, tr("Starten mislukt: ", "Could not start: ") + e.getMessage(), Toast.LENGTH_LONG).show(); }
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
    }
    @Override public void onSaveInstanceState(Bundle state) {
        state.putInt("pendingMinutes", pendingMinutes); state.putBoolean("pendingUsb", pendingUsb);
        remember(); super.onSaveInstanceState(state);
    }
    @Override public void onResume() {
        super.onResume();
        if (!TimerService.running && Session.active(this)) Session.restore(this);
        if (pendingMinutes > 0) {
            if (Settings.System.canWrite(this)) beginPending();
            else pendingMinutes = 0;
        }
        handler.removeCallbacks(refresh);
        handler.post(refresh);
    }
    @Override public void onPause() { remember(); handler.removeCallbacks(refresh); super.onPause(); }
}
