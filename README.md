# Atividade Individual: Teste de Caixa Branca e Revisão de Código-Fonte

**Disciplina:** UX/UI e Testes de Software (AS406TSN1), UniFacens  
**Aluno:** Kauã Zonta Souza  **RA:** 251350  
**Cenário atribuído:** 3, processamento de pedidos (classe `ProcessadorPedidos`)

---

## 1. Introdução e identificação do cenário

O código-base é a classe `ProcessadorPedidos` (arquivo `original/ProcessadorPedidos.java`), recebida como captura de tela do editor. A captura começa na linha 2; a linha 1 não aparece nela e foi mantida em branco, para que a numeração de linhas deste relatório coincida com a da captura.

Os dois métodos principais, que têm grafo próprio (item 3.2 do enunciado), são:

| Método | Linhas | Função |
|---|---|---|
| `calcularAcrescimo(String pagamento, double subtotal, int parcelas)` | 6 a 23 | Acréscimo por forma de pagamento: PIX 0%, crédito à vista 3%, crédito parcelado 8%, qualquer outra forma 0%. |
| `processar(double[] precos, String pagamento, boolean vip, int parcelas)` | 25 a 45 | Soma os preços, aplica 10% de desconto VIP quando o subtotal passa de 100, soma o acréscimo e atualiza `ultimoTotal` e `aprovado`. |

`getUltimoTotal()` (L47-49) não tem grafo, como permite o enunciado.

**Interação entre os métodos:** `processar` chama `calcularAcrescimo` na linha 36, passando o subtotal já com desconto. Qualquer exceção lançada por `calcularAcrescimo` cai no `catch` de `processar` (L41). Essa interação aparece no grafo de `processar` (nó N10 e aresta N10→N13) e nos testes CT-P10 a CT-P12, CT-P19, CT-P20, CT-P25 e CT-P26.

### Premissas adotadas (especificação)

O enunciado não traz requisitos do sistema; o resultado esperado dos testes vem das premissas abaixo, que deduzi do código e de boas práticas. Se o professor definir outra regra, basta ajustar o resultado esperado do caso correspondente.

| ID | Premissa |
|---|---|
| P1 | Preço negativo, NaN ou infinito é inválido e o pedido é rejeitado com `IllegalArgumentException`. |
| P2 | Lista de preços nula ou vazia é inválida. |
| P3 | Forma de pagamento nula ou desconhecida é inválida; só PIX e CREDITO são suportados, sem diferenciar maiúsculas de minúsculas. |
| P4 | No crédito, parcelas deve ser >= 1; mais de 1 parcela usa 8% e exatamente 1 usa 3%. |
| P5 | O desconto VIP de 10% só vale para subtotal estritamente maior que 100. |
| P6 | Total = subtotal (com desconto) + acréscimo, arredondado em 2 casas; só é aprovado se o total for maior que zero. |
| P7 | O retorno de `processar` reflete somente o pedido atual, nunca o de um pedido anterior. |
| P8 | Nenhuma exceção é engolida: erros chegam ao chamador com mensagem. |

---

## 2. Instruções de execução

**Requisitos:** JDK 11 ou superior (testado com OpenJDK 21). O Python é opcional e serve apenas para regerar os diagramas.

### Estrutura do repositório

```
atividade-caixa-branca/
├── original/ProcessadorPedidos.java      # código-base, sem alterações
├── revisado/ProcessadorPedidos.java      # versão corrigida, refatorada e documentada (Javadoc)
├── revisado/docs/                        # Javadoc gerado em HTML (abrir index.html)
├── testes/
│   ├── TestesProcessadorPedidos.java     # 41 casos, rodam nas duas versões
│   ├── VerificaInviabilidade.java        # prova empírica do ramo inalcançável (só original)
│   └── executar_testes.sh                # compila e roda tudo
├── diagramas/                            # grafos (.png), fontes (.dot) e grafos.py
├── evidencias/                           # saídas dos testes, compilação e conferência dos grafos
├── PLANO_DE_TESTE.xlsx                   # modelo do professor, só a aba CAIXA BRANCA (ESTÁTICO) preenchida
└── README.md
```

### Rodar os testes (Linux, macOS, Git Bash ou WSL)

```bash
bash testes/executar_testes.sh
```

### Rodar manualmente (também funciona no PowerShell)

```
javac -encoding UTF-8 -d out/original original/ProcessadorPedidos.java testes/TestesProcessadorPedidos.java
java -cp out/original TestesProcessadorPedidos

javac -encoding UTF-8 -d out/revisado revisado/ProcessadorPedidos.java testes/TestesProcessadorPedidos.java
java -cp out/revisado TestesProcessadorPedidos
```

O programa de testes é o mesmo nas duas versões. A última linha da saída traz o resumo. Resultado obtido na execução que gerou as evidências:

| Versão | Casos | Passaram | Falharam |
|---|---|---|---|
| `original/` | 41 | 19 | 22 |
| `revisado/` | 41 | 41 | 0 |

As 22 falhas do original são intencionais: cada uma comprova um defeito da análise estática (item 7).

Para confirmar que a decisão da linha 37 nunca é falsa no original:

```
javac -encoding UTF-8 -d out/original original/ProcessadorPedidos.java testes/VerificaInviabilidade.java
java -cp out/original VerificaInviabilidade
```

Para regerar os diagramas e reconferir N, E, V(G), regiões e caminhos: `python3 diagramas/grafos.py` (requer `networkx`, `numpy` e Graphviz).

---

## 3. Análise estática

Os 22 achados estão registrados em `PLANO_DE_TESTE.xlsx`. Na aba **CAIXA BRANCA (ESTÁTICO)**, única preenchida, o topo segue o modelo do professor (checklist de 8 itens, com STATUS, artefato com erro e correções) e, logo abaixo, a tabela de detalhamento traz cada ocorrência (localização, descrição, categoria, severidade com justificativa, risco, recomendação, teste que evidencia e tratamento no revisado). Distribuição: 2 críticos, 5 altos, 7 médios e 8 baixos. Os números entre parênteses são os da tabela de detalhamento da planilha.

