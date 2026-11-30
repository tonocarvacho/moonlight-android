package com.limelight.streamlink;

import android.content.Context;
import android.content.Intent;

import com.limelight.Game;
import com.limelight.binding.PlatformBinding;
import com.limelight.nvstream.http.ComputerDetails;
import com.limelight.nvstream.http.NvHTTP;

import java.io.ByteArrayInputStream;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;

/** Quits the app running on the PC, like "Quit session" in the app list. */
final class PcQuit {
    private PcQuit() {}

    /** stream: the Game intent (where the PC is). Blocks: not on the main thread. */
    static void run(Context context, Intent stream) {
        try {
            byte[] cert = stream.getByteArrayExtra(Game.EXTRA_SERVER_CERT);
            X509Certificate serverCert = cert == null ? null : (X509Certificate)
                    CertificateFactory.getInstance("X.509").generateCertificate(new ByteArrayInputStream(cert));
            new NvHTTP(new ComputerDetails.AddressTuple(stream.getStringExtra(Game.EXTRA_HOST),
                    stream.getIntExtra(Game.EXTRA_PORT, NvHTTP.DEFAULT_HTTP_PORT)),
                    stream.getIntExtra(Game.EXTRA_HTTPS_PORT, 0),
                    stream.getStringExtra(Game.EXTRA_UNIQUEID), serverCert,
                    PlatformBinding.getCryptoProvider(context)).quitApp();
        } catch (Exception e) {
            e.printStackTrace(); // PC unreachable or app already gone: nothing to quit
        }
    }
}
