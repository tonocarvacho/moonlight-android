package com.limelight.streamlink;

import android.content.Context;

import com.limelight.nvstream.http.NvApp;
import com.limelight.nvstream.http.NvHTTP;
import com.limelight.utils.CacheHelper;

import org.xmlpull.v1.XmlPullParserException;

import java.io.IOException;
import java.io.StringReader;

/**
 * The app list Moonlight cached for a PC (written each time its app list is
 * shown), so a link can name an app without asking the PC first.
 */
final class CachedApps {
    private CachedApps() {}

    /** The cached app with that name (any case), or null if none is cached. */
    static NvApp find(Context context, String uuid, String name) {
        try {
            String raw = CacheHelper.readInputStreamToString(
                    CacheHelper.openCacheFileForInput(context.getCacheDir(), "applist", uuid));
            if (raw.isEmpty()) {
                return null;
            }
            for (NvApp app : NvHTTP.getAppListByReader(new StringReader(raw))) {
                if (app.getAppName().equalsIgnoreCase(name)) {
                    return app;
                }
            }
        } catch (IOException | XmlPullParserException e) {
            // No cache yet (the app list was never opened) or a broken one
        }
        return null;
    }
}
