package com.limelight.streamlink;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;

import com.limelight.AppView;
import com.limelight.Game;
import com.limelight.PcView;
import com.limelight.R;
import com.limelight.ShortcutTrampoline;
import com.limelight.nvstream.http.ComputerDetails;
import com.limelight.nvstream.http.NvApp;
import com.limelight.utils.SpinnerDialog;

/**
 * Starts a stream from a link: moonlightfork://stream[?pc=NAME][&app=NAME].
 * Other apps (the notes app's ☰ → Stream PC) open it. It turns Tailscale on
 * when it's off and waits for the PC, then hands over to ShortcutTrampoline,
 * which polls the PC and starts the stream like a home screen shortcut does.
 * StreamSession ends it all when Moonlight leaves the screen. Docs/stream-link.md
 */
public class StreamLink extends Activity {
    private static final String DEFAULT_APP = "Desktop"; // Sunshine's: the whole desktop
    private static final long VPN_TIMEOUT_MS = 10000;
    private static final long PROBE_TIMEOUT_MS = 8000;

    private boolean shown, turnedTailscaleOn;
    private SpinnerDialog spinner;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Uri uri = getIntent().getData();
        String pcName = uri != null ? uri.getQueryParameter("pc") : null;
        String appName = uri != null ? uri.getQueryParameter("app") : null;

        ComputerDetails pc = Pcs.find(this, pcName);
        Intent next = pc != null
                ? streamIntent(pc, appName != null ? appName : DEFAULT_APP)
                : new Intent(this, PcView.class); // no single PC: let the user pick

        turnedTailscaleOn = !Tailscale.isOn(this) && Tailscale.connect(this);
        if (!turnedTailscaleOn) {
            handOver(next); // already on (or not installed): nothing to wait for
            return;
        }
        spinner = SpinnerDialog.displayDialog(this, getString(R.string.streamlink_tailscale_title),
                getString(R.string.streamlink_tailscale_message), true);
        VpnWait.await(this, VPN_TIMEOUT_MS, up -> new Thread(() -> {
            if (up && pc != null) {
                PcProbe.await(pc, PROBE_TIMEOUT_MS); // sets up the tunnel to the PC
            }
            runOnUiThread(() -> handOver(next));
        }, "StreamLink").start());
    }

    @Override protected void onStart() { super.onStart(); shown = true; }
    @Override protected void onStop() { super.onStop(); shown = false; }

    private void handOver(Intent next) {
        if (spinner != null) {
            spinner.dismiss();
        }
        if (isFinishing() || isDestroyed() || (turnedTailscaleOn && !shown)) {
            // Cancelled or left while waiting
            if (turnedTailscaleOn) Tailscale.disconnect(this);
            finish();
            return;
        }
        StreamSession.begin(this, shown, turnedTailscaleOn);
        // A fresh task: leaving the stream comes back to the app that opened the
        // link, not to a PC list left open in the background.
        next.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(next);
        finish();
    }

    /** Streams the app, or opens the PC's app list when it isn't known yet. */
    private Intent streamIntent(ComputerDetails pc, String appName) {
        Intent i = new Intent(this, ShortcutTrampoline.class);
        i.putExtra(AppView.UUID_EXTRA, pc.uuid);
        i.putExtra(AppView.NAME_EXTRA, pc.name);
        NvApp app = CachedApps.find(this, pc.uuid, appName);
        if (app != null) {
            i.putExtra(Game.EXTRA_APP_ID, String.valueOf(app.getAppId()));
            i.putExtra(Game.EXTRA_APP_NAME, app.getAppName());
            i.putExtra(Game.EXTRA_APP_HDR, app.isHdrSupported());
        }
        return i;
    }
}