**Checklist do modelo (aba CAIXA BRANCA):** documentação, NÃO; nomenclatura de classes e arquivos, SIM; variáveis e constantes, NÃO (números mágicos); loop sem condição de parada, SIM (conforme); NullPointer não tratado, NÃO; variável não inicializada, SIM (conforme); arquitetura, N/A (o enunciado não define); tratamento de exceções, NÃO. STATUS indica conformidade com o item, como no exemplo do modelo.

**Tratamento de exceções, estado e retornos**
- (1, crítica) O `catch (RuntimeException e)` das linhas 41-43 está vazio: engole qualquer falha sem log e sem aviso.
- (2, crítica) `return aprovado;` (L44) devolve um campo (L4) que só muda para `true` (L39) e nunca é reiniciado. Depois de um pedido aprovado, um pedido que falha também devolve `true` (CT-P09).
- (19, média) O comentário da linha 42 diz que o estado anterior é preservado, mas o retorno pode ser de um pedido anterior; o chamador recebe só um boolean, sem mensagem.

**Validação de entrada, condições de borda e falhas lógicas**
- (3, alta) `if (total >= 0)` (L37) é sempre verdadeira: o subtotal só soma valores >= 0 e o acréscimo é >= 0. A aprovação nunca é negada; pedido vazio ou de valor zero é aprovado.
- (4, alta) `if (precos[i] >= 0)` (L29) descarta preço negativo e NaN em silêncio; o pedido segue aprovado com total menor.
- (5, alta) `precos.length` (L28) não trata lista nula (NPE engolida) nem vazia (aprovada com total 0).
- (6, média) Preço `Infinity` passa em `>= 0` e grava `ultimoTotal = Infinity`.
- (8, alta) `switch (pagamento)` (L8) com `null` gera NPE sem mensagem.
- (9, alta) `case "PIX"` e `case "CREDITO"` (L9, L12) diferenciam maiúsculas: `"credito"` cai no `default` e a taxa deixa de ser cobrada.
- (10, média) O `default` (L19-20) aceita qualquer forma desconhecida com acréscimo 0.
- (11, média) `parcelas > 1` (L13) trata 0 e negativos como compra à vista (3%).
- (12, média) `subtotal` negativo, em chamada direta ao método público, gera acréscimo negativo.
- (7, média) `double` para dinheiro, sem arredondamento: `0.1 + 0.2` dá `0.30000000000000004`.

**Documentação, nomenclatura, organização e responsabilidades**
- (13, baixa) `double acrescimo = 0;` (L7) nunca é usado, porque todos os ramos do switch o sobrescrevem; `case "PIX"` (L10) e `default` (L20) repetem a mesma atribuição.
- (14, baixa) Números mágicos `0.08`, `0.03`, `100` e `0.90`, e textos soltos `"PIX"` e `"CREDITO"`.
- (15, baixa) Nenhum Javadoc; regras como limite aberto ou fechado de 100 e ordem desconto/acréscimo não estão escritas.
- (16, baixa) `processar` mistura soma, desconto, acréscimo, aprovação e atualização de estado.
- (18, baixa) `getUltimoTotal()` devolve 0 tanto para "nenhum pedido" quanto para "total zero".
- (20, baixa) O acréscimo é calculado sobre o subtotal já descontado (L34 antes de L36), regra implícita que acopla os dois métodos.
- (21, baixa) Forma de pagamento como `String` e `for` com índice onde bastaria for-each.

**Concorrência e segurança**
- (17, média) A classe mutável não é thread-safe: duas threads sobrescrevem `ultimoTotal` e `aprovado`.
- (22, baixa) Segurança em sentido estrito não se aplica: não há rede, arquivo, banco ou credencial. O risco que resta é de integridade dos dados financeiros, tratado nos itens 4, 5, 6 e 12.

---

## 4. Grafos de fluxo de controle e convenções

Os grafos são do **código original**, antes das correções (item 3.1 do enunciado). Fontes: `diagramas/*.dot` e `diagramas/grafos.py`.

### Convenções

1. **Nó** é um bloco de comandos sequenciais ou uma decisão; a entrada é o primeiro nó (borda grossa) e a saída é o `return` (borda dupla).
2. **`break` e `return` entram na topologia**: o `break` leva ao `return` ao fim do switch (N3→N9 e N7→N9).
3. **Condição composta**: `vip && subtotal > 100` (L33) vira dois nós de decisão (N7 e N8), porque o `&&` usa curto-circuito e a segunda condição só é avaliada se `vip` for verdadeiro, prática descrita por Pressman e Maxim (2016) para condições compostas.
4. **`for`** vira três nós: inicialização (N2), condição (N3) e incremento (N6), com a aresta de retorno N6→N3.
5. **Exceções modeladas** (apenas em `processar`, único método com `try/catch`):
   - N3→N13: `precos.length` lança `NullPointerException` quando `precos == null`;
   - N10→N13: a chamada a `calcularAcrescimo` lança `RuntimeException` (na prática, NPE com `pagamento == null`).
6. **Exceções não modeladas**: as de `calcularAcrescimo`, porque o método não tem `catch` e a exceção sai dele (é testada diretamente em CT-A10 e aparece como a aresta N10→N13 de `processar`). Também não modelei `OutOfMemoryError` e `StackOverflowError`, por serem `Error`, não `RuntimeException`, e portanto não capturados. Acesso a `precos[i]` não gera exceção dentro do laço, pois `i < precos.length`.
7. **Aresta inalcançável**: N11→N14 (`total < 0`) está no grafo por ser parte da estrutura do código, mas é marcada como inalcançável (pontilhada); ver item 6.

### 4.1 Grafo de `calcularAcrescimo`

![Grafo de calcularAcrescimo](diagramas/calcularAcrescimo.png)

