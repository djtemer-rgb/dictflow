package app.recflow;

import android.content.SharedPreferences;
import java.util.Locale;

final class Ui {
    private static volatile boolean english;
    static void load(SharedPreferences prefs) {
        english = "en".equals(prefs.getString("uiLanguage", Locale.getDefault().getLanguage().equals("ru") ? "ru" : "en"));
    }
    static String t(String ru, String en) { return english ? en : ru; }
}
