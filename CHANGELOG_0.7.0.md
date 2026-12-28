# Torque Evolution 0.7.0-alpha

- Expansão do catálogo/decodificador de PIDs padronizados Mode 01 na versão anterior.
- Seleção automática dos PIDs decodificáveis anunciados pela ECU.
- Parser revisado para processar linhas/respostas de múltiplas ECUs separadamente, evitando concatenar cabeçalhos CAN de respostas distintas como se fossem bytes de dados.
- Teste de regressão adicional para respostas com múltiplas ECUs e PIDs.
- Mantidos painel Home, painel de instrumentos, DTCs, readiness e J1939.

## O que ainda não pode ser declarado pronto
Build Android não executado neste ambiente sem Gradle/SDK. Não há validação com ELM327 físico nem veículos reais. PIDs proprietários de montadoras, serviços UDS/Mode 22 e módulos ABS/SRS/TCM exigem bases específicas e validação por ECU.
