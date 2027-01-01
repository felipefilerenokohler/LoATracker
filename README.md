# Kohler Survey AI

Aplicativo Android inicial para ajudar a ler e organizar pesquisas remuneradas.

## O que esta versão faz
- Importa uma captura de tela ou imagem escolhida pelo usuário.
- Extrai texto em português/inglês usando Google ML Kit Text Recognition.
- Mantém um perfil de fatos informado pelo usuário no armazenamento local do aparelho.
- Destaca linhas que parecem perguntas e apresenta um checklist de consistência.
- Permite copiar o texto extraído.

## Limites importantes
Esta versão não é um modelo generativo, não responde automaticamente, não contorna triagens e não promete elegibilidade ou ganhos. Ela não inventa dados pessoais. O usuário deve responder às pesquisas com informações verdadeiras e respeitar as regras da plataforma.

## Build
O GitHub Actions compila o APK debug em cada push na branch main e publica o artefato ZIP na execução do workflow.
Também é possível compilar localmente com JDK 17 e Gradle:
`gradle assembleDebug`

O APK fica em `app/build/outputs/apk/debug/app-debug.apk`.

Build workflow configured for Android debug APK.\n