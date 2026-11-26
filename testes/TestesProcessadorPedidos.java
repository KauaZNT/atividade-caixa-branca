import java.io.PrintStream;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;

/**
 * Programa de testes repetível (sem bibliotecas externas) para a classe ProcessadorPedidos.
 *
 * Os MESMOS casos rodam contra original/ e contra revisado/. O resultado esperado vem da
 * especificação adotada (premissas P1 a P8 do README), por isso alguns casos FALHAM no original
 * e isso é intencional: cada falha comprova um defeito apontado na análise estática.
 *
 * Uso:  java -cp <pasta-das-classes> TestesProcessadorPedidos [--tsv]
 *
 * @author <NOME COMPLETO>
 * @version 1.1
 */
public class TestesProcessadorPedidos {

    static final double TOL = 0.005; // tolerância de 1/2 centavo para comparações de dinheiro

    // ---------------------------------------------------------------- infraestrutura

    static class Obs {
        final boolean ok;
        final String observado;

        Obs(boolean ok, String observado) {
            this.ok = ok;
            this.observado = observado;
        }
    }

    interface Corpo {
        Obs rodar() throws Exception;
    }

    static class Caso {
        final String id, metodo, caminho, entrada, pre, esperado;
        final Corpo corpo;

        Caso(String id, String metodo, String caminho, String entrada, String pre,
             String esperado, Corpo corpo) {
            this.id = id;
            this.metodo = metodo;
            this.caminho = caminho;
            this.entrada = entrada;
            this.pre = pre;
            this.esperado = esperado;
            this.corpo = corpo;
        }
    }

    static final List<Caso> CASOS = new ArrayList<>();

    static void caso(String id, String metodo, String caminho, String entrada, String pre,
                     String esperado, Corpo corpo) {
        CASOS.add(new Caso(id, metodo, caminho, entrada, pre, esperado, corpo));
    }

    static Obs valor(double esperado, double real, double tol) {
        return new Obs(Math.abs(esperado - real) <= tol, "retornou " + real);
    }

    static Obs pedido(ProcessadorPedidos p, boolean retorno, boolean retornoEsperado,
                      double totalEsperado, double tol) {
        double total = p.getUltimoTotal();
        boolean ok = retorno == retornoEsperado && Math.abs(total - totalEsperado) <= tol;
        return new Obs(ok, "retornou " + retorno + "; ultimoTotal=" + total);
    }

    static Obs esperaExcecao(Class<? extends Exception> tipo, ProcessadorPedidos p,
                             Callable<Object> chamada) {
        try {
            Object r = chamada.call();
            return new Obs(false, "não lançou exceção; retornou " + r + estado(p));
        } catch (Exception e) {
            String msg = (e.getMessage() == null) ? "" : ": " + e.getMessage();
            return new Obs(tipo.isInstance(e), "lançou " + e.getClass().getSimpleName() + msg + estado(p));
        }
    }

    /** Estado do objeto DEPOIS da chamada (lido sempre após executar o método testado). */
    static String estado(ProcessadorPedidos p) {
        return (p == null) ? "" : "; ultimoTotal=" + p.getUltimoTotal();
    }

    // ---------------------------------------------------------------- test doubles

    /** Stub: força o valor devolvido por calcularAcrescimo (ou lança exceção). */
    static ProcessadorPedidos comAcrescimo(final double fixo) {
        return new ProcessadorPedidos() {
            @Override
            public double calcularAcrescimo(String pagamento, double subtotal, int parcelas) {
                return fixo;
            }
        };
    }

    static ProcessadorPedidos comFalhaInterna() {
        return new ProcessadorPedidos() {
            @Override
            public double calcularAcrescimo(String pagamento, double subtotal, int parcelas) {
                throw new IllegalStateException("falha interna simulada");
            }
        };
    }

    /** Spy: registra como processar() chamou calcularAcrescimo() e delega ao código real. */
    static class Espiao extends ProcessadorPedidos {
        int chamadas;
        String pagamento;
        double subtotal;
        int parcelas;

        @Override
        public double calcularAcrescimo(String pg, double st, int pc) {
            chamadas++;
            pagamento = pg;
            subtotal = st;
            parcelas = pc;
            return super.calcularAcrescimo(pg, st, pc);
        }
    }

    // ---------------------------------------------------------------- casos de teste

