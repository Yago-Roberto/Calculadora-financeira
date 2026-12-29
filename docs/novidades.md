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
