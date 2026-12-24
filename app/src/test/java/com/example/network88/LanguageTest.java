package com.example.network88;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Notification;
import android.app.NotificationManager;
import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.RecyclerView;

import com.example.network88.data.HistoryRepository;
import com.example.network88.data.Measurement;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;
import org.robolectric.shadows.ShadowLooper;
import org.robolectric.util.ReflectionHelpers;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/** The app follows the phone, or the choice made in it, and old results are shown in both languages. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 31)
public class LanguageTest {

    /** Written by version 2.1, which was only in English. */
    private static final String OLD_HISTORY = "[{\"timestamp\": 1751800200000, \"downloadMbps\": 94.2,"
            + " \"uploadMbps\": 12.7, \"pingMs\": 24, \"ipAddress\": \"192.168.0.14\", \"subnetMask\": \"255.255.255.0\"}]";

    private Context app;

    @Before
    public void writeOldHistory() throws Exception {
        app = RuntimeEnvironment.getApplication();
        Files.write(new File(app.getFilesDir(), "measurements.json").toPath(), OLD_HISTORY.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    public void onlyAPolishPhoneOrAChoiceGivesPolish() {
        assertTrue(AppLanguage.isPolish("system", "pl"));
        assertFalse(AppLanguage.isPolish("system", "en"));
        assertFalse(AppLanguage.isPolish("system", "de"));
        assertTrue(AppLanguage.isPolish("pl", "en"));
        assertFalse(AppLanguage.isPolish("en", "pl"));
    }

    @Test
    @Config(qualifiers = "pl")
    public void aPolishPhoneShowsPolish() {
        MainActivity screen = Robolectric.buildActivity(MainActivity.class).setup().get();

        assertEquals("Powtórz test", text(screen, R.id.runButton));
        assertEquals("94,2", text(screen, R.id.textDownloadValue));
        assertTrue(text(screen, R.id.textStatus), text(screen, R.id.textStatus).startsWith("Ostatni wynik · 6 lip"));
    }

    @Test
    @Config(qualifiers = "de")
    public void anyOtherPhoneShowsEnglish() {
        MainActivity screen = Robolectric.buildActivity(MainActivity.class).setup().get();

        assertEquals("Run test again", text(screen, R.id.runButton));
        assertEquals("94.2", text(screen, R.id.textDownloadValue));
        assertTrue(text(screen, R.id.textStatus), text(screen, R.id.textStatus).startsWith("Last result · Jul 6"));
    }

    @Test
    @Config(sdk = {23, 31}, qualifiers = "en")
    public void theChoiceIsRememberedAndChangesTheScreenAtOnce() {
        ActivityController<MainActivity> controller = Robolectric.buildActivity(MainActivity.class).setup();
        controller.get().findViewById(R.id.languageButton).performClick();
        AlertDialog dialog =
                (AlertDialog) ShadowDialog.getLatestDialog();
        assertEquals(0, dialog.getListView().getCheckedItemPosition());

        dialog.getListView().performItemClick(null, 1, 1);
        ShadowLooper.idleMainLooper();

        assertEquals("pl", AppLanguage.choice(app));
        assertEquals("Powtórz test", text(controller.get(), R.id.runButton));
        assertEquals("Powtórz test", text(Robolectric.buildActivity(MainActivity.class).setup().get(), R.id.runButton));
    }

    @Test
    @Config(qualifiers = "en")
    public void oldHistoryIsShownInBothLanguages() {
        assertEquals("94.2 Mbps", historyText(R.id.itemDownload));
        assertEquals("IP 192.168.0.14 · Mask 255.255.255.0", historyText(R.id.itemIp));

        AppLanguage.choose(app, AppLanguage.POLISH);

        assertEquals("94,2 Mb/s", historyText(R.id.itemDownload));
        assertEquals("IP 192.168.0.14 · Maska 255.255.255.0", historyText(R.id.itemIp));
        Measurement same = new HistoryRepository(app).load().get(0);
        assertEquals("the file is not changed", 94.2, same.getDownloadMbps(), 0);
    }

    @Test
    @Config(qualifiers = "en")
    public void theNotificationSpeaksTheChosenLanguage() {
        AppLanguage.choose(app, AppLanguage.POLISH);
        MainActivity screen = Robolectric.buildActivity(MainActivity.class).setup().get();

        ReflectionHelpers.callInstanceMethod(screen, "sendNotification",
                ReflectionHelpers.ClassParameter.from(double.class, 94.2),
                ReflectionHelpers.ClassParameter.from(double.class, 18.6),
                ReflectionHelpers.ClassParameter.from(double.class, 12.0));

        NotificationManager manager = (NotificationManager) screen.getSystemService(Context.NOTIFICATION_SERVICE);
        Notification notification = manager.getActiveNotifications()[0].getNotification();
        assertEquals("🚀 Szybkie połączenie", notification.extras.getCharSequence(Notification.EXTRA_TITLE).toString());
        assertEquals("↓ 94,2  ·  ↑ 18,6 Mb/s  ·  12 ms", notification.extras.getCharSequence(Notification.EXTRA_TEXT).toString());
    }

    private String historyText(int id) {
        HistoryActivity screen = Robolectric.buildActivity(HistoryActivity.class).setup().get();
        RecyclerView list = screen.findViewById(R.id.recyclerHistory);
        RecyclerView.Adapter<?> adapter = list.getAdapter();
        return bind(adapter, list, id);
    }

    private static <T extends RecyclerView.ViewHolder> String bind(RecyclerView.Adapter<T> adapter, ViewGroup list, int id) {
        T holder = adapter.createViewHolder(list, 0);
        adapter.bindViewHolder(holder, 0);
        return ((TextView) holder.itemView.findViewById(id)).getText().toString();
    }

    private static String text(MainActivity screen, int id) {
        View view = screen.findViewById(id);
        return ((TextView) view).getText().toString();
    }
}
