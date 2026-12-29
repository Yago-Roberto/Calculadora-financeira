# Avisos de terceiros

O código deste repositório é Copyright 2026 Yago Roberto Reis Costa, sob a Apache License 2.0 (Apache-2.0; ver `LICENSE` e `NOTICE`).
O app usa os componentes abaixo, cada um sob a sua própria licença. Nenhum deles impede a distribuição sob a Apache 2.0.

## Bibliotecas do app (Apache License 2.0)

- Kotlin standard library — JetBrains s.r.o. e colaboradores
- kotlinx.serialization — JetBrains s.r.o. e colaboradores
- AndroidX: Core, Activity, Lifecycle, DataStore, Window — The Android Open Source Project
- Jetpack Compose (UI, Foundation, Material 3) — The Android Open Source Project

## Ícones

O ícone do app e os seis ícones da interface (`app/src/main/res/drawable/ic_*.xml`) são desenho próprio, sob a
mesma Apache 2.0 do resto do código. Os da interface saem de `tools/icones/gerar_icones.py` e seguem só o estilo
de linhas finas e cantos redondos da One UI; nenhum desenho de terceiros foi copiado.

## Ferramentas de build e testes (não vão dentro do app)

- Gradle Wrapper (`gradle/wrapper/gradle-wrapper.jar`) — Gradle Inc. Apache License 2.0.
- Android Gradle Plugin e plugins do Kotlin — Google e JetBrains. Apache License 2.0.
- kotlin-test — JetBrains. Apache License 2.0.
- JUnit 4 — JUnit team. Eclipse Public License 1.0. Usado só nos testes do motor; não é distribuído.

Texto da Apache License 2.0: `app/src/main/res/raw/licenca_apache2.txt` (o mesmo que o app mostra em
Sobre) e https://www.apache.org/licenses/LICENSE-2.0

## Fonte usada no desenho do ícone (SIL Open Font License 1.1)

- Inter — Copyright (c) 2016 The Inter Project Authors (https://github.com/rsms/inter).
  Só os contornos das letras f, g, E, N, T e R foram convertidos em vetores para o ícone; a fonte em si
  não é distribuída com o app.

Texto da licença: https://openfontlicense.org

## Referências consultadas (nenhum código copiado)

- performance/HP12c — MIT
- mscottsewell/HP12c — ISC (segundo o package.json do projeto)
- DevPauloVinicyus/clone-hp-12c — termo de licença próprio do autor
- gergelyvagujhelyi/CalculatorM3
- Account Contabilidade — HP-12C Online

Serviram só para comparar o comportamento do motor; o código do app foi escrito do zero.
