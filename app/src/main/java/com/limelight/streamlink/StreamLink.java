package com.limelight.streamlink;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;

import com.limelight.AppView;
import com.limelight.Game;
import com.limelight.PcView;
import com.limelight.ShortcutTrampoline;
import com.limelight.computers.ComputerDatabaseManager;
import com.limelight.nvstream.http.ComputerDetails;
import com.limelight.nvstream.http.NvApp;

/**
 * Starts a stream from a link: moonlightfork://stream[?pc=NAME][&app=NAME].
 * Other apps (the notes app's ☰ → Stream PC) open it. It picks the PC and
 * the app, then hands over to ShortcutTrampoline, which wakes and polls the
 * PC and starts the stream like a home screen shortcut does.
 * Docs/stream-link.md
 */
public class StreamLink extends Activity {
    // Sunshine's built-in app: the whole desktop.
    private static final String DEFAULT_APP = "Desktop";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Uri uri = getIntent().getData();
        String pcName = uri != null ? uri.getQueryParameter("pc") : null;
        String appName = uri != null ? uri.getQueryParameter("app") : null;

        ComputerDetails pc = findPc(pcName);
        Intent next = pc != null
                ? streamIntent(pc, appName != null ? appName : DEFAULT_APP)
                : new Intent(this, PcView.class); // no single PC: let the user pick

        // A fresh task: leaving the stream comes back to the app that opened the
        // link, not to a PC list left open in the background.
        next.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(next);
        finish();
    }

    /** The PC with that name, or else the only paired PC, or null. */
    private ComputerDetails findPc(String name) {
        ComputerDatabaseManager db = new ComputerDatabaseManager(this);
        try {
            if (name != null) {
                return db.getComputerByName(name);
            }
            ComputerDetails paired = null;
            for (ComputerDetails pc : db.getAllComputers()) {
                if (pc.serverCert == null) {
                    continue; // never paired
                }
                if (paired != null) {
                    return null; // more than one: ask
                }
                paired = pc;
            }
            return paired;
        } finally {
            db.close();
        }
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
