# Torque Evolution 0.2.2-alpha

## Alterações desta entrega
- Após conexão Bluetooth Classic ou Wi-Fi TCP bem-sucedida, o painel inicia automaticamente a rotina de leitura OBD-II.
- A rotina consulta primeiro o serviço 01 PID 00 e depois consulta sequencialmente RPM, velocidade, temperatura do líquido, temperatura do ar, posição do acelerador e tensão do módulo.
- A leitura é sequencial para evitar comandos concorrentes no mesmo canal ELM327.
- O painel mantém controles para retomar ou pausar a leitura automática.
- Intervalo entre ciclos ajustado conforme presença de respostas para reduzir consultas excessivas quando não há resposta.

## Limitações mantidas
- A resposta 01 00 é exibida para diagnóstico, mas ainda não é usada para filtrar dinamicamente todos os PIDs.
- A leitura automática cobre um conjunto inicial de PIDs genéricos; não significa suporte universal a todos os sensores de todos os veículos.
- Monitores de prontidão OBD-II completos, BLE, USB, identificação avançada de módulos e validação em veículos reais continuam pendentes.
- J1939/CAN requer adaptador compatível e testes físicos.
- Esta é uma aplicação independente Torque Evolution; não é uma versão modificada nem uma redistribuição do APK proprietário Torque Pro.
- APK não compilado neste ambiente: Android SDK/Gradle não estão disponíveis. Testes locais dos parsers passaram.
