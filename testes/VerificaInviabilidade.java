import java.io.PrintStream;
import java.util.Random;

/**
 * Verificação empírica (só para o código ORIGINAL) de que o ramo falso de `if (total >= 0)`
 * (linha 37, aresta 11→14 do grafo de processar) não é alcançável com entradas reais.
 *
 * Roda 200.000 pedidos aleatórios (semente fixa, objeto novo a cada pedido, argumentos nunca nulos,
 * incluindo valores negativos, NaN, infinitos e muito grandes). Com objeto novo e sem exceção
 * possível, `processar` só devolve false se o ramo falso da linha 37 for executado.
 *
 * Uso: java -cp out/original VerificaInviabilidade
 */
public class VerificaInviabilidade {

    public static void main(String[] args) throws Exception {
        PrintStream out = new PrintStream(System.out, true, "UTF-8");
        Random rnd = new Random(2026);
        double[] pool = {0.0, -0.0, 1.0, 50.0, 100.0, 100.01, 250.75, -1.0, -50.0, -1e9,
                Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY,
                Double.MAX_VALUE, Double.MIN_VALUE, -Double.MAX_VALUE};
        String[] formas = {"PIX", "CREDITO", "credito", "BOLETO", ""};

        int total = 200_000;
        int verdadeiro = 0;
        int falso = 0;
        for (int n = 0; n < total; n++) {
            int tamanho = rnd.nextInt(6);
            double[] precos = new double[tamanho];
            for (int i = 0; i < tamanho; i++) {
                precos[i] = rnd.nextInt(3) == 0 ? pool[rnd.nextInt(pool.length)]
                        : (rnd.nextDouble() - 0.3) * 1000.0;
            }
            ProcessadorPedidos p = new ProcessadorPedidos();
            boolean r = p.processar(precos, formas[rnd.nextInt(formas.length)],
                    rnd.nextBoolean(), rnd.nextInt(16) - 3);
            if (r) {
                verdadeiro++;
            } else {
                falso++;
            }
        }
        out.println("Pedidos aleatórios executados : " + total);
        out.println("processar retornou true       : " + verdadeiro);
        out.println("processar retornou false      : " + falso);
        out.println(falso == 0
                ? "CONCLUSÃO: o ramo 'total < 0' (aresta 11→14) nunca foi executado; a decisão da linha 37 é invariável."
                : "ATENÇÃO: o ramo falso foi alcançado; revisar a análise.");
    }
}
