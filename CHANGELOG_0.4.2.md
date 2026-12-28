# Torque Evolution 0.4.2-alpha

- Leitura dos DTCs armazenados (Mode 03), pendentes (Mode 07) e permanentes (Mode 0A) pelo parser comum.
- Interpretação do PID 01 com MIL, quantidade de DTCs e monitores de emissões apresentados individualmente como concluídos ou incompletos quando suportados.
- Testes de regressão adicionais para DTC pendente/permanente e prontidão.

## Limites desta versão
A leitura depende do que a ECU responder via OBD-II genérico. A disponibilidade e a definição dos monitores variam por tipo de motor e ano/modelo. A leitura ainda precisa ser validada em veículo real e com adaptador ELM327 físico. A aplicação não deve ser usada para diagnóstico enquanto o veículo estiver em movimento.
