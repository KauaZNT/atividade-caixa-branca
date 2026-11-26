import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;

/**
 * Processa pedidos: soma os itens, aplica o desconto VIP e o acréscimo da forma de pagamento.
 *
 * <p>Regras adotadas (premissas P1 a P8 do README):
 * <ul>
 *   <li>preços devem ser finitos e não negativos; lista nula ou vazia é rejeitada;</li>
 *   <li>desconto VIP de 10% somente quando o subtotal é estritamente maior que 100;</li>
 *   <li>acréscimo é calculado sobre o subtotal já com desconto: PIX 0%, crédito à vista 3%,
 *       crédito parcelado (mais de 1 parcela) 8%;</li>
 *   <li>valores monetários usam BigDecimal e são arredondados em 2 casas (HALF_UP);</li>
 *   <li>o pedido só é aprovado se o total for maior que zero;</li>
 *   <li>erros de entrada geram IllegalArgumentException; nenhuma exceção é engolida.</li>
 * </ul>
 *
 * <p>Esta classe guarda o total do último pedido aprovado e não é thread-safe.
 *
 * @author Kauã Zonta Souza
 * @version 1.1
 */
public class ProcessadorPedidos {

    /** Subtotal acima do qual o cliente VIP recebe desconto (comparação estritamente maior). */
    private static final BigDecimal LIMITE_DESCONTO_VIP = new BigDecimal("100");
    /** Fator do desconto VIP (10% de desconto). */
    private static final BigDecimal FATOR_DESCONTO_VIP = new BigDecimal("0.90");
    /** Taxa do crédito à vista (1 parcela). */
    private static final BigDecimal TAXA_CREDITO_A_VISTA = new BigDecimal("0.03");
    /** Taxa do crédito parcelado (2 ou mais parcelas). */
    private static final BigDecimal TAXA_CREDITO_PARCELADO = new BigDecimal("0.08");
    /** Casas decimais dos valores monetários. */
    private static final int CASAS_DECIMAIS = 2;
    /** Modo de arredondamento dos valores monetários. */
    private static final RoundingMode ARREDONDAMENTO = RoundingMode.HALF_UP;

    /** Total do último pedido aprovado (0 enquanto nenhum pedido foi aprovado). */
    private double ultimoTotal = 0;

    /**
     * Calcula o acréscimo da forma de pagamento sobre o subtotal.
     *
     * @param pagamento forma de pagamento: "PIX" ou "CREDITO" (sem diferenciar maiúsculas/minúsculas)
     * @param subtotal  valor base, finito e maior ou igual a zero
     * @param parcelas  número de parcelas (mínimo 1; só é usado no crédito)
     * @return acréscimo em reais, arredondado em 2 casas
     * @throws IllegalArgumentException se a forma de pagamento for nula ou desconhecida,
     *                                  se o subtotal for inválido ou se parcelas &lt; 1 no crédito
     */
    public double calcularAcrescimo(String pagamento, double subtotal, int parcelas) {
        String forma = normalizarPagamento(pagamento);
        BigDecimal base = valorMonetario(subtotal, "subtotal");
        BigDecimal taxa;
        switch (forma) {
            case "PIX":
                taxa = BigDecimal.ZERO;
                break;
            case "CREDITO":
                if (parcelas < 1) {
                    throw new IllegalArgumentException(
                            "Número de parcelas inválido: " + parcelas + " (mínimo 1).");
                }
                taxa = (parcelas > 1) ? TAXA_CREDITO_PARCELADO : TAXA_CREDITO_A_VISTA;
                break;
            default:
                throw new IllegalArgumentException(
                        "Forma de pagamento não suportada: \"" + pagamento + "\" (use PIX ou CREDITO).");
        }
        return arredondar(base.multiply(taxa)).doubleValue();
    }

