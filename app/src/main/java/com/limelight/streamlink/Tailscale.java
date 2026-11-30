package com.limelight.streamlink;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;

/**
 * Turns the Tailscale app's VPN on and off through its automation entry points
 * (the same ones Tasker and Samsung Routines use). Docs/stream-link.md
 */
final class Tailscale {
    private static final String PACKAGE = "com.tailscale.ipn";
    private static final String CONNECT = PACKAGE + ".CONNECT_VPN";
    private static final String DISCONNECT = PACKAGE + ".DISCONNECT_VPN";

    private Tailscale() {}

    /** True when a VPN (Tailscale) carries the phone's traffic. */
    static boolean isOn(Context context) {
        ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        for (Network n : cm.getAllNetworks()) {
            NetworkCapabilities caps = cm.getNetworkCapabilities(n);
            if (caps != null && caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Asks Tailscale to connect: its no-UI automation screen (newer versions;
     * an activity reliably wakes a stopped Tailscale, and we're in front now),
     * else its receiver (older ones). False when Tailscale isn't installed.
     */
    static boolean connect(Activity activity) {
        try {
            activity.startActivity(new Intent(CONNECT).setPackage(PACKAGE));
            return true;
        } catch (ActivityNotFoundException | SecurityException e) {
            // No automation screen: the receiver
        }
        try {
            activity.getPackageManager().getPackageInfo(PACKAGE, 0);
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
        activity.sendBroadcast(receiver(CONNECT));
        return true;
    }

    /** Asks Tailscale to disconnect: a broadcast, which works from the background. */
    static void disconnect(Context context) {
        context.sendBroadcast(receiver(DISCONNECT));
    }

    private static Intent receiver(String action) {
        return new Intent(action)
                .setComponent(new ComponentName(PACKAGE, PACKAGE + ".IPNReceiver"))
                .addFlags(Intent.FLAG_INCLUDE_STOPPED_PACKAGES);
    }
}
