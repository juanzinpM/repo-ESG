package br.unip.aps.metaesg.modelo;

import java.time.YearMonth;

public class MetaLimite extends Meta {
    MetaLimite() {
    }

    public MetaLimite(long indicadorId, String descricao, double valorBase, YearMonth periodoBase,
                      double valorAlvo, YearMonth prazo, int peso, String acaoSugerida, String alinhamento) {
        super(indicadorId, descricao, valorBase, periodoBase, valorAlvo, prazo, peso, acaoSugerida, alinhamento);
        if (valorAlvo <= 0) {
            throw new IllegalArgumentException("O limite deve ser maior que zero.");
        }
    }

    @Override
    public double progressoBruto(double valorAtual) {
        double limite = getValorAlvo();
        if (valorAtual <= limite) {
            return 100.0;
        }
        return 100.0 - (valorAtual - limite) / limite * 100.0;
    }

    @Override
    public boolean variacaoFavoravel(double variacao) {
        return variacao < 0;
    }

    @Override
    public double progressoPlanejado(YearMonth periodo) {
        return 100.0;
    }

    @Override
    public double valorPlanejado(YearMonth periodo) {
        return getValorAlvo();
    }

    @Override
    public String getTipo() {
        return "LIMITE";
    }
}