    static void registrarCasos() {
        // ===== calcularAcrescimo: caminhos básicos A1..A4 (V(G)=4) e variações =====
        caso("CT-A01", "calcularAcrescimo", "A1 (1-2-3-9)", "(\"PIX\", 100.0, 1)", "objeto novo",
                "retorna 0.00 (PIX não tem acréscimo)",
                () -> valor(0.0, new ProcessadorPedidos().calcularAcrescimo("PIX", 100.0, 1), TOL));

        caso("CT-A02", "calcularAcrescimo", "A2 (1-2-4-5-7-9)", "(\"CREDITO\", 100.0, 3)", "objeto novo",
                "retorna 8.00 (crédito parcelado, 8%)",
                () -> valor(8.0, new ProcessadorPedidos().calcularAcrescimo("CREDITO", 100.0, 3), TOL));

        caso("CT-A03", "calcularAcrescimo", "A3 (1-2-4-6-7-9)", "(\"CREDITO\", 100.0, 1)", "objeto novo",
                "retorna 3.00 (crédito à vista, 3%)",
                () -> valor(3.0, new ProcessadorPedidos().calcularAcrescimo("CREDITO", 100.0, 1), TOL));

        caso("CT-A04", "calcularAcrescimo", "A4 (1-2-8-9)", "(\"DEBITO\", 100.0, 1)", "objeto novo",
                "IllegalArgumentException (forma de pagamento não suportada, P3)",
                () -> esperaExcecao(IllegalArgumentException.class, null,
                        () -> new ProcessadorPedidos().calcularAcrescimo("DEBITO", 100.0, 1)));

        caso("CT-A05", "calcularAcrescimo", "A2 (limite: parcelas = 2)", "(\"CREDITO\", 100.0, 2)", "objeto novo",
                "retorna 8.00 (2 é o menor valor com taxa de 8%)",
                () -> valor(8.0, new ProcessadorPedidos().calcularAcrescimo("CREDITO", 100.0, 2), TOL));

        caso("CT-A06", "calcularAcrescimo", "A3 (parcelas inválida = 0)", "(\"CREDITO\", 100.0, 0)", "objeto novo",
                "IllegalArgumentException (parcelas < 1, P4)",
                () -> esperaExcecao(IllegalArgumentException.class, null,
                        () -> new ProcessadorPedidos().calcularAcrescimo("CREDITO", 100.0, 0)));

        caso("CT-A07", "calcularAcrescimo", "A3 (parcelas inválida = -1)", "(\"CREDITO\", 100.0, -1)", "objeto novo",
                "IllegalArgumentException (parcelas < 1, P4)",
                () -> esperaExcecao(IllegalArgumentException.class, null,
                        () -> new ProcessadorPedidos().calcularAcrescimo("CREDITO", 100.0, -1)));

        caso("CT-A08", "calcularAcrescimo", "A4 no original (default); A2 esperado", "(\"credito\", 100.0, 3)", "objeto novo",
                "retorna 8.00 (forma de pagamento sem diferenciar maiúsculas, P3)",
                () -> valor(8.0, new ProcessadorPedidos().calcularAcrescimo("credito", 100.0, 3), TOL));

        caso("CT-A09", "calcularAcrescimo", "A1 (limite: subtotal = 0)", "(\"PIX\", 0.0, 1)", "objeto novo",
                "retorna 0.00",
                () -> valor(0.0, new ProcessadorPedidos().calcularAcrescimo("PIX", 0.0, 1), TOL));

        caso("CT-A10", "calcularAcrescimo", "1-2 (exceção implícita no switch)", "(null, 100.0, 1)", "objeto novo",
                "IllegalArgumentException (forma de pagamento obrigatória, P3)",
                () -> esperaExcecao(IllegalArgumentException.class, null,
                        () -> new ProcessadorPedidos().calcularAcrescimo(null, 100.0, 1)));

        caso("CT-A11", "calcularAcrescimo", "A2 (subtotal negativo)", "(\"CREDITO\", -50.0, 3)", "objeto novo",
                "IllegalArgumentException (subtotal negativo, P1)",
                () -> esperaExcecao(IllegalArgumentException.class, null,
                        () -> new ProcessadorPedidos().calcularAcrescimo("CREDITO", -50.0, 3)));

        caso("CT-A12", "calcularAcrescimo", "A3 (precisão monetária)", "(\"CREDITO\", 33.33, 1)", "objeto novo",
                "retorna exatamente 1.0 (3% de 33.33 = 0.9999 arredondado em 2 casas, P6)",
                () -> valor(1.0, new ProcessadorPedidos().calcularAcrescimo("CREDITO", 33.33, 1), 0.0));

        caso("CT-A13", "calcularAcrescimo", "A2 (limite: subtotal = 0)", "(\"CREDITO\", 0.0, 2)", "objeto novo",
                "retorna 0.00",
                () -> valor(0.0, new ProcessadorPedidos().calcularAcrescimo("CREDITO", 0.0, 2), TOL));

        caso("CT-A14", "calcularAcrescimo", "A4 (string vazia)", "(\"\", 100.0, 1)", "objeto novo",
                "IllegalArgumentException (forma de pagamento não suportada, P3)",
                () -> esperaExcecao(IllegalArgumentException.class, null,
                        () -> new ProcessadorPedidos().calcularAcrescimo("", 100.0, 1)));

        // ===== processar: caminhos básicos C1..C8 (V(G)=8) =====
        caso("CT-P01", "processar", "C1 (1-2-3-7-10-11-12-14)", "precos={}, \"PIX\", vip=false, 1", "objeto novo",
                "IllegalArgumentException (pedido sem itens, P2)",
                () -> {
                    ProcessadorPedidos p = new ProcessadorPedidos();
                    return esperaExcecao(IllegalArgumentException.class, p,
                            () -> p.processar(new double[]{}, "PIX", false, 1));
                });

        caso("CT-P02", "processar", "C2 (1-2-3-4-6-3-7-10-11-12-14)", "precos={-10.0}, \"PIX\", vip=false, 1", "objeto novo",
                "IllegalArgumentException (preço negativo, P1)",
                () -> {
                    ProcessadorPedidos p = new ProcessadorPedidos();
                    return esperaExcecao(IllegalArgumentException.class, p,
                            () -> p.processar(new double[]{-10.0}, "PIX", false, 1));
                });

        caso("CT-P03", "processar", "C3 (1-2-3-4-5-6-3-7-10-11-12-14)", "precos={50.0}, \"PIX\", vip=false, 1", "objeto novo",
                "retorna true; ultimoTotal=50.00",
                () -> {
                    ProcessadorPedidos p = new ProcessadorPedidos();
                    boolean r = p.processar(new double[]{50.0}, "PIX", false, 1);
                    return pedido(p, r, true, 50.0, TOL);
                });

        caso("CT-P04", "processar", "C4 (1-2-3-4-5-6-3-7-8-10-11-12-14)", "precos={50.0}, \"PIX\", vip=true, 1", "objeto novo",
                "retorna true; ultimoTotal=50.00 (VIP sem desconto: subtotal <= 100)",
                () -> {
                    ProcessadorPedidos p = new ProcessadorPedidos();
                    boolean r = p.processar(new double[]{50.0}, "PIX", true, 1);
                    return pedido(p, r, true, 50.0, TOL);
                });

        caso("CT-P05", "processar", "C5 (1-2-3-4-5-6-3-7-8-9-10-11-12-14)", "precos={200.0}, \"PIX\", vip=true, 1", "objeto novo",
                "retorna true; ultimoTotal=180.00 (desconto VIP de 10%)",
                () -> {
                    ProcessadorPedidos p = new ProcessadorPedidos();
                    boolean r = p.processar(new double[]{200.0}, "PIX", true, 1);
                    return pedido(p, r, true, 180.0, TOL);
                });

        caso("CT-P06", "processar", "C6 (1-2-3-4-5-6-3-7-10-11-14)", "precos={50.0}, \"PIX\", vip=false, 1",
                "TEST DOUBLE: subclasse sobrescreve calcularAcrescimo e devolve -1000.0",
                "retorna false; ultimoTotal=0.00 (total <= 0 não é aprovado)",
                () -> {
                    ProcessadorPedidos p = comAcrescimo(-1000.0);
                    boolean r = p.processar(new double[]{50.0}, "PIX", false, 1);
                    return pedido(p, r, false, 0.0, TOL);
                });

        caso("CT-P07", "processar", "C7 (1-2-3-13-14)", "precos=null, \"PIX\", vip=false, 1", "objeto novo",
                "IllegalArgumentException (lista de preços nula, P2)",
                () -> {
                    ProcessadorPedidos p = new ProcessadorPedidos();
                    return esperaExcecao(IllegalArgumentException.class, p,
                            () -> p.processar(null, "PIX", false, 1));
                });

        caso("CT-P08", "processar", "C8 (1-2-3-7-10-13-14)", "precos={}, pagamento=null, vip=false, 1", "objeto novo",
                "IllegalArgumentException (pedido sem itens e forma de pagamento nula, P2 e P3)",
                () -> {
                    ProcessadorPedidos p = new ProcessadorPedidos();
                    return esperaExcecao(IllegalArgumentException.class, p,
                            () -> p.processar(new double[]{}, null, false, 1));
                });

        caso("CT-P27", "processar", "C8 com 1 iteração (1-2-3-4-5-6-3-7-10-13-14)", "precos={50.0}, pagamento=null, vip=false, 1", "objeto novo",
                "IllegalArgumentException (forma de pagamento obrigatória, P3)",
                () -> {
                    ProcessadorPedidos p = new ProcessadorPedidos();
                    return esperaExcecao(IllegalArgumentException.class, p,
                            () -> p.processar(new double[]{50.0}, null, false, 1));
                });

        // ===== processar: estado entre chamadas, limites, entradas inválidas e interação =====
        caso("CT-P09", "processar", "C3 seguido de C7 (estado entre chamadas)",
                "1º: precos={50.0}, \"PIX\", false, 1; 2º: precos=null, \"PIX\", false, 1",
                "mesmo objeto nas duas chamadas",
                "1º retorna true; 2º lança IllegalArgumentException (P7); ultimoTotal continua 50.00",
                () -> {
                    ProcessadorPedidos p = new ProcessadorPedidos();
                    boolean r1 = p.processar(new double[]{50.0}, "PIX", false, 1);
                    try {
                        boolean r2 = p.processar(null, "PIX", false, 1);
                        return new Obs(false, "1º=" + r1 + "; 2º retornou " + r2
                                + " SEM lançar exceção (resultado do pedido anterior); ultimoTotal=" + p.getUltimoTotal());
                    } catch (IllegalArgumentException e) {
                        boolean ok = r1 && Math.abs(p.getUltimoTotal() - 50.0) <= TOL;
                        return new Obs(ok, "1º=" + r1 + "; 2º lançou IllegalArgumentException; ultimoTotal=" + p.getUltimoTotal());
                    }
                });

        caso("CT-P10", "processar + calcularAcrescimo", "C3 + A2", "precos={100.0}, \"CREDITO\", vip=false, 3", "objeto novo",
                "retorna true; ultimoTotal=108.00",
                () -> {
                    ProcessadorPedidos p = new ProcessadorPedidos();
                    boolean r = p.processar(new double[]{100.0}, "CREDITO", false, 3);
                    return pedido(p, r, true, 108.0, TOL);
                });

        caso("CT-P11", "processar + calcularAcrescimo", "C3 + A3", "precos={100.0}, \"CREDITO\", vip=false, 1", "objeto novo",
                "retorna true; ultimoTotal=103.00",
                () -> {
                    ProcessadorPedidos p = new ProcessadorPedidos();
                    boolean r = p.processar(new double[]{100.0}, "CREDITO", false, 1);
                    return pedido(p, r, true, 103.0, TOL);
                });

        caso("CT-P12", "processar + calcularAcrescimo", "C5 + A2", "precos={200.0}, \"CREDITO\", vip=true, 3", "objeto novo",
                "retorna true; ultimoTotal=194.40 (180.00 + 8% de 180.00)",
                () -> {
                    ProcessadorPedidos p = new ProcessadorPedidos();
                    boolean r = p.processar(new double[]{200.0}, "CREDITO", true, 3);
                    return pedido(p, r, true, 194.4, TOL);
                });

        caso("CT-P13", "processar", "C4 (limite: subtotal = 100)", "precos={100.0}, \"PIX\", vip=true, 1", "objeto novo",
                "retorna true; ultimoTotal=100.00 (sem desconto: a regra é subtotal > 100)",
                () -> {
                    ProcessadorPedidos p = new ProcessadorPedidos();
                    boolean r = p.processar(new double[]{100.0}, "PIX", true, 1);
                    return pedido(p, r, true, 100.0, TOL);
                });

        caso("CT-P14", "processar", "C5 (limite: subtotal = 100.01)", "precos={100.01}, \"PIX\", vip=true, 1", "objeto novo",
                "retorna true; ultimoTotal=90.01 (desconto aplicado logo acima de 100)",
                () -> {
                    ProcessadorPedidos p = new ProcessadorPedidos();
                    boolean r = p.processar(new double[]{100.01}, "PIX", true, 1);
                    return pedido(p, r, true, 90.01, TOL);
                });

        caso("CT-P15", "processar", "C2 + C3 (NaN segue a aresta 4→6)", "precos={NaN, 10.0}, \"PIX\", vip=false, 1", "objeto novo",
                "IllegalArgumentException (preço inválido, P1)",
                () -> {
                    ProcessadorPedidos p = new ProcessadorPedidos();
                    return esperaExcecao(IllegalArgumentException.class, p,
                            () -> p.processar(new double[]{Double.NaN, 10.0}, "PIX", false, 1));
                });

        caso("CT-P16", "processar", "C3 (preço infinito)", "precos={Infinity}, \"PIX\", vip=false, 1", "objeto novo",
                "IllegalArgumentException (preço inválido, P1)",
                () -> {
                    ProcessadorPedidos p = new ProcessadorPedidos();
                    return esperaExcecao(IllegalArgumentException.class, p,
                            () -> p.processar(new double[]{Double.POSITIVE_INFINITY}, "PIX", false, 1));
                });

        caso("CT-P17", "processar", "C3 com 2 iterações (precisão monetária)", "precos={0.1, 0.2}, \"PIX\", vip=false, 1", "objeto novo",
                "retorna true; ultimoTotal exatamente 0.3 (P6)",
                () -> {
                    ProcessadorPedidos p = new ProcessadorPedidos();
                    boolean r = p.processar(new double[]{0.1, 0.2}, "PIX", false, 1);
                    return pedido(p, r, true, 0.3, 0.0);
                });

        caso("CT-P18", "processar", "C3 (limite: total = 0)", "precos={0.0}, \"PIX\", vip=false, 1", "objeto novo",
                "retorna false; ultimoTotal=0.00 (total não positivo não é aprovado, P6)",
                () -> {
                    ProcessadorPedidos p = new ProcessadorPedidos();
                    boolean r = p.processar(new double[]{0.0}, "PIX", false, 1);
                    return pedido(p, r, false, 0.0, TOL);
                });

        caso("CT-P19", "processar + calcularAcrescimo", "C3 + A3 (parcelas = 0)", "precos={100.0}, \"CREDITO\", vip=false, 0", "objeto novo",
                "IllegalArgumentException (parcelas < 1, P4)",
                () -> {
                    ProcessadorPedidos p = new ProcessadorPedidos();
                    return esperaExcecao(IllegalArgumentException.class, p,
                            () -> p.processar(new double[]{100.0}, "CREDITO", false, 0));
                });

        caso("CT-P20", "processar + calcularAcrescimo", "C3 + A4 no original; A2 esperado", "precos={100.0}, \"credito\", vip=false, 3", "objeto novo",
                "retorna true; ultimoTotal=108.00 (acréscimo de 8% não pode ser perdido por causa de minúsculas)",
                () -> {
                    ProcessadorPedidos p = new ProcessadorPedidos();
                    boolean r = p.processar(new double[]{100.0}, "credito", false, 3);
                    return pedido(p, r, true, 108.0, TOL);
                });

        caso("CT-P21", "processar", "C3 com 3 iterações do laço", "precos={10.0, 20.5, 30.0}, \"PIX\", vip=false, 1", "objeto novo",
                "retorna true; ultimoTotal=60.50",
                () -> {
                    ProcessadorPedidos p = new ProcessadorPedidos();
                    boolean r = p.processar(new double[]{10.0, 20.5, 30.0}, "PIX", false, 1);
                    return pedido(p, r, true, 60.5, TOL);
                });

        caso("CT-P22", "processar", "C3 + C2 (2 iterações: item válido e inválido)", "precos={50.0, -10.0}, \"PIX\", vip=false, 1", "objeto novo",
                "IllegalArgumentException (item inválido não pode ser descartado em silêncio, P1)",
                () -> {
                    ProcessadorPedidos p = new ProcessadorPedidos();
                    return esperaExcecao(IllegalArgumentException.class, p,
                            () -> p.processar(new double[]{50.0, -10.0}, "PIX", false, 1));
                });

        caso("CT-P23", "getUltimoTotal", "(sem grafo)", "-", "objeto novo, nenhum pedido processado",
                "retorna 0.00",
                () -> valor(0.0, new ProcessadorPedidos().getUltimoTotal(), 0.0));

        caso("CT-P24", "processar", "C3 duas vezes (atualização do estado)", "1º: precos={50.0}; 2º: precos={80.0} (\"PIX\", false, 1)", "mesmo objeto nas duas chamadas",
                "ambos retornam true; ultimoTotal=80.00",
                () -> {
                    ProcessadorPedidos p = new ProcessadorPedidos();
                    boolean r1 = p.processar(new double[]{50.0}, "PIX", false, 1);
                    boolean r2 = p.processar(new double[]{80.0}, "PIX", false, 1);
                    boolean ok = r1 && r2 && Math.abs(p.getUltimoTotal() - 80.0) <= TOL;
                    return new Obs(ok, "1º=" + r1 + "; 2º=" + r2 + "; ultimoTotal=" + p.getUltimoTotal());
                });

        caso("CT-P25", "processar", "C8 com 1 iteração, por test double (aresta 10→13)", "precos={50.0}, \"PIX\", vip=false, 1",
                "TEST DOUBLE: subclasse faz calcularAcrescimo lançar IllegalStateException",
                "a IllegalStateException chega ao chamador (P8: nenhuma exceção é engolida)",
                () -> {
                    ProcessadorPedidos p = comFalhaInterna();
                    return esperaExcecao(IllegalStateException.class, p,
                            () -> p.processar(new double[]{50.0}, "PIX", false, 1));
                });

        caso("CT-P26", "processar + calcularAcrescimo", "C5 + A2 (interação entre os métodos)", "precos={200.0}, \"CREDITO\", vip=true, 3",
                "TEST DOUBLE: spy registra a chamada a calcularAcrescimo",
                "calcularAcrescimo é chamado 1 vez com (\"CREDITO\", 180.00, 3), ou seja, sobre o subtotal já com desconto; total 194.40",
                () -> {
                    Espiao p = new Espiao();
                    boolean r = p.processar(new double[]{200.0}, "CREDITO", true, 3);
                    boolean ok = r && p.chamadas == 1 && "CREDITO".equals(p.pagamento)
                            && Math.abs(p.subtotal - 180.0) <= TOL && p.parcelas == 3
                            && Math.abs(p.getUltimoTotal() - 194.4) <= TOL;
                    return new Obs(ok, "retornou " + r + "; chamadas=" + p.chamadas + "; pagamento=" + p.pagamento
                            + "; subtotal=" + p.subtotal + "; parcelas=" + p.parcelas
                            + "; ultimoTotal=" + p.getUltimoTotal());
                });
    }

