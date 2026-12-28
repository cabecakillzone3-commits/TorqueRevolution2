package br.com.torqueevolution.data;

import android.content.res.AssetManager;
import org.json.JSONArray;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Loads the decoded J1939 definitions recovered from the supplied Torque APK asset. */
public final class J1939Catalog {
    private static final Map<Integer, List<TorqueProJ1939Decoder.Definition>> BY_PGN = new HashMap<>();
    private static int count;
    private J1939Catalog() {}
    public static synchronized void load(AssetManager assets) throws Exception {
        if (count > 0) return;
        try (InputStream in = assets.open("j1939_definitions.json"); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buf = new byte[8192]; int n; while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            JSONArray rows = new JSONArray(new String(out.toByteArray(), StandardCharsets.UTF_8));
            for (int i = 0; i < rows.length(); i++) {
                JSONArray r = rows.optJSONArray(i); if (r == null || r.length() < 11) continue;
                try {
                    int pgn = (int) Double.parseDouble(r.getString(0));
                    String desc = r.getString(1); int spn = (int) Double.parseDouble(r.getString(2));
                    double pos = Double.parseDouble(r.getString(3)); int bits = (int) Double.parseDouble(r.getString(4));
                    String type = r.getString(5); double scale = Double.parseDouble(r.getString(8)); double offset = Double.parseDouble(r.getString(9));
                    String stateText = r.getString(10); String[] states = stateText.isEmpty() ? new String[0] : stateText.split("\\|", -1);
                    TorqueProJ1939Decoder.Definition d = new TorqueProJ1939Decoder.Definition(pgn, spn, desc, pos, bits, type, scale, offset, states, "");
                    BY_PGN.computeIfAbsent(pgn, k -> new ArrayList<>()).add(d); count++;
                } catch (Exception ignored) { /* malformed legacy rows are skipped, not fatal */ }
            }
        }
    }
    public static synchronized int count() { return count; }
    public static synchronized Map<Integer, List<TorqueProJ1939Decoder.Definition>> definitions() { return BY_PGN; }
    public static synchronized List<TorqueProJ1939Decoder.DecodedSPN> decode(String payload, int pgn, int sourceAddress) {
        return TorqueProJ1939Decoder.decode(payload, pgn, sourceAddress, BY_PGN);
    }
}
