# Torque Pro original → Torque Evolution: estado do port

## Base confirmada
- APK decodificado: Torque Pro original.
- Package: `org.prowl.torque`.
- Version name/code: `1.12.108` / `1120108`.
- minSdk 16, targetSdk 34.
- O OpenTorque não é a base deste port.

## Alteração aplicada no workspace
- Nome de apresentação em `res/values/strings.xml`: `Torque Evolution`.
- Smali, recursos, assets e bibliotecas nativas preservados do APK original nesta etapa.
- Package ID mantido para preservar componentes internos, intents e integrações.

## Script de reconstrução e assinatura
Arquivo: `tools/porting/BUILD_TORQUE_EVOLUTION.ps1`

Parâmetros obrigatórios:
- `-ProjectDir`: pasta raiz decodificada contendo `apktool.yml` e `AndroidManifest.xml`.
- `-ApktoolJar`: caminho do JAR oficial do Apktool.
- `-AndroidBuildTools`: pasta de uma versão instalada do Android SDK Build-Tools.
- `-OutputDir`: opcional; pasta de saída.

O script verifica os pré-requisitos, reconstrói com Apktool, aplica zipalign, cria uma keystore local na primeira execução solicitando senha forte, assina e verifica a assinatura. Preserve a keystore e a senha para futuras versões.

## O que ainda não está validado
- Nenhum APK reconstruído/assinado foi gerado e verificado neste ambiente.
- Nenhum teste de instalação/abertura em dispositivo foi realizado.
- Nenhum teste de conexão com adaptador ELM327/OBD real foi realizado.
- Licenciamento/Play Billing, mapas, serviços externos e plugins ainda precisam de auditoria funcional.
- A assinatura própria não permite atualização direta sobre a instalação assinada pela Play Store.
- Manter o package original significa que o app modificado não pode coexistir com o original no mesmo Android.

**Status:** port em andamento; não anunciar como concluído até passar pelos testes acima.