    // ---------------------------------------------------------------- execução

    static String limpa(String s) {
        return s.replace('\t', ' ').replace('\n', ' ').replace('\r', ' ');
    }

    public static void main(String[] args) throws Exception {
        PrintStream out = new PrintStream(System.out, true, "UTF-8");
        boolean tsv = args.length > 0 && args[0].equals("--tsv");
        registrarCasos();

        if (tsv) {
            out.println("id\tmetodo\tcaminho\tentrada\tpre_condicao\tesperado\tobservado\tsituacao");
        } else {
            out.println("Testes de ProcessadorPedidos (Java " + System.getProperty("java.version") + ")");
            out.println("Pasta das classes: " + System.getProperty("java.class.path"));
            out.println();
        }

        int passou = 0;
        int falhou = 0;
        for (Caso c : CASOS) {
            Obs o;
            try {
                o = c.corpo.rodar();
            } catch (Throwable t) {
                o = new Obs(false, "erro inesperado no teste: " + t);
            }
            if (o.ok) {
                passou++;
            } else {
                falhou++;
            }
            String situacao = o.ok ? "PASSOU" : "FALHOU";
            if (tsv) {
                out.println(c.id + "\t" + limpa(c.metodo) + "\t" + limpa(c.caminho) + "\t" + limpa(c.entrada)
                        + "\t" + limpa(c.pre) + "\t" + limpa(c.esperado) + "\t" + limpa(o.observado)
                        + "\t" + situacao);
            } else {
                out.println("[" + situacao + "] " + c.id + " | " + c.metodo + " | " + c.caminho);
                out.println("          entrada:   " + c.entrada);
                out.println("          esperado:  " + c.esperado);
                out.println("          observado: " + o.observado);
            }
        }

        if (!tsv) {
            out.println();
            out.println("RESUMO: " + CASOS.size() + " casos | " + passou + " passaram | " + falhou + " falharam");
        }
        System.exit(falhou > 0 ? 1 : 0);
    }
}
