package br.unip.aps.metaesg.modelo;

import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

public abstract class Meta extends Entidade {
    private long indicadorId;
    private String descricao;
    private double valorBase;
    private YearMonth periodoBase;
    private double valorAlvo;
    private YearMonth prazo;
    private int peso;
    private String acaoSugerida;
    private String alinhamento;

    protected Meta() {
    }

    protected Meta(long indicadorId, String descricao, double valorBase, YearMonth periodoBase,
                   double valorAlvo, YearMonth prazo, int peso, String acaoSugerida, String alinhamento) {
        if (indicadorId <= 0) {
            throw new IllegalArgumentException("Indicador da meta é obrigatório.");
        }
        this.indicadorId = indicadorId;
        this.descricao = Indicador.exigirTexto(descricao, "descrição");
        this.periodoBase = Objects.requireNonNull(periodoBase, "período de base é obrigatório");
        this.prazo = Objects.requireNonNull(prazo, "prazo é obrigatório");
        if (!prazo.isAfter(periodoBase)) {
            throw new IllegalArgumentException("O prazo deve ser posterior ao período de base.");
        }
        if (peso < 1 || peso > 3) {
            throw new IllegalArgumentException("O peso deve estar entre 1 e 3.");
        }
        this.valorBase = valorBase;
        this.valorAlvo = valorAlvo;
        this.peso = peso;
        this.acaoSugerida = acaoSugerida == null ? "" : acaoSugerida;
        this.alinhamento = alinhamento == null ? "" : alinhamento;
    }

    public abstract double progressoBruto(double valorAtual);

    public abstract boolean variacaoFavoravel(double variacao);

    public abstract String getTipo();

    public double progresso(double valorAtual) {
        return Math.max(0, Math.min(100, progressoBruto(valorAtual)));
    }

    public boolean atingida(double valor) {
        return progressoBruto(valor) >= 100 - 1e-9;
    }

    public double progressoPlanejado(YearMonth periodo) {
        long total = periodoBase.until(prazo, ChronoUnit.MONTHS);
        long decorrido = periodoBase.until(periodo, ChronoUnit.MONTHS);
        double fracao = (double) decorrido / total;
        return Math.max(0, Math.min(100, fracao * 100));
    }

    public double valorPlanejado(YearMonth periodo) {
        double fracao = progressoPlanejado(periodo) / 100.0;
        return valorBase + (valorAlvo - valorBase) * fracao;
    }

    public long getIndicadorId() {
        return indicadorId;
    }

    public String getDescricao() {
        return descricao;
    }

    public double getValorBase() {
        return valorBase;
    }

    public YearMonth getPeriodoBase() {
        return periodoBase;
    }

    public double getValorAlvo() {
        return valorAlvo;
    }

    public YearMonth getPrazo() {
        return prazo;
    }

    public int getPeso() {
        return peso;
    }

    public String getAcaoSugerida() {
        return acaoSugerida;
    }

    public String getAlinhamento() {
        return alinhamento;
    }

    public static Meta criar(String tipo, long indicadorId, String descricao, double valorBase,
                             YearMonth periodoBase, double valorAlvo, YearMonth prazo, int peso,
                             String acaoSugerida, String alinhamento) {
        if (tipo == null) {
            throw new IllegalArgumentException("Tipo da meta é obrigatório.");
        }
        return switch (tipo.toUpperCase()) {
            case "REDUCAO" -> new MetaReducao(indicadorId, descricao, valorBase, periodoBase,
                    valorAlvo, prazo, peso, acaoSugerida, alinhamento);
            case "AUMENTO" -> new MetaAumento(indicadorId, descricao, valorBase, periodoBase,
                    valorAlvo, prazo, peso, acaoSugerida, alinhamento);
            case "LIMITE" -> new MetaLimite(indicadorId, descricao, valorBase, periodoBase,
                    valorAlvo, prazo, peso, acaoSugerida, alinhamento);
            default -> throw new IllegalArgumentException("Tipo de meta desconhecido: " + tipo);
        };
    }

    @Override
    public Map<String, Object> paraMapa() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", getId());
        m.put("tipo", getTipo());
        m.put("indicadorId", indicadorId);
        m.put("descricao", descricao);
        m.put("valorBase", valorBase);
        m.put("periodoBase", periodoBase.toString());
        m.put("valorAlvo", valorAlvo);
        m.put("prazo", prazo.toString());
        m.put("peso", peso);
        m.put("acaoSugerida", acaoSugerida);
        m.put("alinhamento", alinhamento);
        return m;
    }
}
