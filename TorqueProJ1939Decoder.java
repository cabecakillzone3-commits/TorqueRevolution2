package br.com.torqueevolution.data;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Portable reconstruction of the J1939 path found in Torque Pro's C0684.m3169().
 *
 * This is not the original app source.  It models the behaviour established from
 * the original APK's classes.dex and keeps the legacy parsing quirks explicit.
 */
public final class TorqueProJ1939Decoder {
    private TorqueProJ1939Decoder() {}

    public static final class Definition {
        public final int pgn;
        public final int spn;
        public final String description;
        public final double position;
        public final int bitLength;
        public final String type;
        public final double scale;
        public final double offset;
        public final String[] states;
        public final String ecuName;

        public Definition(int pgn, int spn, String description, double position,
                          int bitLength, String type, double scale, double offset,
                          String[] states, String ecuName) {
            this.pgn = pgn;
            this.spn = spn;
            this.description = description;
            this.position = position;
            this.bitLength = bitLength;
            this.type = type == null ? "" : type.trim();
            this.scale = scale;
            this.offset = offset;
            this.states = states == null ? new String[0] : states.clone();
            this.ecuName = ecuName == null ? "" : ecuName;
        }
    }

    public static final class DecodedSPN {
        public final Definition definition;
        public final int sourceAddress;
        /** Raw selected bits, MSB-first as built by the Torque routine. */
        public String rawBits;
        /** Numeric value delivered through PID.m1277(Double). */
        public Double value;
        /** Text override corresponding to PID.f2751. */
        public String displayText;
        /** Corresponds to SPN.f2403 in the numeric path. */
        public boolean available;
        public String error;

        private DecodedSPN(Definition definition, int sourceAddress) {
            this.definition = definition;
            this.sourceAddress = sourceAddress;
        }
    }

    /**
     * Reproduces the outer m3169 flow: PGN lookup, then in-place SPN decoding.
     * The caller supplies the already-loaded PGN -> SPN definitions map, analogous
     * to C0684.f7172 populated by C0684.m3170().
     */
    public static List<DecodedSPN> decode(String payloadHex, int pgn, int sourceAddress,
                                          Map<Integer, List<Definition>> definitionsByPgn) {
        if (definitionsByPgn == null) return null;
        List<Definition> definitions = definitionsByPgn.get(pgn);
        if (definitions == null) return null;

        final String binaryPayload;
        try {
            binaryPayload = buildTorquePayloadBits(payloadHex == null ? "" : payloadHex);
        } catch (RuntimeException ex) {
            return null;
        }

        List<DecodedSPN> result = new ArrayList<>(definitions.size());
        for (Definition d : definitions) {
            DecodedSPN decoded = new DecodedSPN(d, sourceAddress);
            try {
                int start = torqueStartBit(d.position);
                int end = Math.addExact(start, d.bitLength);
                if (start < 0 || end < start || end > binaryPayload.length()) {
                    decoded.error = "SPN range outside decoded 8-byte payload";
                    result.add(decoded);
                    continue;
                }
                String raw = binaryPayload.substring(start, end);
                decoded.rawBits = raw;

                if ("ascii".equalsIgnoreCase(d.type)) {
                    decoded.value = 0.0;
                    // Functional byte extraction. The decompiled DEX loop appears to
                    // form end=start+(i*8), yielding an empty first slice; see README.
                    decoded.displayText = decodeAsciiFunctional(raw);
                    result.add(decoded);
                    continue;
                }

                if ("bit".equalsIgnoreCase(d.type) || "binary".equalsIgnoreCase(d.type)) {
                    decoded.value = 0.0;
                    decoded.displayText = mapState(raw, d.states);
                    // m3169 does not set SPN.f2403 in the BIT/BINARY branch.
                    decoded.available = false;
                    result.add(decoded);
                    continue;
                }

                double rawNumber = parseTorqueNumeric(raw, d.bitLength);
                decoded.value = rawNumber * d.scale + d.offset;
                // The DEX explicitly tests for presence of both characters.
                // All-zero and all-one payloads get N/A and f2403=false.
                boolean hasZero = raw.indexOf('0') >= 0;
                boolean hasOne = raw.indexOf('1') >= 0;
                decoded.available = hasZero && hasOne;
                decoded.displayText = decoded.available ? null : "N/A";
            } catch (RuntimeException ex) {
                decoded.error = ex.getClass().getSimpleName() + ": " + ex.getMessage();
            }
            result.add(decoded);
        }
        return result;
    }

    /**
     * DEX arithmetic: posMinusOne = position - 1; whole=(int)posMinusOne;
     * digit=(int)((posMinusOne-whole)*10); when digit != 0, digit--;
     * bitStart=whole*8+digit.
     */
    public static int torqueStartBit(double position) {
        double posMinusOne = position - 1.0d;
        int wholeByteIndex = (int) posMinusOne;
        double fractionalPart = posMinusOne - (double) wholeByteIndex;
        int bitWithinByte = (int) (fractionalPart * 10.0d);
        if (bitWithinByte != 0) bitWithinByte--;
        return wholeByteIndex * 8 + bitWithinByte;
    }

    /**
     * DEX loops over exactly eight byte slots. Each valid two-hex-digit byte is
     * parsed base 16, converted with Integer.toBinaryString and padded left to 8.
     * Missing slots retain -1, whose Java binary string is 32 ones.
     */
    public static String buildTorquePayloadBits(String payloadHex) {
        StringBuilder out = new StringBuilder(64);
        int value = -1;
        for (int byteIndex = 0; byteIndex < 8; byteIndex++) {
            int from = byteIndex * 2;
            int to = from + 2;
            if (to <= payloadHex.length()) {
                try {
                    value = Integer.parseInt(payloadHex.substring(from, to), 16);
                } catch (NumberFormatException ignored) {
                    // In the DEX, the parse exception is logged and execution jumps
                    // to toBinaryString() without replacing the last value.
                }
            }
            String bits = Integer.toBinaryString(value);
            while (bits.length() < 8) bits = "0" + bits;
            out.append(bits);
        }
        return out.toString();
    }

    /** Closest practical representation of the numeric conversions observed. */
    private static double parseTorqueNumeric(String raw, int bitLength) {
        int byteCount = bitLength / 8;
        if (byteCount > 16) {
            String reordered = raw.substring(24) + raw.substring(16, 24)
                    + raw.substring(8, 16) + raw.substring(0, 8);
            return Long.parseLong(reordered, 2);
        }
        if (byteCount == 16) {
            String reordered = raw.substring(8) + raw.substring(0, 8);
            return Long.parseLong(reordered, 2);
        }
        // This is what the DEX calls: Integer.parseInt(rawBits, 2).
        return Integer.parseInt(raw, 2);
    }

    private static String mapState(String raw, String[] states) {
        if (states == null) return raw;
        for (String state : states) {
            if (state == null || state.isEmpty()) continue;
            int equals = state.indexOf('=');
            if (equals < 0) continue;
            if (state.substring(0, equals).equals(raw)) {
                return state.substring(equals + 1).trim();
            }
        }
        return raw;
    }

    private static String decodeAsciiFunctional(String raw) {
        StringBuilder text = new StringBuilder(raw.length() / 8);
        for (int i = 0; i + 8 <= raw.length(); i += 8) {
            int character = Integer.parseInt(raw.substring(i, i + 8), 2);
            text.append((char) character);
        }
        return text.toString();
    }
}