| Nó | Linhas | Conteúdo |
|---|---|---|
| N1 | 7 | `double acrescimo = 0;` (entrada) |
| N2 | 8 | `switch (pagamento)` (decisão com 3 saídas) |
| N3 | 9-11 | `case "PIX": acrescimo = 0; break;` |
| N4 | 12-13 | `case "CREDITO": if (parcelas > 1)` (decisão) |
| N5 | 14 | `acrescimo = subtotal * 0.08;` |
| N6 | 16 | `acrescimo = subtotal * 0.03;` |
| N7 | 18 | `break;` (junção do if/else) |
| N8 | 19-20 | `default: acrescimo = 0;` |
| N9 | 22 | `return acrescimo;` (saída; também o fim do switch, L21) |

Arestas (E = 11): N1→N2, N2→N3 (`"PIX"`), N2→N4 (`"CREDITO"`), N2→N8 (`default`), N3→N9 (`break`), N4→N5 (V), N4→N6 (F), N5→N7, N6→N7, N7→N9 (`break`), N8→N9.

### 4.2 Grafo de `processar`

![Grafo de processar](diagramas/processar.png)

| Nó | Linhas | Conteúdo |
|---|---|---|
| N1 | 26-27 | `double subtotal = 0; try {` (entrada) |
| N2 | 28 | `int i = 0` |
| N3 | 28 | `i < precos.length` (decisão; pode lançar NPE) |
| N4 | 29 | `if (precos[i] >= 0)` (decisão) |
| N5 | 30 | `subtotal += precos[i];` |
| N6 | 28 | `i++` |
| N7 | 33 | `vip` (decisão) |
| N8 | 33 | `subtotal > 100` (decisão) |
| N9 | 34 | `subtotal = subtotal * 0.90;` |
| N10 | 36 | `double total = subtotal + calcularAcrescimo(...)` (pode lançar exceção) |
| N11 | 37 | `if (total >= 0)` (decisão) |
| N12 | 38-39 | `ultimoTotal = total; aprovado = true;` |
| N13 | 41-43 | `catch (RuntimeException e) { }` (vazio) |
| N14 | 44 | `return aprovado;` (saída) |

Arestas normais (17): N1→N2, N2→N3, N3→N4 (V), N3→N7 (F, fim do laço), N4→N5 (V), N4→N6 (F), N5→N6, N6→N3, N7→N8 (V), N7→N10 (F), N8→N9 (V), N8→N10 (F), N9→N10, N10→N11, N11→N12 (V), N11→N14 (F, inalcançável), N12→N14.  
Arestas excepcionais (3): N3→N13, N10→N13, N13→N14.

---

## 5. Cálculo de V(G) por método

Todos os valores foram conferidos por `diagramas/grafos.py` (saída em `evidencias/verificacao_grafos.txt`).

| | `calcularAcrescimo` | `processar` |
|---|---|---|
| N (nós) | 9 | 14 |
| E (arestas) | 11 | 20 |
| P (componentes conectados) | 1 | 1 |
| **V(G) = E − N + 2P** | 11 − 9 + 2 = **4** | 20 − 14 + 2 = **8** |
| Decisões D (verificação) | 3, logo D + 1 = 4 | 7, logo D + 1 = 8 |
| Regiões (verificação) | 4 | 8 |

**Convenção para o `switch`:** um switch com n saídas conta como n − 1 decisões binárias. Em `calcularAcrescimo`, o switch tem 3 saídas (`"PIX"`, `"CREDITO"`, `default`) e conta 2; o `if (parcelas > 1)` conta 1; D = 3.

**Convenção para fluxos excepcionais:** cada aresta excepcional que sai de um nó acrescenta uma saída a ele e, portanto, uma decisão implícita (normal ou exceção). Em `processar`:
- N3 tem 3 saídas (V, F, exceção) e conta 2;
- N4, N7, N8 e N11 têm 2 saídas e contam 1 cada (4);
- N10 tem 2 saídas (normal e exceção) e conta 1.

D = 2 + 4 + 1 = 7, logo V(G) = 8. Sem as arestas excepcionais, o grafo teria N = 13, E = 17 e V(G) = 6.

**Regiões de `calcularAcrescimo` (4), conforme o desenho:**
- R1: entre o ramo `"PIX"` (N3) e o ramo `"CREDITO"` (N4 a N7);
- R2: losango do `if/else` (N4, N5, N6, N7);
- R3: entre o ramo `"CREDITO"` e o ramo `default` (N8);
- R4: região externa.

**Regiões de `processar` (8):**
- R1: N3, N4, N6, trecho do laço em que o preço é negativo (arestas 3→4, 4→6, 6→3);
- R2: N4, N5, N6, o `if (precos[i] >= 0)`;
- R3: N7, N8, N10, a condição `vip` (arestas 7→8, 8→10, 7→10);
- R4: N8, N9, N10, o desconto (arestas 8→9, 9→10, 8→10);
- R5: N11, N12, N14, a decisão de aprovação;
- R6: N3, N7, N10, N13, entre o fluxo normal e o desvio excepcional que sai de N3 e de N10 para N13;
- R7: N10, N11, N14, N13, entre o fluxo normal 10→11→14 e o desvio excepcional 10→13→14;
- R8: região externa.

O script conferiu que os dois grafos são planares e que a contagem de faces coincide com E − N + 2.

---

## 6. Caminhos básicos independentes

Cada caminho acrescenta pelo menos uma aresta ainda não percorrida pelos anteriores; o posto da matriz de caminhos foi calculado e é igual a V(G) nos dois métodos. Não se enumeram todos os caminhos possíveis (o laço de `processar` admite infinitos).

### `calcularAcrescimo` (V(G) = 4)

| Caminho | Nós | Condição de execução | Teste |
|---|---|---|---|
| A1 | 1-2-3-9 | `pagamento == "PIX"` | CT-A01 (e CT-A09, subtotal 0) |
| A2 | 1-2-4-5-7-9 | `"CREDITO"` e `parcelas > 1` | CT-A02 (e CT-A05, parcelas = 2) |
| A3 | 1-2-4-6-7-9 | `"CREDITO"` e `parcelas <= 1` | CT-A03 (e CT-A06, CT-A07) |
| A4 | 1-2-8-9 | qualquer outro valor não nulo (`default`) | CT-A04 |

