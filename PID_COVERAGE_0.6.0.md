# Cobertura da biblioteca PID

A versão 0.6.0-alpha decodifica PIDs Mode 01 padronizados conforme o catálogo documentado no `ObdResponseParser.decodeStandardPid`. A lista efetivamente disponível em cada veículo é obtida consultando os bitmaps 0100, 0120, 0140, 0160 e 0180.

Os PIDs são solicitados automaticamente apenas quando anunciados pela ECU. Se o bitmap não estiver disponível, a rotina usa um conjunto básico de compatibilidade.

PIDs específicos de fabricante, modos 21/22, serviços UDS e dados de módulos ABS/SRS/TCM precisam de perfis de ECU e comandos/escala próprios. Não são apresentados como universais.
