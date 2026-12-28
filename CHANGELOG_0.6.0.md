# Torque Evolution 0.6.0-alpha — expansão de PIDs

## PIDs padrão OBD-II adicionados/ampliados
O decodificador agora cobre um conjunto maior de PIDs padronizados de Mode 01, incluindo:
- Correções de combustível STFT/LTFT dos bancos 1 e 2.
- Pressão de combustível, MAP, rotação, velocidade, avanço, IAT e MAF.
- Posição da borboleta e sensores de oxigênio.
- Padrão OBD, sensores presentes, tempo desde partida.
- Distância com MIL acesa e desde limpeza de DTC.
- Pressão de trilho e de vapor evaporativo, EGR, purga e nível de combustível.
- Aquecimentos desde limpeza, pressão barométrica e temperaturas de catalisador.
- Carga absoluta, tensão do módulo, temperatura ambiente, atuadores de borboleta.
- Tempo MIL, tempo desde limpeza, tipo/teor de combustível, bateria híbrida.
- Temperatura do óleo, taxa de combustível, torque relativo/real/de referência e MAF estendido.

## Leitura automática
A rotina passa a selecionar os PIDs conhecidos pelo decodificador que estejam anunciados no bitmap de suporte da ECU, em vez de consultar somente uma pequena lista fixa. O bitmap da ECU continua sendo a autoridade: PIDs não anunciados não são solicitados no ciclo normal.

## Limites técnicos
- Nem toda ECU implementa todos os PIDs padronizados.
- Alguns PIDs de resposta multi-byte/serviços estendidos ainda precisam de decodificadores próprios.
- PIDs específicos de montadoras brasileiras/importadas não são dedutíveis apenas do padrão genérico e exigem documentação, identificação de ECU e validação física.
- A taxa de atualização pode cair quando muitos PIDs são suportados, pois os comandos ELM327 são serializados.
