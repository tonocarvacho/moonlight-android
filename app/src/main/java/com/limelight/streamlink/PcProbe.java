package com.limelight.streamlink;

import com.limelight.nvstream.http.ComputerDetails;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * Waits until the PC answers on one of its saved addresses. Right after
 * Tailscale connects, the tunnel to the PC is still being set up: probing
 * first sets it up and keeps Moonlight's first poll from calling the PC
 * offline. Docs/stream-link.md
 */
final class PcProbe {
    private static final int TRY_MS = 1500;

    private PcProbe() {}

    /** Blocks (not on the main thread) until a reply or timeoutMs; true if the PC answered. */
    static boolean await(ComputerDetails pc, long timeoutMs) {
        List<ComputerDetails.AddressTuple> addresses = new ArrayList<>();
        for (ComputerDetails.AddressTuple a : new ComputerDetails.AddressTuple[] {
                pc.manualAddress, pc.localAddress, pc.remoteAddress, pc.ipv6Address }) {
            if (a != null && a.address != null) {
                addresses.add(a);
            }
        }
        if (addresses.isEmpty()) {
            return false;
        }

        long deadline = System.currentTimeMillis() + timeoutMs;
        CountDownLatch answered = new CountDownLatch(1);
        for (ComputerDetails.AddressTuple a : addresses) {
            Thread t = new Thread(() -> {
                while (answered.getCount() > 0 && System.currentTimeMillis() < deadline) {
                    if (reachable(a)) {
                        answered.countDown();
                        return;
                    }
                }
            }, "PcProbe");
            t.setDaemon(true);
            t.start();
        }
        try {
            return answered.await(timeoutMs, TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    private static boolean reachable(ComputerDetails.AddressTuple a) {
        long start = System.currentTimeMillis();
        try (Socket s = new Socket()) {
            s.connect(new InetSocketAddress(a.address, a.port), TRY_MS);
            return true;
        } catch (IOException e) {
            // Refused or unreachable at once: don't spin, wait out the try
            long left = TRY_MS - (System.currentTimeMillis() - start);
            if (left > 0) {
                try {
                    Thread.sleep(left);
                } catch (InterruptedException ignored) {
                    Thread.currentThread().interrupt();
                }
            }
            return false;
        }
    }
}
