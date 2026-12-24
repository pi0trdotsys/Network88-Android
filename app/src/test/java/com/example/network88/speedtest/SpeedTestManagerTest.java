package com.example.network88.speedtest;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowLooper;

import java.util.ArrayList;
import java.util.List;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 31)
public class SpeedTestManagerTest {

    private final String realServer = SpeedTestManager.server;
    private final List<String> reports = new ArrayList<>();
    private final SpeedTestManager.Listener listener = new SpeedTestManager.Listener() {
        @Override
        public void onProgress(SpeedTestManager.Phase phase, float percent, double mbps) {
            reports.add("progress");
        }

        @Override
        public void onFinished(double downloadMbps, double uploadMbps) {
            reports.add("finished");
        }

        @Override
        public void onError(SpeedTestManager.Phase phase, SpeedTestManager.Problem problem) {
            reports.add("error: " + problem);
        }
    };

    @Before
    public void useNoServer() {
        SpeedTestManager.server = "http://localhost:1";
    }

    @After
    public void restoreServer() {
        SpeedTestManager.server = realServer;
    }

    @Test
    public void reportsProgressAndNothingMoreAfterShutdown() throws Exception {
        SpeedTestManager manager = new SpeedTestManager();
        manager.start(listener);
        Thread.sleep(500);
        ShadowLooper.idleMainLooper();
        assertFalse("progress is reported", reports.isEmpty());

        reports.clear();
        Thread.sleep(500); // These reports still wait for the main thread when the test is stopped.
        manager.shutdown();
        Thread.sleep(500);
        ShadowLooper.idleMainLooper();

        assertEquals(new ArrayList<String>(), reports);
    }
}