### `processar` (V(G) = 8)

| Caminho | Nós | Decisões, iterações e exceções | Teste |
|---|---|---|---|
| C1 | 1-2-3-7-10-11-12-14 | zero iterações (`precos` vazio); `vip` falso; aprovado | CT-P01 |
| C2 | 1-2-3-4-6-3-7-10-11-12-14 | 1 iteração com preço negativo (descartado) | CT-P02 |
| C3 | 1-2-3-4-5-6-3-7-10-11-12-14 | 1 iteração com preço válido; `vip` falso | CT-P03 |
| C4 | 1-2-3-4-5-6-3-7-8-10-11-12-14 | `vip` verdadeiro e `subtotal <= 100` | CT-P04, CT-P13 |
| C5 | 1-2-3-4-5-6-3-7-8-9-10-11-12-14 | `vip` verdadeiro e `subtotal > 100` (desconto) | CT-P05, CT-P14 |
| C6 | 1-2-3-4-5-6-3-7-10-11-14 | `total < 0` (inalcançável com entradas reais; ver 7.3) | CT-P06 (test double) |
| C7 | 1-2-3-13-14 | exceção: `precos == null` | CT-P07 |
| C8 | 1-2-3-7-10-13-14 | exceção em `calcularAcrescimo` (`pagamento == null`) | CT-P08 (e CT-P27, CT-P25 com 1 iteração) |

As 20 arestas do grafo de `processar` e as 11 de `calcularAcrescimo` são cobertas pelos conjuntos acima.

---

## 7. Matriz de casos de teste e resultados

O código de teste está em `testes/TestesProcessadorPedidos.java`. A matriz tem duas partes: a especificação de cada caso (7.1) e o resultado nas duas versões (7.2). Valores monetários são comparados com tolerância de meio centavo, exceto CT-A12, CT-P17 e CT-P23, que usam comparação exata de propósito (precisão e valor inicial). A situação "falhou" no original significa que o comportamento observado diverge da premissa indicada, ou seja, evidencia um defeito.

### 7.1 Especificação dos casos

