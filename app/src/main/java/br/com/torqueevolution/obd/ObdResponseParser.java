package br.com.torqueevolution.obd;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Small ISO 15765/ELM response parser for standard OBD-II service 01 and DTC service 03. */
public final class ObdResponseParser {
    private ObdResponseParser() {}
    public static final class Reading { public final int pid; public final String name, value, unit; Reading(int p,String n,String v,String u){pid=p;name=n;value=v;unit=u;} }
    public static List<Reading> parsePidResponse(String response) {
        List<Reading> out = new ArrayList<>();
        if (response == null) return out;
        // ELM responses may include CAN headers and byte counts. Parse each line/frame
        // independently and locate a valid 41xx service marker instead of flattening
        // all bytes from multiple ECUs into one synthetic stream.
        String[] lines = response.toUpperCase(Locale.ROOT).split("[\\r\n]+");
        for (String line : lines) {
            String hex = line.replaceAll("[^0-9A-F]", "");
            int marker = hex.indexOf("41");
            if (marker < 0) continue;
            int at = marker;
            while (at + 6 <= hex.length()) {
                try {
                    int pid = Integer.parseInt(hex.substring(at + 2, at + 4), 16);
                    int required = pidNeedsFourBytes(pid) ? 12 : (pidNeedsTwoBytes(pid) ? 8 : 6);
                    if (at + required > hex.length()) break;
                    int x = Integer.parseInt(hex.substring(at + 4, at + 6), 16);
                    int y = required >= 8 ? Integer.parseInt(hex.substring(at + 6, at + 8), 16) : 0;
                    int z = required >= 10 ? Integer.parseInt(hex.substring(at + 8, at + 10), 16) : 0;
                    int w = required >= 12 ? Integer.parseInt(hex.substring(at + 10, at + 12), 16) : 0;
                    Reading reading = decodeStandardPid(pid, x, y, z, w);
                    if (reading != null) out.add(reading);
                    // Advance past the complete 41 PID data record; required is measured in hex characters.
                    at += required;
                    int next = hex.indexOf("41", at);
                    if (next < 0) break;
                    at = next;
                } catch (RuntimeException ex) { break; }
            }
        }
        return out;
    }

    private static boolean pidNeedsTwoBytes(int pid) {
        switch (pid) {
            case 0x0C: case 0x10: case 0x14: case 0x15: case 0x16: case 0x17: case 0x18: case 0x19: case 0x1A: case 0x1B: case 0x1F: case 0x21: case 0x22: case 0x23:
            case 0x31: case 0x32: case 0x3C: case 0x3D: case 0x3E: case 0x3F:
            case 0x42: case 0x43: case 0x4D: case 0x4E: case 0x5E: case 0x63:
                return true;
            default: return false;
        }
    }
    private static boolean pidNeedsFourBytes(int pid) { return pid == 0x66; }

