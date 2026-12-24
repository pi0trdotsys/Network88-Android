package com.example.network88;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.content.res.Resources;

import androidx.annotation.NonNull;

import java.util.Locale;

/** The language of the app: Polish on a Polish phone and English on any other, unless the user chose one. */
final class AppLanguage {

    static final String SYSTEM = "system";
    static final String POLISH = "pl";
    static final String ENGLISH = "en";

    private static final String PREFS = "language";
    private static final String KEY = "choice";

    private AppLanguage() {}

    static String choice(@NonNull Context context) {
        return prefs(context).getString(KEY, SYSTEM);
    }

    static void choose(@NonNull Context context, @NonNull String choice) {
        prefs(context).edit().putString(KEY, choice).apply();
    }

    static boolean isPolish(@NonNull Context context) {
        return isPolish(choice(context), phoneLocale().getLanguage());
    }

    static boolean isPolish(@NonNull String choice, @NonNull String phone) {
        return POLISH.equals(SYSTEM.equals(choice) ? phone : choice);
    }

    /** Give it to {@code super.attachBaseContext()}, so that the whole screen speaks the chosen language. */
    static Context wrap(@NonNull Context base) {
        Configuration language = new Configuration();
        language.fontScale = 0; // Not set, so that the size of the letters still comes from the phone.
        language.setLocale(locale(base));
        return base.createConfigurationContext(language);
    }

    /** For dates. An English phone keeps its own kind of English. */
    private static Locale locale(Context context) {
        if (isPolish(context)) {
            return new Locale(POLISH, "PL");
        }
        Locale phone = phoneLocale();
        return ENGLISH.equals(phone.getLanguage()) ? phone : Locale.US;
    }

    /** One decimal place, with a comma in Polish and a point in English. */
    static String decimal(@NonNull Context context, double value) {
        return format(context, "%.1f", value);
    }

    static String whole(@NonNull Context context, double value) {
        return format(context, "%.0f", value);
    }

    private static String format(Context context, String pattern, double value) {
        return String.format(isPolish(context) ? new Locale(POLISH, "PL") : Locale.US, pattern, value);
    }

    /** The first language of the phone itself, not the one that this app was given. */
    @SuppressWarnings("deprecation")
    private static Locale phoneLocale() {
        return Resources.getSystem().getConfiguration().locale;
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
