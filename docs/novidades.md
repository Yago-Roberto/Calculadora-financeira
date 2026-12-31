## 1.1.1

**Visual**
- Ícone novo, com volume, no padrão da One UI 8.5.
- Fundo, cartões e textos secundários com as cores do sistema, no tema claro e no escuro. As cores das teclas continuam as mesmas.

## 1.1.0

**Novo**
- Tablets e dobráveis: histórico, pilha e memória ficam sempre à vista, ao lado da calculadora.
- No tablet em pé, o teclado tem as 10 colunas da HP-12C, com o histórico e a memória em cima.
- Dobrável meio aberto na mesa: o visor fica na metade de cima e as teclas na de baixo, sem nada em cima da dobra. Nos modelos tipo flip, a pilha aparece junto do visor.
- Funciona a partir do Android 12. Antes, pedia o Android 15.

No celular comum, a tela continua a mesma. Instale por cima da versão anterior: o histórico e a memória continuam.

## 1.0.1

**Corrigido**
- O app fechava com um número grande no lugar da data (DATE, ΔDYS, PRICE e YTM). Agora mostra Error 8.
- O app fechava com CFj quando n era negativo ou grande demais. Agora mostra Error 6.
- O app travava em AMORT, SOYD e DB com um número enorme de períodos. Agora mostra Error 5 acima de 100.000.
- Resultados guardam 10 algarismos, como na HP-12C. Antes, 0,29 × 100 seguido de INTG dava 28 em vez de 29, e 0,1 + 0,2 − 0,3 não dava zero, o que também enganava o teste x=0 nos programas.
- O desvio padrão de valores todos iguais dá zero. Antes podia dar Error 2.

O último centavo de alguns resultados pode mudar em relação à 1.0, por causa do arredondamento em 10 algarismos.
Instale por cima da versão anterior: o histórico e a memória continuam.

## 1.0

- Calculadora RPN com o funcionamento da HP-12C: TVM, fluxo de caixa (NPV e IRR), amortização, datas, estatística, títulos, depreciação e modo de programação.
- Visual inspirado na One UI, com as cores dinâmicas do sistema, claro e escuro.
- Histórico, pilha e memória num painel, e estado guardado entre aberturas.
- Inglês e português, pelo idioma do sistema.

Requer Android 15 ou mais novo.
