package nl.pixel.screentimer;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.SystemClock;
import android.provider.Settings;

final class Session {
    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("session", 0); }
    static long remaining(Context c) {
        return Math.max(0, prefs(c).getLong("end", 0) - SystemClock.elapsedRealtime());
    }
    static boolean active(Context c) { return prefs(c).getBoolean("active", false); }
    static boolean begin(Context c, int minutes, boolean usb) {
        if (!Settings.System.canWrite(c)) return false;
        if (active(c) && !restore(c)) return false;
        int original = Settings.System.getInt(c.getContentResolver(), Settings.System.SCREEN_OFF_TIMEOUT, 30000);
        // A finite timeout also provides a fallback if Android force-stops the process.
        int applied = Math.max(original, (minutes + 1) * 60000);
        if (!prefs(c).edit().putInt("original", original).putInt("applied", applied)
                .putBoolean("usb", usb).putLong("end", SystemClock.elapsedRealtime() + minutes * 60000L)
                .putBoolean("active", true).commit()) return false;
        try {
            if (Settings.System.putInt(c.getContentResolver(), Settings.System.SCREEN_OFF_TIMEOUT, applied)) return true;
        } catch (RuntimeException ignored) { }
        restore(c);
        return false;
    }
    static boolean restore(Context c) {
        if (!active(c)) return true;
        try {
            int current = Settings.System.getInt(c.getContentResolver(), Settings.System.SCREEN_OFF_TIMEOUT, -1);
            if (current == prefs(c).getInt("applied", -2)) {
                if (!Settings.System.canWrite(c)) return false;
                if (!Settings.System.putInt(c.getContentResolver(), Settings.System.SCREEN_OFF_TIMEOUT,
                        prefs(c).getInt("original", 30000))) return false;
            }
            return prefs(c).edit().putBoolean("active", false).commit();
        } catch (RuntimeException e) { return false; }
    }
    static String time(long millis) {
        long seconds = (millis + 999) / 1000;
        return String.format(java.util.Locale.ROOT, "%02d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60);
    }
}
