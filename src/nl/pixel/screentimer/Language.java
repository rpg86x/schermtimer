package nl.pixel.screentimer;
import android.content.Context;
final class Language {
    static String get(Context c) { return Session.prefs(c).getString("language", "nl"); }
    static String text(Context c, String nl, String en) { return "en".equals(get(c)) ? en : nl; }
}
