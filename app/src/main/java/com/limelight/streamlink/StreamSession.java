package com.limelight.streamlink;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.Application;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import com.limelight.Game;

/**
 * A stream opened by the link lasts while Moonlight is on screen. Once none of
 * its screens is (back to the notes app, home, another app), it ends it all:
 * quits the app on the PC (the session, not just the stream), turns Tailscale
 * off if the link turned it on, and closes Moonlight (gone from recents).
 * Watches activities only: upstream's Game is untouched. Docs/stream-link.md
 */
final class StreamSession implements Application.ActivityLifecycleCallbacks {
    private static StreamSession current;

    private final Application app;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final boolean turnedTailscaleOn;
    private int started; // Moonlight screens on screen (started, not stopped)
    private Intent game; // the stream's intent: where the PC is, to quit its app

    private StreamSession(Application app, boolean turnedTailscaleOn) {
        this.app = app;
        this.turnedTailscaleOn = turnedTailscaleOn;
    }

    /** Call from the link's screen right before it starts the next one; shown: it is on screen. */
    static void begin(Activity link, boolean shown, boolean turnedTailscaleOn) {
        if (current != null) {
            current.app.unregisterActivityLifecycleCallbacks(current);
        }
        current = new StreamSession(link.getApplication(), turnedTailscaleOn);
        current.started = shown ? 1 : 0;
        current.app.registerActivityLifecycleCallbacks(current);
    }

    @Override
    public void onActivityStarted(Activity a) {
        started++;
        if (a instanceof Game) {
            game = a.getIntent();
        }
    }

    @Override
    public void onActivityStopped(Activity a) {
        // After the stopping screen's own onStop (Game ends the stream there),
        // and only if nothing came back on screen meanwhile.
        if (--started == 0) {
            main.post(() -> {
                if (started == 0 && current == this) end();
            });
        }
    }

    private void end() {
        app.unregisterActivityLifecycleCallbacks(this);
        current = null;
        final Intent stream = game;
        new Thread(() -> {
            if (stream != null) {
                PcQuit.run(app, stream); // over Tailscale: before turning it off
            }
            if (turnedTailscaleOn) {
                Tailscale.disconnect(app);
            }
        }, "StreamSession").start();

        ActivityManager am = (ActivityManager) app.getSystemService(Context.ACTIVITY_SERVICE);
        for (ActivityManager.AppTask task : am.getAppTasks()) {
            task.finishAndRemoveTask();
        }
    }

    @Override public void onActivityCreated(Activity a, Bundle b) {}
    @Override public void onActivityResumed(Activity a) {}
    @Override public void onActivityPaused(Activity a) {}
    @Override public void onActivitySaveInstanceState(Activity a, Bundle b) {}
    @Override public void onActivityDestroyed(Activity a) {}
}
