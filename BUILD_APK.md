# Gerar o APK do Torque Evolution

## Estado verificado neste ambiente

O projeto-fonte e os testes independentes dos parsers estão presentes. Os testes de RPM, velocidade, DTC e frame J1939 passam. **O APK ainda não foi compilado nem testado em Android.**

O ambiente atual não contém Android SDK, `android.jar`, Gradle, AAPT2, D8 ou `apksigner`, e não consegue resolver hosts externos para baixar a toolchain. Portanto, não é possível produzir um APK binário verificável aqui.

## Build automático pelo GitHub Actions

O workflow `.github/workflows/build-apk.yml` foi incluído. Depois de enviar o conteúdo desta pasta para um repositório GitHub na branch `main`:

1. Abra a aba **Actions** do repositório.
2. Selecione **Build Android APK**.
3. Clique em **Run workflow**.
4. Quando terminar, abra a execução e baixe o artefato `torque-evolution-debug-apk`.

O artefato é um APK de debug assinado automaticamente com a chave de debug do Android Gradle Plugin. Não é um APK de publicação na Play Store.

## Build local pelo Android Studio

- JDK 17 ou superior compatível com o Android Gradle Plugin.
- Android SDK Platform 35 e Build Tools 35.0.0.
- Gradle 8.9.
- Abrir a pasta do projeto no Android Studio e executar **Build > Build Bundle(s) / APK(s) > Build APK(s)**.

O resultado esperado é `app/build/outputs/apk/debug/app-debug.apk`.

## Limite de validação

Uma compilação bem-sucedida comprova que o projeto produz um APK, mas não comprova funcionamento com todos os adaptadores ELM327 ou veículos. Isso exige teste físico com adaptador e veículo compatíveis. A captura J1939 depende da capacidade real do adaptador de fornecer quadros CAN de 29 bits a 250 kbit/s.