    private static Reading decodeStandardPid(int pid, int a, int b, int c, int d) {
        int ab = a * 256 + b;
        switch (pid) {
            case 0x04: return pct(pid,"Carga calculada",a);
            case 0x05: return val(pid,"Temperatura do líquido de arrefecimento",a-40,"°C");
            case 0x06: return pct(pid,"Correção de combustível STFT banco 1",a-128,100.0/128.0);
            case 0x07: return pct(pid,"Correção de combustível LTFT banco 1",a-128,100.0/128.0);
            case 0x08: return pct(pid,"Correção de combustível STFT banco 2",a-128,100.0/128.0);
            case 0x09: return pct(pid,"Correção de combustível LTFT banco 2",a-128,100.0/128.0);
            case 0x0A: return val(pid,"Pressão de combustível",a*3,"kPa");
            case 0x0B: return val(pid,"Pressão absoluta do coletor (MAP)",a,"kPa");
            case 0x0C: return val(pid,"Rotação do motor",ab/4,"rpm");
            case 0x0D: return val(pid,"Velocidade do veículo",a,"km/h");
            case 0x0E: return val(pid,"Avanço de ignição",a/2.0-64,"°");
            case 0x0F: return val(pid,"Temperatura do ar de admissão",a-40,"°C");
            case 0x10: return val(pid,"Fluxo de ar (MAF)",ab/100.0,"g/s");
            case 0x11: return pct(pid,"Posição absoluta da borboleta",a);
            case 0x14: case 0x15: case 0x16: case 0x17: case 0x18: case 0x19:
            case 0x1A: case 0x1B:
                return val(pid,"Sensor de oxigênio " + (pid-0x13), a/200.0,
                        "V | Correção curta: " + String.format(Locale.US,"%.2f",((b-128)*100.0/128.0)) + "%");
            case 0x1C: return val(pid,"Padrão OBD informado pela ECU",a,"código");
            case 0x1E: return val(pid,"Entrada auxiliar",a,"estado");
            case 0x1F: return val(pid,"Tempo desde partida",ab,"s");
            case 0x21: return val(pid,"Distância com MIL acesa",ab,"km");
            case 0x22: return val(pid,"Pressão de combustível relativa",ab/100.0,"kPa");
            case 0x23: return val(pid,"Pressão do trilho de combustível",ab*10,"kPa");
            case 0x2C: return pct(pid,"Comando EGR",a);
            case 0x2D: return val(pid,"Erro EGR",a/1.28-100," %");
            case 0x2E: return pct(pid,"Comando de purga evaporativa",a);
            case 0x2F: return pct(pid,"Nível do tanque de combustível",a);
            case 0x30: return val(pid,"Aquecimentos desde limpeza de falhas",a,"ciclos");
            case 0x31: return val(pid,"Distância desde limpeza de falhas",ab,"km");
            case 0x32: return val(pid,"Pressão de vapor do sistema evaporativo",((a*256+b)-32767)/4.0,"Pa");
            case 0x33: return val(pid,"Pressão barométrica",a,"kPa");
            case 0x3C: case 0x3D: case 0x3E: case 0x3F:
                return val(pid,"Temperatura do catalisador",ab/10.0-40,"°C");
            case 0x42: return val(pid,"Tensão do módulo de controle",ab/1000.0,"V");
            case 0x43: return pct(pid,"Carga absoluta do motor",ab,100.0/255.0);
            case 0x45: return pct(pid,"Posição relativa da borboleta",a);
            case 0x46: return val(pid,"Temperatura ambiente",a-40,"°C");
            case 0x47: case 0x48: case 0x49: case 0x4A: case 0x4B:
                return pct(pid,"Posição da borboleta/sensor " + (pid-0x46),a);
            case 0x4C: return pct(pid,"Atuador da borboleta comandado",a);
            case 0x4D: return val(pid,"Tempo com MIL acesa",ab,"min");
            case 0x4E: return val(pid,"Tempo desde limpeza de falhas",ab,"min");
            case 0x51: return val(pid,"Tipo de combustível",a,"código");
            case 0x52: return pct(pid,"Etanol no combustível",a);
            case 0x5B: return pct(pid,"Carga da bateria híbrida",a);
            case 0x5C: return val(pid,"Temperatura do óleo do motor",a-40,"°C");
            case 0x5D: return val(pid,"Temporização da injeção",((a*256+b)/128.0)-210,"°");
            case 0x5E: return val(pid,"Taxa de combustível do motor",ab/20.0,"L/h");
            case 0x61: return pct(pid,"Torque relativo do motor",a-125,100.0/125.0);
            case 0x62: return pct(pid,"Torque real do motor",a-125,100.0/125.0);
            case 0x63: return val(pid,"Torque de referência do motor",ab,"Nm");
            case 0x66: return val(pid,"Fluxo de ar MAF (sensores A/B)", ab/32.0, "g/s | Sensor B: " + String.format(Locale.US,"%.2f",(c*256+d)/32.0) + " g/s");
            default: return null;
        }
    }

