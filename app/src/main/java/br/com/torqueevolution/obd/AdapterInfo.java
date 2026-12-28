package br.com.torqueevolution.obd;

import java.util.Locale;

/** Interprets ELM327 identity and ATDPN protocol responses without guessing on unknown values. */
public final class AdapterInfo {
    private AdapterInfo() {}
    public static String protocolName(String response) {
        if (response == null) return "Não informado";
        String value = response.trim().toUpperCase(Locale.ROOT);
        // ATDPN returns a protocol digit/letter, optionally prefixed by A for automatic selection.
        if (!value.matches("A?[0-9A-C]")) return "Desconhecido (" + response.trim() + ")";
        char code = value.charAt(value.length() - 1);
        switch (code) {
            case '0': return "Automático (protocolo detectado pela ECU)";
            case '1': return "SAE J1850 PWM";
            case '2': return "SAE J1850 VPW";
            case '3': return "ISO 9141-2";
            case '4': return "ISO 14230-4 KWP (inicialização 5 baud)";
            case '5': return "ISO 14230-4 KWP (inicialização rápida)";
            case '6': return "ISO 15765-4 CAN 11 bits / 500 kbit/s";
            case '7': return "ISO 15765-4 CAN 29 bits / 500 kbit/s";
            case '8': return "ISO 15765-4 CAN 11 bits / 250 kbit/s";
            case '9': return "ISO 15765-4 CAN 29 bits / 250 kbit/s";
            case 'A': return "SAE J1939 CAN";
            case 'B': return "CAN do usuário (protocolo B)";
            case 'C': return "CAN do usuário (protocolo C)";
            default: return "Desconhecido (" + response.trim() + ")";
        }
    }
    public static String format(String identity, String description, String protocol) {
        return "IDENTIFICAÇÃO DO ADAPTADOR\n"
                + "Fabricante/modelo informado: " + clean(identity) + "\n"
                + "Descrição: " + clean(description) + "\n"
                + "Protocolo selecionado: " + protocolName(protocol)
                + (protocol != null && protocol.trim().toUpperCase(Locale.ROOT).startsWith("A")
                    ? " (seleção automática)" : "");
    }
    private static String clean(String value) {
        if (value == null || value.trim().isEmpty()) return "Não informado";
        String cleaned = value.replaceAll("(?i)\\b(SEARCHING|STOPPED)\\b", "").trim();
        return cleaned.isEmpty() ? "Não informado" : cleaned;
    }
}
