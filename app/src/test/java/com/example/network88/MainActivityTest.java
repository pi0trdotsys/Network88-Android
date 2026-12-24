package com.example.network88;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;

import android.content.res.Configuration;
import android.view.View;

import com.example.network88.speedtest.SpeedTestManager;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowLooper;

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

    /** Notification channels exist since Android 8.0, the app supports older versions. */
    @Test
    @Config(sdk = 25)
    public void opensOnAndroid71() {
        Robolectric.buildActivity(MainActivity.class).setup().pause().stop().destroy();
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
