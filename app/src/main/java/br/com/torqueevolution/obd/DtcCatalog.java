package br.com.torqueevolution.obd;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/** Human-readable descriptions for common generic powertrain DTCs (SAE P0/P2). */
public final class DtcCatalog {
    private static final Map<String, String> DESCRIPTIONS;
    static {
        Map<String, String> m = new HashMap<>();
        m.put("P0100", "Circuito do sensor de fluxo de massa de ar (MAF)");
        m.put("P0101", "Faixa/desempenho do sensor MAF");
        m.put("P0102", "Sinal baixo do sensor MAF");
        m.put("P0103", "Sinal alto do sensor MAF");
        m.put("P0110", "Circuito do sensor de temperatura do ar de admissão");
        m.put("P0115", "Circuito do sensor de temperatura do líquido de arrefecimento");
        m.put("P0116", "Faixa/desempenho da temperatura do líquido de arrefecimento");
        m.put("P0120", "Circuito do sensor de posição da borboleta/acelerador");
        m.put("P0121", "Faixa/desempenho do sensor de posição da borboleta");
        m.put("P0130", "Circuito do sensor de oxigênio banco 1 sensor 1");
        m.put("P0133", "Resposta lenta do sensor de oxigênio banco 1 sensor 1");
        m.put("P0171", "Mistura pobre detectada banco 1");
        m.put("P0172", "Mistura rica detectada banco 1");
        m.put("P0201", "Circuito do injetor do cilindro 1");
        m.put("P0300", "Falhas de combustão aleatórias/múltiplos cilindros");
        m.put("P0301", "Falha de combustão no cilindro 1");
        m.put("P0302", "Falha de combustão no cilindro 2");
        m.put("P0303", "Falha de combustão no cilindro 3");
        m.put("P0304", "Falha de combustão no cilindro 4");
        m.put("P0325", "Circuito do sensor de detonação");
        m.put("P0335", "Circuito do sensor de posição do virabrequim");
        m.put("P0340", "Circuito do sensor de posição do comando de válvulas");
        m.put("P0401", "Fluxo insuficiente no sistema EGR");
        m.put("P0420", "Eficiência do catalisador abaixo do limite banco 1");
        m.put("P0440", "Falha no sistema de controle de emissões evaporativas");
        m.put("P0442", "Pequeno vazamento no sistema evaporativo");
        m.put("P0455", "Grande vazamento no sistema evaporativo");
        m.put("P0500", "Falha no sinal do sensor de velocidade do veículo");
        m.put("P0505", "Falha no sistema de controle de marcha lenta");
        m.put("P0560", "Tensão do sistema elétrico fora da faixa");
        m.put("P0606", "Falha no processador do módulo de controle");
        m.put("P0700", "Solicitação de indicação de falha do sistema de transmissão");
        DESCRIPTIONS = Collections.unmodifiableMap(m);
    }
    private DtcCatalog() {}

    public static String describe(String code) {
        if (code == null) return "Código inválido";
        String c = code.trim().toUpperCase(java.util.Locale.ROOT);
        String known = DESCRIPTIONS.get(c);
        if (known != null) return known;
        if (c.length() != 5) return "Código fora do formato OBD-II padrão";
        char family = c.charAt(0);
        String system = family == 'P' ? "Trem de força (motor/transmissão)"
                : family == 'B' ? "Carroceria" : family == 'C' ? "Chassi"
                : family == 'U' ? "Comunicação entre módulos" : "Sistema não identificado";
        return system + " — descrição específica não cadastrada. Consulte a definição do fabricante.";
    }

    public static String format(String code) {
        return code + " — " + describe(code);
    }
}
