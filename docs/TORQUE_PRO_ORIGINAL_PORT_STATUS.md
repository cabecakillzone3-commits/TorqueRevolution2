# Torque Pro original → Torque Evolution: estado do port

## Base confirmada
- APK decodificado: Torque Pro original.
- Package: `org.prowl.torque`.
- Version name/code: `1.12.108` / `1120108`.
- minSdk 16, targetSdk 34.
- O OpenTorque não é a base deste port.

## Alteração já aplicada no workspace
- Nome de apresentação em `res/values/strings.xml`: `Torque Evolution`.
- Smali, recursos, assets e bibliotecas nativas mantidos do original nesta etapa.
- Package ID mantido para preservar componentes internos, intents e integrações.

## Build local Windows
Use `tools/porting/build-torque-evolution.ps1` com:
- `-ProjectDir`: pasta raiz decodificada contendo `apktool.yml`.
- `-ApktoolJar`: JAR oficial do Apktool.
- `-AndroidBuildTools`: pasta da versão instalada do Android SDK Build-Tools.
- `-OutputDir`: pasta de saída.
- opcional `-KeystorePath`: keystore própria existente.

O script reconstrói, alinha, assina e verifica o APK. Na primeira execução, cria uma keystore local e solicita senha forte. A keystore é essencial para futuras atualizações e deve ser guardada em backup seguro.

## O que ainda não está validado
- Não há build APK verificado nesta etapa.
- Não há teste de instalação/abertura em dispositivo.
- Não há teste de conexão com adaptador ELM327/OBD real.
- Licenciamento/Play Billing, mapas, serviços externos e plugins ainda precisam de auditoria funcional.
- A assinatura própria não é compatível como atualização direta sobre a instalação assinada pela Play Store.
- Manter o package original significa que o app modificado não pode coexistir com o original no mesmo Android.

Não anunciar como port concluído até passar pelos testes acima.
