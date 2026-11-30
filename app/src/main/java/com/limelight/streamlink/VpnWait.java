package com.limelight.streamlink;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;
import android.os.Handler;
import android.os.Looper;

/** Waits for a VPN (Tailscale) to come up. Docs/stream-link.md */
final class VpnWait extends ConnectivityManager.NetworkCallback {
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ConnectivityManager cm;
    private final Done onDone;
    private boolean done;

    interface Done {
        void run(boolean up);
    }

    /** Runs onDone (main thread) once a VPN is up (up: true) or after timeoutMs (false). */
    static void await(Context context, long timeoutMs, Done onDone) {
        ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        VpnWait wait = new VpnWait(cm, onDone);
        wait.main.postDelayed(() -> wait.finish(false), timeoutMs);
        cm.registerNetworkCallback(new NetworkRequest.Builder()
                .addTransportType(NetworkCapabilities.TRANSPORT_VPN)
                .removeCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
                .build(), wait);
    }

    private VpnWait(ConnectivityManager cm, Done onDone) {
        this.cm = cm;
        this.onDone = onDone;
    }

    @Override
    public void onAvailable(Network network) {
        main.post(() -> finish(true));
    }

    private void finish(boolean up) {
        if (done) return;
        done = true;
        main.removeCallbacksAndMessages(null);
        try {
            cm.unregisterNetworkCallback(this);
        } catch (IllegalArgumentException ignored) {
            // Never registered
        }
        onDone.run(up);
    }
}