| ID | Método | Caminho | Entrada | Pré-condição | Resultado esperado |
|---|---|---|---|---|---|
| CT-A01 | calcularAcrescimo | A1 (1-2-3-9) | ("PIX", 100.0, 1) | objeto novo | retorna 0.00 (PIX não tem acréscimo) |
| CT-A02 | calcularAcrescimo | A2 (1-2-4-5-7-9) | ("CREDITO", 100.0, 3) | objeto novo | retorna 8.00 (crédito parcelado, 8%) |
| CT-A03 | calcularAcrescimo | A3 (1-2-4-6-7-9) | ("CREDITO", 100.0, 1) | objeto novo | retorna 3.00 (crédito à vista, 3%) |
| CT-A04 | calcularAcrescimo | A4 (1-2-8-9) | ("DEBITO", 100.0, 1) | objeto novo | IllegalArgumentException (forma de pagamento não suportada, P3) |
| CT-A05 | calcularAcrescimo | A2 (limite: parcelas = 2) | ("CREDITO", 100.0, 2) | objeto novo | retorna 8.00 (2 é o menor valor com taxa de 8%) |
| CT-A06 | calcularAcrescimo | A3 (parcelas inválida = 0) | ("CREDITO", 100.0, 0) | objeto novo | IllegalArgumentException (parcelas < 1, P4) |
| CT-A07 | calcularAcrescimo | A3 (parcelas inválida = -1) | ("CREDITO", 100.0, -1) | objeto novo | IllegalArgumentException (parcelas < 1, P4) |
| CT-A08 | calcularAcrescimo | A4 no original (default); A2 esperado | ("credito", 100.0, 3) | objeto novo | retorna 8.00 (forma de pagamento sem diferenciar maiúsculas, P3) |
| CT-A09 | calcularAcrescimo | A1 (limite: subtotal = 0) | ("PIX", 0.0, 1) | objeto novo | retorna 0.00 |
| CT-A10 | calcularAcrescimo | 1-2 (exceção implícita no switch) | (null, 100.0, 1) | objeto novo | IllegalArgumentException (forma de pagamento obrigatória, P3) |
| CT-A11 | calcularAcrescimo | A2 (subtotal negativo) | ("CREDITO", -50.0, 3) | objeto novo | IllegalArgumentException (subtotal negativo, P1) |
| CT-A12 | calcularAcrescimo | A3 (precisão monetária) | ("CREDITO", 33.33, 1) | objeto novo | retorna exatamente 1.0 (3% de 33.33 = 0.9999 arredondado em 2 casas, P6) |
| CT-A13 | calcularAcrescimo | A2 (limite: subtotal = 0) | ("CREDITO", 0.0, 2) | objeto novo | retorna 0.00 |
| CT-A14 | calcularAcrescimo | A4 (string vazia) | ("", 100.0, 1) | objeto novo | IllegalArgumentException (forma de pagamento não suportada, P3) |
| CT-P01 | processar | C1 (1-2-3-7-10-11-12-14) | precos={}, "PIX", vip=false, 1 | objeto novo | IllegalArgumentException (pedido sem itens, P2) |
| CT-P02 | processar | C2 (1-2-3-4-6-3-7-10-11-12-14) | precos={-10.0}, "PIX", vip=false, 1 | objeto novo | IllegalArgumentException (preço negativo, P1) |
| CT-P03 | processar | C3 (1-2-3-4-5-6-3-7-10-11-12-14) | precos={50.0}, "PIX", vip=false, 1 | objeto novo | retorna true; ultimoTotal=50.00 |
| CT-P04 | processar | C4 (1-2-3-4-5-6-3-7-8-10-11-12-14) | precos={50.0}, "PIX", vip=true, 1 | objeto novo | retorna true; ultimoTotal=50.00 (VIP sem desconto: subtotal <= 100) |
| CT-P05 | processar | C5 (1-2-3-4-5-6-3-7-8-9-10-11-12-14) | precos={200.0}, "PIX", vip=true, 1 | objeto novo | retorna true; ultimoTotal=180.00 (desconto VIP de 10%) |
| CT-P06 | processar | C6 (1-2-3-4-5-6-3-7-10-11-14) | precos={50.0}, "PIX", vip=false, 1 | TEST DOUBLE: subclasse sobrescreve calcularAcrescimo e devolve -1000.0 | retorna false; ultimoTotal=0.00 (total <= 0 não é aprovado) |
| CT-P07 | processar | C7 (1-2-3-13-14) | precos=null, "PIX", vip=false, 1 | objeto novo | IllegalArgumentException (lista de preços nula, P2) |
| CT-P08 | processar | C8 (1-2-3-7-10-13-14) | precos={}, pagamento=null, vip=false, 1 | objeto novo | IllegalArgumentException (pedido sem itens e forma de pagamento nula, P2 e P3) |
| CT-P27 | processar | C8 com 1 iteração (1-2-3-4-5-6-3-7-10-13-14) | precos={50.0}, pagamento=null, vip=false, 1 | objeto novo | IllegalArgumentException (forma de pagamento obrigatória, P3) |
| CT-P09 | processar | C3 seguido de C7 (estado entre chamadas) | 1º: precos={50.0}, "PIX", false, 1; 2º: precos=null, "PIX", false, 1 | mesmo objeto nas duas chamadas | 1º retorna true; 2º lança IllegalArgumentException (P7); ultimoTotal continua 50.00 |
| CT-P10 | processar + calcularAcrescimo | C3 + A2 | precos={100.0}, "CREDITO", vip=false, 3 | objeto novo | retorna true; ultimoTotal=108.00 |
| CT-P11 | processar + calcularAcrescimo | C3 + A3 | precos={100.0}, "CREDITO", vip=false, 1 | objeto novo | retorna true; ultimoTotal=103.00 |
| CT-P12 | processar + calcularAcrescimo | C5 + A2 | precos={200.0}, "CREDITO", vip=true, 3 | objeto novo | retorna true; ultimoTotal=194.40 (180.00 + 8% de 180.00) |
| CT-P13 | processar | C4 (limite: subtotal = 100) | precos={100.0}, "PIX", vip=true, 1 | objeto novo | retorna true; ultimoTotal=100.00 (sem desconto: a regra é subtotal > 100) |
| CT-P14 | processar | C5 (limite: subtotal = 100.01) | precos={100.01}, "PIX", vip=true, 1 | objeto novo | retorna true; ultimoTotal=90.01 (desconto aplicado logo acima de 100) |
| CT-P15 | processar | C2 + C3 (NaN segue a aresta 4→6) | precos={NaN, 10.0}, "PIX", vip=false, 1 | objeto novo | IllegalArgumentException (preço inválido, P1) |
| CT-P16 | processar | C3 (preço infinito) | precos={Infinity}, "PIX", vip=false, 1 | objeto novo | IllegalArgumentException (preço inválido, P1) |
| CT-P17 | processar | C3 com 2 iterações (precisão monetária) | precos={0.1, 0.2}, "PIX", vip=false, 1 | objeto novo | retorna true; ultimoTotal exatamente 0.3 (P6) |
| CT-P18 | processar | C3 (limite: total = 0) | precos={0.0}, "PIX", vip=false, 1 | objeto novo | retorna false; ultimoTotal=0.00 (total não positivo não é aprovado, P6) |
| CT-P19 | processar + calcularAcrescimo | C3 + A3 (parcelas = 0) | precos={100.0}, "CREDITO", vip=false, 0 | objeto novo | IllegalArgumentException (parcelas < 1, P4) |
| CT-P20 | processar + calcularAcrescimo | C3 + A4 no original; A2 esperado | precos={100.0}, "credito", vip=false, 3 | objeto novo | retorna true; ultimoTotal=108.00 (acréscimo de 8% não pode ser perdido por causa de minúsculas) |
| CT-P21 | processar | C3 com 3 iterações do laço | precos={10.0, 20.5, 30.0}, "PIX", vip=false, 1 | objeto novo | retorna true; ultimoTotal=60.50 |
| CT-P22 | processar | C3 + C2 (2 iterações: item válido e inválido) | precos={50.0, -10.0}, "PIX", vip=false, 1 | objeto novo | IllegalArgumentException (item inválido não pode ser descartado em silêncio, P1) |
| CT-P23 | getUltimoTotal | (sem grafo) | - | objeto novo, nenhum pedido processado | retorna 0.00 |
| CT-P24 | processar | C3 duas vezes (atualização do estado) | 1º: precos={50.0}; 2º: precos={80.0} ("PIX", false, 1) | mesmo objeto nas duas chamadas | ambos retornam true; ultimoTotal=80.00 |
| CT-P25 | processar | C8 com 1 iteração, por test double (aresta 10→13) | precos={50.0}, "PIX", vip=false, 1 | TEST DOUBLE: subclasse faz calcularAcrescimo lançar IllegalStateException | a IllegalStateException chega ao chamador (P8: nenhuma exceção é engolida) |
| CT-P26 | processar + calcularAcrescimo | C5 + A2 (interação entre os métodos) | precos={200.0}, "CREDITO", vip=true, 3 | TEST DOUBLE: spy registra a chamada a calcularAcrescimo | calcularAcrescimo é chamado 1 vez com ("CREDITO", 180.00, 3), ou seja, sobre o subtotal já com desconto; total 194.40 |

### 7.2 Resultados