    private static Reading val(int pid, String name, double value, String unit) {
        String formatted = Math.abs(value-Math.rint(value)) < 0.00001
                ? String.format(Locale.US,"%.0f",value) : String.format(Locale.US,"%.2f",value);
        return new Reading(pid,name,formatted,unit);
    }
    private static Reading pct(int pid, String name, int raw) { return pct(pid,name,raw,100.0/255.0); }
    private static Reading pct(int pid, String name, double raw, double scale) {
        return val(pid,name,raw*scale,"%");
    }

    /** Returns supported Mode 01 PID numbers from one or more 41xx bitmap blocks. */
    public static List<Integer> parseSupportedPids(String response) {
        List<Integer> result = new ArrayList<>();
        if (response == null) return result;
        // A bitmap is exactly one service marker, base PID and four data bytes.
        // Never join separate ECU lines: doing so can manufacture a bitmap from fragments.
        String[] lines = response.toUpperCase(Locale.ROOT).split("[\\r\\n]+");
        for (String line : lines) {
            String hex = line.replaceAll("[^0-9A-F]", "");
            int marker = hex.indexOf("41");
            if (marker < 0 || marker + 12 > hex.length()) continue;
            try {
                int base = Integer.parseInt(hex.substring(marker + 2, marker + 4), 16);
                if (base != 0x00 && base != 0x20 && base != 0x40 && base != 0x60 && base != 0x80) continue;
                long bits = Long.parseLong(hex.substring(marker + 4, marker + 12), 16);
                for (int bit = 0; bit < 32; bit++) {
                    if ((bits & (1L << (31 - bit))) != 0) {
                        int pid = base + bit + 1;
                        if (!result.contains(pid)) result.add(pid);
                    }
                }
            } catch (RuntimeException ignored) { }
        }
        return result;
    }

    /** Parses a single-frame Mode 09 PID 02 VIN response (49 02 01 + 17 ASCII bytes). */
    public static String parseVin(String response) {
        if (response == null) return "";
        String hex = response.toUpperCase(Locale.ROOT).replaceAll("[^0-9A-F]", "");
        int at = hex.indexOf("4902");
        if (at < 0 || at + 40 > hex.length()) return "";
        try {
            int frame = Integer.parseInt(hex.substring(at + 4, at + 6), 16);
            if (frame != 1) return "";
            StringBuilder vin = new StringBuilder(17);
            for (int i = 0; i < 17; i++) {
                int value = Integer.parseInt(hex.substring(at + 6 + i * 2, at + 8 + i * 2), 16);
                if (value < 0x20 || value > 0x7E) return "";
                vin.append((char) value);
            }
            String result = vin.toString();
            return result.matches("[A-HJ-NPR-Z0-9]{17}") ? result : "";
        } catch (RuntimeException ex) { return ""; }
    }

    /** Parses Mode 01 PID 01 and reports each supported readiness monitor. */
    public static String parseReadiness(String response) {
        if (response == null) return "Sem resposta da ECU para PID 01.";
        String hex = response.toUpperCase(Locale.ROOT).replaceAll("[^0-9A-F]", "");
        int at = hex.indexOf("4101");
        if (at < 0 || at + 12 > hex.length()) return "Resposta de prontidão inválida ou não suportada: " + response.trim();
        try {
            int a = Integer.parseInt(hex.substring(at + 4, at + 6), 16);
            int b = Integer.parseInt(hex.substring(at + 6, at + 8), 16);
            int c = Integer.parseInt(hex.substring(at + 8, at + 10), 16);
            int d = Integer.parseInt(hex.substring(at + 10, at + 12), 16);
            boolean diesel = (b & 0x08) != 0;
            StringBuilder out = new StringBuilder();
            out.append("MIL: ").append((a & 0x80) != 0 ? "ACESO" : "apagado")
                    .append("\nDTC armazenados: ").append(a & 0x7F)
                    .append("\nMotor: ").append(diesel ? "ignição por compressão (diesel)" : "ignição por centelha (gasolina/etanol)")
                    .append("\nMonitores contínuos:");
            appendReadiness(out, "Falhas de combustão", (b & 0x01) != 0, (b & 0x10) != 0);
            appendReadiness(out, "Sistema de combustível", (b & 0x02) != 0, (b & 0x20) != 0);
            appendReadiness(out, "Componentes abrangentes", (b & 0x04) != 0, (b & 0x40) != 0);
            out.append("\nMonitores não contínuos:");
            if (!diesel) {
                String[] names = {"Catalisador", "Catalisador aquecido", "Sistema evaporativo", "Ar secundário",
                        "Refrigerante do A/C", "Sensor de oxigênio", "Aquecedor do sensor de oxigênio", "EGR / VVT"};
                for (int bit = 0; bit < 8; bit++)
                    appendReadiness(out, names[bit], (c & (1 << bit)) != 0, (d & (1 << bit)) != 0);
            } else {
                String[] names = {"Catalisador NMHC", "Pós-tratamento NOx", null, "Pressão de sobrealimentação",
                        null, "Sensor de gases de escape", "Filtro de partículas", "EGR / VVT"};
                for (int bit = 0; bit < 8; bit++)
                    if (names[bit] != null) appendReadiness(out, names[bit], (c & (1 << bit)) != 0, (d & (1 << bit)) != 0);
            }
            out.append("\nBytes brutos: ").append(String.format(Locale.US, "%02X %02X %02X", b, c, d));
            return out.toString();
        } catch (RuntimeException ex) { return "Não foi possível interpretar a prontidão."; }
    }

