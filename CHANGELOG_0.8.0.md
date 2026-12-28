# Torque Evolution 0.8.0-alpha

## Consolidação técnica
- Validação de host e porta TCP na conexão Wi-Fi para impedir valores inválidos e falhas por porta fora do intervalo permitido.
- Estado de conexão Wi-Fi agora considera socket fechado e canais de entrada/saída encerrados.
- Encerramento explícito do monitor contínuo ao destruir a Activity.
- Teste multi-ECU atualizado para usar separação real por quebra de linha.
- Testes adicionais para DTC pendente e resposta inválida sem geração de leituras.

## Validação executada
- `tests/run_parser_tests.sh`: aprovado.
- Compilação Android: não executada neste ambiente (sem Gradle e Android SDK).
- Hardware: não testado com ELM327 físico nem veículo real.

## Limitações importantes
- Esta é uma versão alpha de código-fonte, não um APK pronto.
- O suporte OBD-II genérico não equivale a cobertura universal de ABS, airbag, transmissão ou módulos de carroceria.
- A interpretação de alguns PIDs estendidos e J1939 ainda exige revisão normativa e validação com capturas reais.