| ID | Original: observado | Original | Revisado: observado | Revisado |
|---|---|---|---|---|
| CT-A01 | retornou 0.0 | PASSOU | retornou 0.0 | PASSOU |
| CT-A02 | retornou 8.0 | PASSOU | retornou 8.0 | PASSOU |
| CT-A03 | retornou 3.0 | PASSOU | retornou 3.0 | PASSOU |
| CT-A04 | não lançou exceção; retornou 0.0 | FALHOU | lançou IllegalArgumentException: Forma de pagamento não suportada: "DEBITO" (use PIX ou CREDITO). | PASSOU |
| CT-A05 | retornou 8.0 | PASSOU | retornou 8.0 | PASSOU |
| CT-A06 | não lançou exceção; retornou 3.0 | FALHOU | lançou IllegalArgumentException: Número de parcelas inválido: 0 (mínimo 1). | PASSOU |
| CT-A07 | não lançou exceção; retornou 3.0 | FALHOU | lançou IllegalArgumentException: Número de parcelas inválido: -1 (mínimo 1). | PASSOU |
| CT-A08 | retornou 0.0 | FALHOU | retornou 8.0 | PASSOU |
| CT-A09 | retornou 0.0 | PASSOU | retornou 0.0 | PASSOU |
| CT-A10 | lançou NullPointerException: Cannot invoke "String.hashCode()" because "<local7>" is null | FALHOU | lançou IllegalArgumentException: A forma de pagamento é obrigatória. | PASSOU |
| CT-A11 | não lançou exceção; retornou -4.0 | FALHOU | lançou IllegalArgumentException: Valor inválido para subtotal: -50.0 | PASSOU |
| CT-A12 | retornou 0.9998999999999999 | FALHOU | retornou 1.0 | PASSOU |
| CT-A13 | retornou 0.0 | PASSOU | retornou 0.0 | PASSOU |
| CT-A14 | não lançou exceção; retornou 0.0 | FALHOU | lançou IllegalArgumentException: Forma de pagamento não suportada: "" (use PIX ou CREDITO). | PASSOU |
| CT-P01 | não lançou exceção; retornou true; ultimoTotal=0.0 | FALHOU | lançou IllegalArgumentException: O pedido deve ter ao menos um item (lista de preços nula ou vazia).; ultimoTotal=0.0 | PASSOU |
| CT-P02 | não lançou exceção; retornou true; ultimoTotal=0.0 | FALHOU | lançou IllegalArgumentException: Valor inválido para preço do item 0: -10.0; ultimoTotal=0.0 | PASSOU |
| CT-P03 | retornou true; ultimoTotal=50.0 | PASSOU | retornou true; ultimoTotal=50.0 | PASSOU |
| CT-P04 | retornou true; ultimoTotal=50.0 | PASSOU | retornou true; ultimoTotal=50.0 | PASSOU |
| CT-P05 | retornou true; ultimoTotal=180.0 | PASSOU | retornou true; ultimoTotal=180.0 | PASSOU |
| CT-P06 | retornou false; ultimoTotal=0.0 | PASSOU | retornou false; ultimoTotal=0.0 | PASSOU |
| CT-P07 | não lançou exceção; retornou false; ultimoTotal=0.0 | FALHOU | lançou IllegalArgumentException: O pedido deve ter ao menos um item (lista de preços nula ou vazia).; ultimoTotal=0.0 | PASSOU |
| CT-P08 | não lançou exceção; retornou false; ultimoTotal=0.0 | FALHOU | lançou IllegalArgumentException: O pedido deve ter ao menos um item (lista de preços nula ou vazia).; ultimoTotal=0.0 | PASSOU |
| CT-P27 | não lançou exceção; retornou false; ultimoTotal=0.0 | FALHOU | lançou IllegalArgumentException: A forma de pagamento é obrigatória.; ultimoTotal=0.0 | PASSOU |
| CT-P09 | 1º=true; 2º retornou true SEM lançar exceção (resultado do pedido anterior); ultimoTotal=50.0 | FALHOU | 1º=true; 2º lançou IllegalArgumentException; ultimoTotal=50.0 | PASSOU |
| CT-P10 | retornou true; ultimoTotal=108.0 | PASSOU | retornou true; ultimoTotal=108.0 | PASSOU |
| CT-P11 | retornou true; ultimoTotal=103.0 | PASSOU | retornou true; ultimoTotal=103.0 | PASSOU |
| CT-P12 | retornou true; ultimoTotal=194.4 | PASSOU | retornou true; ultimoTotal=194.4 | PASSOU |
| CT-P13 | retornou true; ultimoTotal=100.0 | PASSOU | retornou true; ultimoTotal=100.0 | PASSOU |
| CT-P14 | retornou true; ultimoTotal=90.009 | PASSOU | retornou true; ultimoTotal=90.01 | PASSOU |
| CT-P15 | não lançou exceção; retornou true; ultimoTotal=10.0 | FALHOU | lançou IllegalArgumentException: Valor inválido para preço do item 0: NaN; ultimoTotal=0.0 | PASSOU |
| CT-P16 | não lançou exceção; retornou true; ultimoTotal=Infinity | FALHOU | lançou IllegalArgumentException: Valor inválido para preço do item 0: Infinity; ultimoTotal=0.0 | PASSOU |
| CT-P17 | retornou true; ultimoTotal=0.30000000000000004 | FALHOU | retornou true; ultimoTotal=0.3 | PASSOU |
| CT-P18 | retornou true; ultimoTotal=0.0 | FALHOU | retornou false; ultimoTotal=0.0 | PASSOU |
| CT-P19 | não lançou exceção; retornou true; ultimoTotal=103.0 | FALHOU | lançou IllegalArgumentException: Número de parcelas inválido: 0 (mínimo 1).; ultimoTotal=0.0 | PASSOU |
| CT-P20 | retornou true; ultimoTotal=100.0 | FALHOU | retornou true; ultimoTotal=108.0 | PASSOU |
| CT-P21 | retornou true; ultimoTotal=60.5 | PASSOU | retornou true; ultimoTotal=60.5 | PASSOU |
| CT-P22 | não lançou exceção; retornou true; ultimoTotal=50.0 | FALHOU | lançou IllegalArgumentException: Valor inválido para preço do item 1: -10.0; ultimoTotal=0.0 | PASSOU |
| CT-P23 | retornou 0.0 | PASSOU | retornou 0.0 | PASSOU |
| CT-P24 | 1º=true; 2º=true; ultimoTotal=80.0 | PASSOU | 1º=true; 2º=true; ultimoTotal=80.0 | PASSOU |
| CT-P25 | não lançou exceção; retornou false; ultimoTotal=0.0 | FALHOU | lançou IllegalStateException: falha interna simulada; ultimoTotal=0.0 | PASSOU |
| CT-P26 | retornou true; chamadas=1; pagamento=CREDITO; subtotal=180.0; parcelas=3; ultimoTotal=194.4 | PASSOU | retornou true; chamadas=1; pagamento=CREDITO; subtotal=180.0; parcelas=3; ultimoTotal=194.4 | PASSOU |

