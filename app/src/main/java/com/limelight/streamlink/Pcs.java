package com.limelight.streamlink;

import android.content.Context;

import com.limelight.computers.ComputerDatabaseManager;
import com.limelight.nvstream.http.ComputerDetails;

/** Picks the PC a link streams from, out of Moonlight's saved PCs. */
final class Pcs {
    private Pcs() {}

    /** The PC with that name, or else the only paired PC, or null. */
    static ComputerDetails find(Context context, String name) {
        ComputerDatabaseManager db = new ComputerDatabaseManager(context);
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
}
