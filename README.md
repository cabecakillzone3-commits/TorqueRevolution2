# Torque Evolution — 0.8.0-alpha

Aplicativo Android nativo em Java para diagnóstico OBD-II genérico, com identidade visual própria e fluxo inspirado em ferramentas automotivas. Não reutiliza código, APK ou recursos proprietários do Torque Pro.

## Estado desta entrega

Esta é uma consolidação de código-fonte alpha. Os testes independentes do parser passam. **A compilação Android ainda não foi executada neste ambiente**, pois não há Gradle nem Android SDK instalados. Não existe APK validado nesta entrega. Também não houve teste com adaptador ELM327 físico ou veículo real.

## Funcionalidades presentes

- Home com atalhos para Tempo real, Diagnóstico, Adaptador, Resultados, Gráficos, Mapa, Ajuda e Plugins.
- Painel com mostradores de RPM, velocidade, temperatura do motor e tensão do módulo.
- ELM327 por Bluetooth Classic SPP e Wi-Fi TCP. BLE e USB OTG não estão implementados.
- Inicialização do adaptador e seleção automática de protocolo OBD-II.
- Descoberta de PIDs Mode 01 anunciados pela ECU e leitura sequencial automática após conectar.
- Consulta de prontidão (PID 01), DTC armazenado (03), pendente (07), permanente (0A) e limpeza (04) com confirmação.
- Parser de vários PIDs padronizados Mode 01; cobertura e fórmulas ainda precisam de revisão normativa e validação em ECUs reais.
- Captura experimental ATMA e parser inicial J1939/CAN de 29 bits, com catálogo SPN embarcado.

## Limites de compatibilidade

OBD-II genérico normalmente expõe dados padronizados de emissões e motor. Não garante leitura de ABS, airbag, transmissão, carroceria, imobilizador ou funções especiais. Esses módulos exigem suporte por fabricante/ECU, protocolos e PIDs específicos, além de validação em veículos. O fato de um PID existir no padrão não significa que toda ECU o implemente.

A captura J1939 depende de adaptador compatível e do formato de saída do dispositivo. O catálogo SPN e o decodificador precisam ser conferidos com dados reais, incluindo estados especiais e valores de indisponibilidade.

## Executar testes de parser

Requer JDK 17 ou compatível:

```bash
./tests/run_parser_tests.sh
```

## Compilar APK

Requisitos: Android Studio recente, Android SDK Platform 35, Build Tools 35.0.0, Gradle 8.9 e JDK 17. Abra a pasta do projeto no Android Studio e execute `assembleDebug`, ou use o workflow GitHub Actions em `.github/workflows/build-apk.yml`.

Saída esperada após compilação: `app/build/outputs/apk/debug/app-debug.apk`. Esse caminho só existirá depois de uma compilação bem-sucedida.

## Segurança de uso

Não opere funções de diagnóstico enquanto dirige. A limpeza com serviço 04 pode apagar DTCs e dados associados da ECU; use somente quando compreender as consequências. Nunca considere leituras ausentes como zero.

## Estrutura

- `MainActivity.java`: interface, navegação e fluxo de leitura.
- `obd/ElmConnection.java`: transporte Bluetooth Classic/Wi-Fi e comandos ELM.
- `obd/ObdResponseParser.java`: interpretação de respostas OBD-II.
- `data/J1939FrameParser.java`: parser inicial de frames ELM/J1939.
- `data/J1939Catalog.java` e `TorqueProJ1939Decoder.java`: catálogo e decodificador de referência.
- `tests/`: testes Java independentes.

Consulte `CHANGELOG_0.8.0.md` e `VALIDACAO_0.8.0.md` para o escopo exato desta atualização.