Evidências reproduzíveis: `evidencias/saida_original.txt`, `evidencias/saida_revisado.txt` e as versões `.tsv`. A prova de que a decisão da linha 37 é invariável está em `evidencias/inviabilidade_original.txt`: 200.000 pedidos aleatórios, com valores negativos, NaN, infinitos e muito grandes, tiveram 200.000 retornos `true` e nenhum `false`.

![Testes no código original](evidencias/print_testes_original.png)

![Testes no código revisado](evidencias/print_testes_revisado.png)


**O que as falhas do original provam**
- Retorno obsoleto: CT-P09 mostra que o segundo pedido (com preços nulos) devolve `true` sem lançar exceção, herdando o resultado do primeiro.
- Exceções engolidas: CT-P07, CT-P08, CT-P25 e CT-P27 devolvem `false` sem nenhum aviso.
- Aprovação sem critério: CT-P01, CT-P02, CT-P18 e CT-P22 aprovam pedidos vazios, de valor zero ou com item inválido.
- Preços NaN e infinitos: CT-P15 descarta o NaN em silêncio e CT-P16 grava `ultimoTotal = Infinity`.
- Cobrança a menos: CT-A08 e CT-P20 mostram `"credito"` sem acréscimo.
- Precisão: CT-A12 e CT-P17 mostram `0.9998999999999999` e `0.30000000000000004`.

### 7.3 Caminhos que dependem de condições difíceis de induzir e estratégias de simulação

| Caminho / aresta | Por que é difícil induzir | Estratégia usada ou adequada |
|---|---|---|
| C6, aresta N11→N14 (`total < 0`) | Com entradas reais é impossível: subtotal e acréscimo nunca são negativos. | **Test double (stub)**: subclasse anônima sobrescreve `calcularAcrescimo` e devolve −1000.0, o que torna o total negativo (CT-P06). Possível porque o método é público e não final e `processar` o chama pela referência `this`. |
| Aresta N10→N13 com exceção diferente de NPE | `calcularAcrescimo` só lança NPE com `pagamento == null`; outra falha interna não pode ser causada por entrada. | **Stub com falha injetada**: subclasse cuja `calcularAcrescimo` lança `IllegalStateException` (CT-P25). |
| Interação entre os métodos | Não se vê por fora que o acréscimo é calculado sobre o subtotal já descontado. | **Spy**: subclasse registra os argumentos recebidos e delega ao código real (CT-P26: 1 chamada, com subtotal 180.00). |
| Concorrência (item 17) | Condição de corrida depende de intercalação de threads. | Teste com várias threads e sincronização (`CountDownLatch`); **não implementado**, registrado como limitação. |
| Dependências externas em geral | Não há rede, arquivo nem banco neste cenário. | Uma refatoração melhor seria injetar uma interface `CalculadoraAcrescimo` e usar um mock (por exemplo, Mockito), o que evitaria a herança nos testes. |

---

## 8. Correções implementadas e comparação antes/depois

Arquivo: `revisado/ProcessadorPedidos.java` (o original permanece intacto em `original/`). A assinatura pública foi mantida, o que permite rodar os mesmos 41 testes nas duas versões.

**Correções**
1. **Catch vazio removido** (nº 1): entradas validadas no início e exceções propagadas com mensagem; nenhum `catch` no código.
2. **Retorno obsoleto eliminado** (nº 2): o campo `aprovado` deixou de existir; o retorno é calculado a cada chamada.
3. **Regra de aprovação real** (nº 3): aprova somente se `total > 0`, e só então atualiza `ultimoTotal`.
4. **Entradas validadas** (nº 4, 5, 6, 8, 9, 10, 11, 12): preços negativos, NaN e infinitos, lista nula ou vazia, pagamento nulo ou desconhecido e parcelas inválidas lançam `IllegalArgumentException`; pagamento aceita `"pix"`, `"Credito"` e variações de maiúsculas e espaços.
5. **Precisão monetária** (nº 7): `BigDecimal` com 2 casas e `RoundingMode.HALF_UP`; a API pública continua em `double`.
6. **Legibilidade e documentação** (nº 13, 14, 15, 19, 20): constantes nomeadas, Javadoc com as premissas, métodos auxiliares, redundâncias removidas.

### Refatoração aplicada (catálogo da aula 09)

A refatoração mudou a estrutura interna sem alterar o comportamento externo; os mesmos 41 testes serviram de rede de segurança (regressão) e passam 41/41 depois dela.

| Técnica do catálogo | Onde foi aplicada |
|---|---|
| Extrair método | `somarPrecos` e `aplicarDescontoVip` saíram de `processar`; `normalizarPagamento`, `valorMonetario` e `arredondar` concentram validação e arredondamento. |
| Consolidar duplicações | A validação de valor monetário (negativo, NaN, infinito) existia em dois pontos e agora está só em `valorMonetario`; o arredondamento está só em `arredondar`. |
| Simplificar condicionais | O ternário `parcelas > 1 ? 8% : 3%` e a validação no início de `processar` substituíram ramos aninhados e o `catch` vazio. |
| Substituir número mágico por constante | `0.08`, `0.03`, `100` e `0.90` viraram constantes nomeadas. |
| Dividir métodos grandes | `processar` deixou de somar, descontar e validar tudo no mesmo corpo. |

### Documentação (Javadoc)