    /**
     * Processa um pedido. Só atualiza {@link #getUltimoTotal()} quando o pedido é aprovado.
     *
     * @param precos    preços dos itens (não nulo, não vazio, valores finitos e &gt;= 0)
     * @param pagamento forma de pagamento (ver {@link #calcularAcrescimo})
     * @param vip       true se o cliente é VIP
     * @param parcelas  número de parcelas
     * @return true se o pedido foi aprovado (total &gt; 0); false se o total não é positivo
     * @throws IllegalArgumentException se algum dado de entrada for inválido
     */
    public boolean processar(double[] precos, String pagamento, boolean vip, int parcelas) {
        if (precos == null || precos.length == 0) {
            throw new IllegalArgumentException(
                    "O pedido deve ter ao menos um item (lista de preços nula ou vazia).");
        }
        BigDecimal subtotal = somarPrecos(precos);
        subtotal = arredondar(aplicarDescontoVip(subtotal, vip));

        BigDecimal acrescimo =
                BigDecimal.valueOf(calcularAcrescimo(pagamento, subtotal.doubleValue(), parcelas));
        BigDecimal total = subtotal.add(acrescimo);

        if (total.signum() <= 0) {
            return false; // pedido sem valor a cobrar não é aprovado; ultimoTotal fica como estava
        }
        ultimoTotal = total.doubleValue();
        return true;
    }

    /**
     * Informa o total do último pedido aprovado.
     *
     * @return total do último pedido aprovado, ou 0 se ainda não houve nenhum
     */
    public double getUltimoTotal() {
        return ultimoTotal;
    }

    /**
     * Soma os preços dos itens, validando cada um deles.
     *
     * @param precos preços dos itens (já verificado como não nulo e não vazio)
     * @return soma dos preços, sem arredondamento
     * @throws IllegalArgumentException se algum preço for negativo, NaN ou infinito
     */
    private static BigDecimal somarPrecos(double[] precos) {
        BigDecimal soma = BigDecimal.ZERO;
        for (int i = 0; i < precos.length; i++) {
            soma = soma.add(valorMonetario(precos[i], "preço do item " + i));
        }
        return soma;
    }

    /**
     * Aplica o desconto VIP de 10% quando o cliente é VIP e o subtotal é estritamente maior que 100.
     *
     * @param subtotal subtotal antes do desconto
     * @param vip      true se o cliente é VIP
     * @return subtotal com o desconto ou o próprio subtotal, sem desconto (sem arredondamento)
     */
    private static BigDecimal aplicarDescontoVip(BigDecimal subtotal, boolean vip) {
        if (vip && subtotal.compareTo(LIMITE_DESCONTO_VIP) > 0) {
            return subtotal.multiply(FATOR_DESCONTO_VIP);
        }
        return subtotal;
    }

    /**
     * Valida e padroniza a forma de pagamento (remove espaços e converte para maiúsculas).
     *
     * @param pagamento forma de pagamento informada
     * @return forma de pagamento padronizada
     * @throws IllegalArgumentException se for nula
     */
    private static String normalizarPagamento(String pagamento) {
        if (pagamento == null) {
            throw new IllegalArgumentException("A forma de pagamento é obrigatória.");
        }
        return pagamento.trim().toUpperCase(Locale.ROOT);
    }

    /**
     * Converte um valor para BigDecimal, rejeitando negativos, NaN e infinitos.
     *
     * @param valor     valor a converter
     * @param descricao nome do campo, usado na mensagem de erro
     * @return valor como BigDecimal
     * @throws IllegalArgumentException se o valor for inválido
     */
    private static BigDecimal valorMonetario(double valor, String descricao) {
        if (!Double.isFinite(valor) || valor < 0) {
            throw new IllegalArgumentException("Valor inválido para " + descricao + ": " + valor);
        }
        return BigDecimal.valueOf(valor);
    }

    /**
     * Arredonda em 2 casas decimais (HALF_UP).
     *
     * @param valor valor a arredondar
     * @return valor arredondado
     */
    private static BigDecimal arredondar(BigDecimal valor) {
        return valor.setScale(CASAS_DECIMAIS, ARREDONDAMENTO);
    }
}
