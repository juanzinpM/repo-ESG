package br.unip.aps.metaesg.modelo;

import java.time.YearMonth;

public class MetaAumento extends Meta {
    MetaAumento() {
    }

    public MetaAumento(long indicadorId, String descricao, double valorBase, YearMonth periodoBase,
                       double valorAlvo, YearMonth prazo, int peso, String acaoSugerida, String alinhamento) {
        super(indicadorId, descricao, valorBase, periodoBase, valorAlvo, prazo, peso, acaoSugerida, alinhamento);
        if (valorAlvo <= valorBase) {
            throw new IllegalArgumentException("Em uma meta de aumento o alvo deve ser maior que a base.");
        }
    }

    @Override
    public double progressoBruto(double valorAtual) {
        return (valorAtual - getValorBase()) / (getValorAlvo() - getValorBase()) * 100.0;
    }

    @Override
    public boolean variacaoFavoravel(double variacao) {
        return variacao > 0;
    }

    @Override
    public String getTipo() {
        return "AUMENTO";
    }
}