Classe, métodos e constantes têm Javadoc com `@param`, `@return`, `@throws`, `@author` e `@version`; a classe de teste também. O HTML está em `revisado/docs/` (abrir `index.html`) e foi gerado com:

```
javadoc -author -version -encoding UTF-8 -private -d revisado/docs revisado/ProcessadorPedidos.java
```

![Javadoc gerado](evidencias/print_javadoc.png)

### Branches (aula 09)

Sugestão de fluxo no GitHub: `main` com o código original e os testes; branch `Refatoracao` com `revisado/`, o Javadoc e a comparação desta seção.

### Comparação antes e depois
| Aspecto | Original | Revisado | Evidência |
|---|---|---|---|
| Segurança (integridade dos dados) | Aceita NaN e infinito, descarta negativos, grava `Infinity` | Valida toda entrada na fronteira da classe | CT-P02, CT-P15, CT-P16, CT-P22 |
| Confiabilidade | Retorna resultado de pedido anterior; aprova tudo | Retorno só do pedido atual; aprova se total > 0 | CT-P09, CT-P18, CT-P01 |
| Tratamento de erros | `catch` vazio; NPE sem mensagem | `IllegalArgumentException` com mensagem; nada engolido | CT-P07, CT-P08, CT-P25, CT-A10 |
| Precisão | `double`: 0.30000000000000004 | `BigDecimal`: 0.3 | CT-P17, CT-A12 |
| Cobrança | `"credito"` sem acréscimo | Acréscimo correto | CT-A08, CT-P20 |
| Legibilidade | Números mágicos, sem Javadoc | Constantes, Javadoc e métodos pequenos | análise estática |
| Testes | 19 de 41 passam | 41 de 41 passam | evidências |

### Complexidade ciclomática antes e depois

| Método | Original (convenção da atividade, com arestas excepcionais) | Original (só decisões) | Revisado (só decisões) |
|---|---|---|---|
| `calcularAcrescimo` | 4 | 4 | 5 |
| `processar` | 8 | 6 | 4 |
| `somarPrecos` (novo) | n/a | n/a | 2 |
| `aplicarDescontoVip` (novo) | n/a | n/a | 3 |
| `normalizarPagamento` (novo) | n/a | n/a | 2 |
| `valorMonetario` (novo) | n/a | n/a | 3 |
| `arredondar` (novo) | n/a | n/a | 1 |

Os valores do original são os dos grafos desenhados. Os do revisado foram contados à mão pelo método D + 1, em que cada `if`, `for`, `case` (exceto `default`), `&&`, `||` e operador ternário conta 1:
- `calcularAcrescimo`: 2 `case` + `if (parcelas < 1)` + ternário = 4, logo V(G) = 5;
- `processar`: `if` + `||` (2) + `if (total...)` (1) = 3, logo V(G) = 4 (o laço e o desconto passaram para `somarPrecos`, V(G) = 2, e `aplicarDescontoVip`, V(G) = 3 com `if` e `&&`).

O V(G) de `calcularAcrescimo` subiu de 4 para 5 porque foram acrescentadas validações, e o de `processar` caiu de 8 para 4 porque deixou de haver `catch` (e, com ele, arestas excepcionais) e o laço e o desconto foram extraídos. Como o enunciado permite, não se buscou reduzir V(G): a complexidade que entrou é essencial, pois cada decisão nova é uma validação que antes faltava, e nenhum método passa de 5.

---

## 9. Limitações

- **Especificação inferida.** Sem documento de requisitos, as regras P1 a P8 são minha interpretação. Em especial, rejeitar formas de pagamento desconhecidas (P3) e aprovar só com total > 0 (P6) são decisões de projeto que mudam o comportamento do original.
- **Linha 1 do original.** A captura não mostra a linha 1 (talvez uma declaração de pacote ou importação); ela foi mantida em branco.
- **Sem framework de testes nem medidor de cobertura.** Usei um programa de testes em Java puro, sem JUnit, para que rode sem dependências. A cobertura de caminhos decorre do planejamento (item 6) e não foi medida com ferramenta como JaCoCo.
- **V(G) do revisado contado à mão**, sem desenhar os grafos da versão revisada.
- **Concorrência não testada** (nº 17); a classe revisada continua não sendo thread-safe, e isso está documentado no Javadoc.
- **Ambiente de execução.** Os testes foram executados com OpenJDK 21 em Linux. Os comandos manuais do item 2 são independentes de sistema, mas não os executei em Windows.
- **Exceções não modeladas** nos grafos: as do item 4 (convenção 6).
- **Planilha.** Das abas do modelo do professor foi mantida só a CAIXA BRANCA (ESTÁTICO), a única a preencher segundo o enunciado; o checklist e o detalhamento dos 22 achados estão nela.

---

## 10. Conclusão

A análise do cenário 3 encontrou 22 ocorrências, duas críticas: um `catch` vazio que esconde qualquer falha e um campo `aprovado` que faz o método devolver o resultado de um pedido anterior. Os grafos têm V(G) = 4 para `calcularAcrescimo` e V(G) = 8 para `processar`, conferidos por contagem de arestas e nós, decisões, regiões e posto da matriz de caminhos. Dos 8 caminhos básicos de `processar`, um (`total < 0`) é inalcançável com entradas reais, o que revela uma decisão invariável; ele só foi executado com um test double. Os 41 casos de teste, que rodam nas duas versões, mostraram 22 falhas no original, cada uma ligada a um defeito, e nenhuma no revisado. A versão revisada corrige os problemas de maior risco, sem capturas vazias, e documenta suas premissas.

### Referências

- PRESSMAN, Roger S.; MAXIM, Bruce R. *Engenharia de Software: Uma Abordagem Profissional*. 8. ed. Porto Alegre: AMGH, 2016.
- Material da disciplina: *UX/UI e Testes de Software (AS406TSN1)*, aula 10, Teste de Caixa Branca (grafo de fluxo, complexidade ciclomática, caminhos básicos), e aula 09, testes funcionais, refatoração e documentação.
