# Portabilidade real do OpenTorque — diagnóstico da base

## Objetivo

A portabilidade pretendida usa o APK OpenTorque 1.12.108 Unofficial como base técnica, compara o Torque Pro 1.12.108 original e preserva o comportamento do aplicativo onde isso for permitido. O módulo Android Java criado anteriormente não é a base funcional do Torque Pro; ele fica separado até que o código Smali original seja analisado.

## Identificação dos arquivos recebidos\n\n- Torque Pro original SHA-256: `fbbd3b15c6f10337edfd527614eec90a48c524d8338ece4dc214f8cc488f8b0a`.\n- OpenTorque SHA-256: `eacf70c8259eb478932ba7bd89f1e68b61fd18193d6be618dc60f497c1a4fd88`.\n\n## Comparação feita nos APKs enviados

| Item | Torque Pro original | OpenTorque |
|---|---|---|
| Versão declarada | 1.12.108 | 1.12.108 |
| Application ID | `org.prowl.torque` | `org.opengk.torque` |
| Activity principal | `org.prowl.torque.landing.FrontPage` | `org.prowl.torque.landing.FrontPage` |
| DEX | 3,305,928 bytes | 4,092,456 bytes |
| Entradas ZIP | 1,727 | 1,560 |
| Assets comuns idênticos | 187 de 187 | 187 de 187 |
| Bibliotecas nativas | ARM, ARM64, x86 e x86_64 | ARM e ARM64 |

As três bibliotecas nativas compartilhadas entre os APKs têm os mesmos bytes. O fork troca a autoridade do FileProvider para `org.prowl.torque.forkprovider` e altera a autoridade do AndroidX Startup para o novo package id.

## Atenção de segurança

O DEX do OpenTorque contém textos como `Get Liteapks Mod Store`, `FLITEAPKS.COM and 9MOD.COM` e `https://liteapks.com/app.html`, que não aparecem no DEX original comparado. Isso não prova por si só que haja execução maliciosa. As mensagens são exclusivas do DEX do fork comparado ao original e precisam ser localizadas em classes/métodos Smali para determinar se são código ativo ou strings residuais. Não distribuir nem incorporar esses componentes antes dessa auditoria.

## Procedimento técnico

O APK contém bytecode DEX, não um projeto Android Studio em Java. A edição real exige decodificar recursos/manifesto e converter o bytecode para Smali; depois é preciso reconstruir, assinar com uma chave própria e validar instalação e inicialização. Uma alteração no APK invalida a assinatura original.

O script `tools/porting/decode-opentorque.ps1` baixa o Apktool oficial 3.0.3, valida o SHA-256 publicado pelo mantenedor, decodifica o APK localmente e produz um ZIP com recursos e arquivos Smali. O APK não é enviado para o GitHub pelo script.

## Próxima etapa obrigatória

1. Decodificar o APK OpenTorque com o script.
2. Comparar as classes Smali modificadas contra o APK original.
3. Identificar alterações de licença/Play Store, package identity, permissões e qualquer integração de terceiro.
4. Aplicar apenas as alterações aprovadas e necessárias, preservando as telas, dashboards, sensores, PID customizado, gráficos, alertas, plugins e protocolos existentes.
5. Integrar as melhorias brasileiras em uma camada separada, sem sobrescrever a lógica original.
6. Reconstruir e validar em CI; em seguida testar instalação, inicialização, Bluetooth/Wi-Fi e leitura real com adaptador/veículo.

**Não declarar o port concluído** antes de as etapas de comparação Smali, reconstrução e testes funcionais serem concluídas.
