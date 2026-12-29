# Calculadora Financeira

![Licença Apache 2.0](https://img.shields.io/badge/licen%C3%A7a-Apache%202.0-blue)
![Android 12+](https://img.shields.io/badge/Android-12%2B-3DDC84)
![Kotlin e Jetpack Compose](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF)

Calculadora financeira RPN para Android que segue o funcionamento da HP-12C, com visual inspirado na
One UI e as cores dinâmicas do sistema (Material You). Feita em Kotlin com Jetpack Compose, sem anúncios,
sem conta e sem acesso à internet. Projeto independente: veja o [aviso legal](#aviso-legal).

<p align="center">
  <img src="docs/prints/escuro.jpg" alt="Calculadora no tema escuro" width="300">
  &nbsp;
  <img src="docs/prints/claro.jpg" alt="Calculadora no tema claro" width="300">
</p>

<p align="center">
  <img src="docs/prints/telas-grandes.jpg" alt="Calculadora no tablet deitado, no dobrável aberto e no tablet em pé" width="820">
</p>

## Recursos

- **RPN de verdade:** pilha X, Y, Z, T e LSTx, 20 registradores e aritmética nos registradores.
- **Matemática financeira:** n, i, PV, PMT e FV com BEGIN/END, período fracionário e indicador C.
- **Fluxo de caixa:** CFo, CFj e Nj, com NPV e IRR.
- **Amortização, juros simples, porcentagens e datas** (D.MY/M.DY, DATE e ΔDYS).
- **Estatística e regressão linear, títulos (PRICE e YTM) e depreciação** (SL, SOYD e DB).
- **Modo de programação** como o da HP-12C, com até 99 linhas, desvios e testes condicionais.
- **Histórico, pilha e memória** num painel, e o estado guardado entre uma abertura e outra.
- **Retrato e paisagem**, tema claro e escuro, e ícone adaptável com camada para ícones temáticos.
- **Tablets e dobráveis:** histórico, pilha e memória sempre à vista, ao lado da calculadora. Meio aberto na mesa, o
  visor fica na metade de cima e as teclas na de baixo, sem nada em cima da dobra.
- **Inglês e português**, pelo idioma do sistema, com o separador decimal da região.

## Instalar

1. Baixe o APK da versão mais recente na aba [Releases](../../releases).
2. Abra o arquivo no celular e permita a instalação pelo navegador ou pelo app de arquivos, se o Android pedir.

Requer Android 12 ou mais novo. As versões são assinadas sempre com a mesma chave, então cada versão nova
instala por cima da anterior, sem perder o histórico.

## Compilar

Com o JDK 17 ou mais novo e o Android SDK:

```
./gradlew :engine:test        # testes do motor de cálculo
./gradlew :app:assembleDebug  # APK de teste
```

O APK de release assinado sai do GitHub Actions: ao publicar uma versão na aba Releases (por exemplo
`v1.0`), ele é gerado e anexado a ela. A chave fica fora do repositório, nos secrets do GitHub Actions:
`ASSINATURA_BASE64` (o arquivo `.jks` em base64), `ASSINATURA_SENHA`, `ASSINATURA_ALIAS` e, se for
diferente da senha do arquivo, `ASSINATURA_SENHA_CHAVE`.

## Estrutura

- `engine/`: motor de cálculo em Kotlin puro, sem Android, testável na JVM. Pilha RPN, registradores, TVM,
  fluxo de caixa, amortização, datas, estatística, títulos, depreciação e formatação de números.
- `app/`: interface em Compose: visor, teclado 5×8 no retrato e 10×4 na paisagem, painel de Histórico e de
  Pilha & Memória, tela Sobre com as licenças, e estado guardado com DataStore. A arrumação para cada tamanho de
  tela e posição da dobra é escolhida em `ScreenLayout.kt`.
- `tools/icone/`: script que gera os vetores do ícone.

## Testes

`./gradlew :engine:test` roda os casos da especificação original, exemplos conhecidos da HP-12C, as
correções da auditoria e os exemplos do manual do usuário (`ManualTest`), cada um com a página citada.
`./gradlew :app:testDebugUnitTest` confere a arrumação escolhida para cada tamanho de tela.

## Idiomas

Inglês (padrão, em `res/values`) e português (`res/values-pt`), pelo idioma do sistema ou pela escolha só
deste app nas configurações do Android. Para outro idioma, basta traduzir o `strings.xml` numa pasta
`values-xx`.

<details>
<summary><strong>Modo de programação</strong></summary>

Segue o manual do usuário da HP-12C (Seções 8 a 11):

- **f P/R** entra e sai do modo de programação; ao sair, volta para a linha 00. O visor mostra o número da
  linha e os códigos das teclas, como `04- 25` ou `07- 43,33 02`, e o indicador PRGM acende.
- A memória começa com 8 linhas e 20 registradores. A 9ª linha converte R.9 em mais 7 linhas, e assim por
  diante até 99 linhas e 7 registradores livres (R0 a R6). O valor guardado num registrador convertido se
  perde, e usar esse registrador depois dá Error 6. **g MEM** mostra, por exemplo, `P-15 r-19`.
- Gravar uma instrução substitui a da linha seguinte, sem empurrar as outras. **SST** e **g BST** andam pelas
  linhas; **g GTO . nn** vai para uma linha sem gravar.
- **R/S** roda o programa a partir da linha atual; um R/S no programa para, e outro continua. **g PSE** pausa
  por cerca de 1 segundo. **g x≤y** e **g x=0** executam a linha seguinte se for verdade e pulam uma se não for.
  **g GTO nn** desvia; GTO 00, ou passar da última linha, volta para 00 e para. Um erro para na linha que
  falhou. Qualquer tecla para o programa em execução.
- **SST** no modo de execução roda uma linha por vez e **f CLEAR PRGM** apaga o programa.
- O programa fica salvo junto com o resto do estado.
- Fora do manual: no modo de programação, **⌫** apaga a linha atual e sobe as seguintes (os números de linha
  nos GTO não mudam sozinhos).

</details>

<details>
<summary><strong>Diferenças conhecidas em relação à HP-12C</strong></summary>

- Cada resultado é arredondado para 10 algarismos, como na calculadora física, mas a conta por dentro é em
  ponto flutuante de 64 bits, e não em BCD: o 10º algarismo pode diferir.
- As somas da estatística guardam 15 algarismos, para a média e o desvio perderem menos precisão.
- AMORT, SOYD e DB aceitam até 100.000 períodos; acima disso, dão Error 5.
- O manual não diz se x̄ e s elevam a pilha; o app eleva, como as referências.
- A tecla ⌫ não existe na HP-12C.

</details>

<details>
<summary><strong>Ícone e tela de abertura</strong></summary>

O ícone é adaptável (teclas f, g e ENTER na frente, fundo cinza atrás) e tem camada monocromática para os
ícones temáticos do Android. Os vetores em `app/src/main/res/drawable/ic_launcher_*.xml` saem de
`tools/icone/gerar_icone.py` (requer fontTools, cairosvg e a fonte Inter). A tela de abertura usa a API do
Android 12+, com o fundo tirado da paleta do sistema.

Os seis ícones da interface (voltar, seta, fechar, histórico, informações e pilha) são desenho próprio, em
traço fino com pontas redondas, gerados por `tools/icones/gerar_icones.py`.

</details>

## Créditos e referências

O motor foi escrito do zero em Kotlin; nenhum código das referências abaixo foi copiado. Elas serviram para
comparar o comportamento.

#### Base funcional e referências
- [Account Contabilidade — HP-12C Online](https://www.accountcontabilidade.com.br/hp12c/) — referência
  funcional usada para mapear e comparar os recursos do motor financeiro (na versão HTML).
- [DevPauloVinicyus/clone-hp-12c](https://github.com/DevPauloVinicyus/clone-hp-12c) — referência de
  organização de teclado e interação web. O `hp12c.js` desse projeto segue o emulador de Elvis
  Pfützenreuter, usado aqui para conferir o arredondamento de n, a amortização e a pilha.
- [mscottsewell/HP12c](https://github.com/mscottsewell/HP12c) — referência de comportamento de pilha RPN
  e da regra de fim de mês nas datas de cupom de títulos.
- [performance/HP12c](https://github.com/performance/HP12c) — referência de algoritmos financeiros.
- [gergelyvagujhelyi/CalculatorM3](https://github.com/gergelyvagujhelyi/CalculatorM3) — referência para
  arquitetura Android em Kotlin com Material 3.

#### Tecnologias e bibliotecas
- App Android: Kotlin, Jetpack Compose, Material 3, AndroidX (Activity, Lifecycle, DataStore, Window) e
  kotlinx.serialization, todos sob a Apache License 2.0. O app usa a fonte do sistema e não embarca fontes.
- O desenho do ícone usa contornos de letras da fonte [Inter](https://rsms.me/inter/) (SIL Open Font
  License 1.1), convertidos em vetores por `tools/icone/gerar_icone.py`.

Detalhes em [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

## Aviso legal

Este é um projeto independente e não possui afiliação, patrocínio ou endosso da HP Inc., da Samsung ou
da Google. **HP** e **HP-12C** são marcas registradas da HP Inc. **One UI** e **Galaxy** são marcas da
Samsung Electronics. **Android** e **Material You** são marcas da Google LLC. Esses nomes aparecem só para
descrever o funcionamento e o estilo; o ícone do app e os ícones da interface são desenho próprio. O repositório não contém material da HP, como o manual ou imagens; os testes citam páginas do manual
do usuário só como referência.

## Licença

Copyright 2026 Yago Roberto Reis Costa.

Licenciado sob a [Apache License 2.0](LICENSE) (SPDX: `Apache-2.0`). Você pode usar, copiar, modificar e
distribuir o código, inclusive em projetos comerciais, desde que mantenha o aviso de copyright, a licença e
o arquivo [NOTICE](NOTICE). O software é fornecido "como está", sem garantias.
