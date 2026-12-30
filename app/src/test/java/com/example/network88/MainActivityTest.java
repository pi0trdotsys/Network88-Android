package com.example.network88;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;
import static org.robolectric.util.ReflectionHelpers.ClassParameter.from;

import android.Manifest;
import android.content.res.Configuration;
import android.view.View;

import com.example.network88.speedtest.SpeedTestManager;
import com.example.network88.update.AppUpdater;
import com.example.network88.update.UpdateFeed;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowActivity;
import org.robolectric.shadows.ShadowAlertDialog;
import org.robolectric.shadows.ShadowLooper;
import org.robolectric.util.ReflectionHelpers;

import java.util.Collections;
import java.util.List;

/** The main screen must survive everything that can happen while a speed test is running. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 31)
public class MainActivityTest {

    private final String realServer = SpeedTestManager.server;

    @Before
    public void useNoServer() {
        SpeedTestManager.server = "http://localhost:1"; // Refuses connections; a test still runs its full time.
    }

    @After
    public void restoreServer() {
        SpeedTestManager.server = realServer;
    }

    @Test
    public void closingTheScreenDuringATestDoesNotCrash() throws Exception {
        ActivityController<MainActivity> screen = openAndStartTest();

        screen.pause().stop().destroy();

        letTheSpeedTestReport();
    }

    @Test
    public void rotatingDuringATestKeepsItRunning() throws Exception {
        ActivityController<MainActivity> screen = openAndStartTest();
        MainActivity activity = screen.get();
        Configuration landscape = new Configuration(activity.getResources().getConfiguration());
        landscape.orientation = Configuration.ORIENTATION_LANDSCAPE;

        screen.configurationChange(landscape);

        letTheSpeedTestReport();
        assertSame("the same screen stays", activity, screen.get());
        assertFalse("the test is still running", runButton(screen).isEnabled());
        screen.pause().stop().destroy();
    }

    /** The oldest version the app supports. It cannot read the animated splash icon, so it gets a still one. */
    @Test
    @Config(sdk = 21)
    public void opensOnAndroid50() {
        ActivityController<MainActivity> screen = Robolectric.buildActivity(MainActivity.class).setup();

        assertEquals(View.VISIBLE, screen.get().findViewById(R.id.runButton).getVisibility());
        screen.pause().stop().destroy();
    }

    /** Notification channels exist since Android 8.0, the app supports older versions. */
    @Test
    @Config(sdk = 25)
    public void opensOnAndroid71() {
        ActivityController<MainActivity> screen = Robolectric.buildActivity(MainActivity.class).setup();

        assertEquals(View.VISIBLE, screen.get().findViewById(R.id.updatesButton).getVisibility());
        screen.pause().stop().destroy();
    }

    /** Only the updates are missing there: a new version could be found, but not downloaded. */
    @Test
    @Config(sdk = 24)
    public void opensOnAndroid70WithoutUpdates() {
        ActivityController<MainActivity> screen = Robolectric.buildActivity(MainActivity.class).setup();

        assertEquals(View.GONE, screen.get().findViewById(R.id.updatesButton).getVisibility());
        screen.pause().stop().destroy();
    }

    /** Since Android 13 the result can be shown as a notification only when the app has asked for it. */
    @Test
    @Config(sdk = 33)
    public void asksForNotificationsWhenATestStartsOnAndroid13() throws Exception {
        ActivityController<MainActivity> screen = openAndStartTest();

        ShadowActivity.PermissionsRequest question = shadowOf(screen.get()).getLastRequestedPermission();
        assertNotNull("the app has asked", question);
        assertEquals(Manifest.permission.POST_NOTIFICATIONS, question.requestedPermissions[0]);
        screen.pause().stop().destroy();
        letTheSpeedTestReport();
    }

    /** A second refusal would be final for Android, and the question about new versions would then lead nowhere. */
    @Test
    @Config(sdk = 33)
    public void doesNotAskAgainAfterARefusal() throws Exception {
        shadowOf(RuntimeEnvironment.getApplication().getPackageManager())
                .setShouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS, true);

        ActivityController<MainActivity> screen = openAndStartTest();

        assertNull("the app has not asked", shadowOf(screen.get()).getLastRequestedPermission());
        screen.pause().stop().destroy();
        letTheSpeedTestReport();
    }

    /** The download would spoil the result, and the installation closes the app. */
    @Test
    public void aTestDoesNotStartWhileAnUpdateIsComingDown() {
        ActivityController<MainActivity> screen = Robolectric.buildActivity(MainActivity.class).setup();
        AppUpdater.State before = AppUpdater.state();
        setUpdateState(ReflectionHelpers.callConstructor(AppUpdater.State.class,
                from(AppUpdater.Phase.class, AppUpdater.Phase.DOWNLOADING), from(UpdateFeed.Release.class, null),
                from(List.class, Collections.emptyList()), from(int.class, 40), from(AppUpdater.Problem.class, null)));
        try {
            runButton(screen).performClick();

            assertTrue("no test has started", runButton(screen).isEnabled());
            assertTrue("the update window is open", ShadowAlertDialog.getLatestAlertDialog().isShowing());
        } finally {
            setUpdateState(before);
            screen.pause().stop().destroy();
        }
    }

    private static void setUpdateState(AppUpdater.State state) {
        ReflectionHelpers.setStaticField(AppUpdater.class, "state", state);
    }

    private static ActivityController<MainActivity> openAndStartTest() {
        ActivityController<MainActivity> screen = Robolectric.buildActivity(MainActivity.class).setup();
        runButton(screen).performClick();
        assertFalse("the test has started", runButton(screen).isEnabled());
        return screen;
    }

    private static View runButton(ActivityController<MainActivity> screen) {
        return screen.get().findViewById(R.id.runButton);
    }

    /** The test measures on its own threads and reports to the main one, so give both a second. */
    private static void letTheSpeedTestReport() throws InterruptedException {
        for (int i = 0; i < 20; i++) {
            Thread.sleep(50);
            ShadowLooper.idleMainLooper();
        }
    }
}
