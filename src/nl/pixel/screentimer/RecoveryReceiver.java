package nl.pixel.screentimer;
import android.content.*;
public class RecoveryReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        if (Intent.ACTION_BOOT_COMPLETED.equals(i.getAction())) Session.restore(c);
    }
}
