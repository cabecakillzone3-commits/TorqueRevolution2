# Torque Evolution — port sobre Torque Pro original

Base: Torque Pro original decodificado, pacote `org.prowl.torque`, versão 1.12.108 (versionCode 1120108). OpenTorque não é a base.

Nesta etapa, o nome visível do app foi alterado para Torque Evolution; Smali, recursos, assets e bibliotecas originais foram preservados. O identificador de pacote permanece igual para não quebrar referências internas, intents, providers e integrações.

## Build local Windows
Requer JDK, Apktool 3.x e Android SDK Build-Tools (zipalign + apksigner). Coloque `apktool.jar` na raiz do projeto e execute:
`powershell -ExecutionPolicy Bypass -File .\tools\porting\BUILD_TORQUE_EVOLUTION.ps1`

Opcional: informe `-ApktoolJar` e `-AndroidBuildTools`. O APK será criado em `build-torque-evolution\TorqueEvolution.apk`.

## Limitações
- Esta etapa é uma reconstrução modificada, ainda não valida novas funções do Torque Evolution.
- O pacote não pode coexistir com Torque Pro original.
- A assinatura local não substitui a assinatura da Play Store; não instala como atualização sobre a versão oficial e pode afetar validação/licença.
- Validar instalação, abertura, mapas, billing, plugins e comunicação OBD antes de declarar pronto.
- Proteger a chave local; não usar senha de demonstração em distribuição.