    private static void appendReadiness(StringBuilder out, String name, boolean supported, boolean incomplete) {
        if (!supported) return;
        out.append("\n• ").append(name).append(": ").append(incomplete ? "INCOMPLETO" : "concluído");
    }

    /** Parses the DTC that triggered the currently available freeze-frame record (Mode 02 PID 02). */
    public static String parseFreezeFrameDtc(String response) {
        if (response == null) return "";
        String hex = response.toUpperCase(Locale.ROOT).replaceAll("[^0-9A-F]", "");
        int at = hex.indexOf("4202");
        if (at < 0 || at + 8 > hex.length()) return "";
        try {
            int x = Integer.parseInt(hex.substring(at + 4, at + 6), 16);
            int y = Integer.parseInt(hex.substring(at + 6, at + 8), 16);
            if (x == 0 && y == 0) return "";
            int family = (x >> 6) & 3;
            return String.format(Locale.US, "%c%d%X%X%X", "PCBU".charAt(family),
                    (x >> 4) & 3, x & 15, (y >> 4) & 15, y & 15);
        } catch (RuntimeException ex) { return ""; }
    }

    /** Parses DTC responses from stored (43), pending (47), or permanent (4A) code services. */
    public static List<String> parseDtcs(String response) {
        List<String> result = new ArrayList<>();
        if (response == null) return result;
        // ELM may return DTC replies from several ECUs. Keep each ECU line
        // isolated so a following CAN header/length cannot become a fake DTC.
        String[] lines = response.toUpperCase(Locale.ROOT).split("[\\r\\n]+");
        for (String line : lines) {
            String hex = line.replaceAll("[^0-9A-F]", "");
            int at = -1;
            for (String service : new String[]{"43", "47", "4A"}) {
                at = hex.indexOf(service);
                if (at >= 0) break;
            }
            if (at < 0) continue;
            hex = hex.substring(at + 2);
            for (int i = 0; i + 4 <= hex.length(); i += 4) {
                String pair = hex.substring(i, i + 4);
                if (pair.equals("0000")) continue;
                try {
                    int x = Integer.parseInt(pair.substring(0, 2), 16);
                    int y = Integer.parseInt(pair.substring(2), 16);
                    int family = (x >> 6) & 3;
                    char prefix = "PCBU".charAt(family);
                    int d1 = (x >> 4) & 3, d2 = x & 15, d3 = (y >> 4) & 15, d4 = y & 15;
                    String code = String.format(Locale.US, "%c%d%X%X%X", prefix, d1, d2, d3, d4);
                    if (!result.contains(code)) result.add(code);
                } catch (RuntimeException ignored) { }
            }
        }
        return result;
    }
}
