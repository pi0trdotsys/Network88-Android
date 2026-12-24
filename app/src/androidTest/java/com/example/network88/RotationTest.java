package com.example.network88;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.res.Configuration;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.junit.runner.RunWith;

/** Rotates a real screen in the middle of a real speed test. Needs an unlocked phone with internet access. */
@RunWith(AndroidJUnit4.class)
public class RotationTest {

    private final Instrumentation instrumentation = InstrumentationRegistry.getInstrumentation();

    @Test
    public void aRunningTestSurvivesRotation() throws Exception {
        Activity activity = instrumentation.startActivitySync(
                new Intent(instrumentation.getTargetContext(), MainActivity.class)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        instrumentation.runOnMainSync(() -> activity.findViewById(R.id.runButton).performClick());
        Thread.sleep(2_000);

        rotate(activity, ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
        assertEquals(Configuration.ORIENTATION_LANDSCAPE, activity.getResources().getConfiguration().orientation);
        rotate(activity, ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);

        assertFalse("the screen was not closed", activity.isDestroyed());
        assertFalse("the test is still running", activity.findViewById(R.id.runButton).isEnabled());

        for (int i = 0; i < 60 && !activity.findViewById(R.id.runButton).isEnabled(); i++) {
            Thread.sleep(500);
        }
        assertTrue("the test has finished", activity.findViewById(R.id.runButton).isEnabled());
        instrumentation.runOnMainSync(activity::finish);
    }

    private void rotate(Activity activity, int orientation) throws InterruptedException {
        instrumentation.runOnMainSync(() -> activity.setRequestedOrientation(orientation));
        Thread.sleep(1_500);
    }
}
