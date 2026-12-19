package br.unip.aps.metaesg.analise;

import br.unip.aps.metaesg.modelo.Meta;
import br.unip.aps.metaesg.modelo.StatusMeta;

import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

public class AvaliadorMeta {
    static final int JANELA = 12;

    static final double LIMIAR_ESTABILIDADE = 0.3;

    static final double TOLERANCIA_ATRASO = 10.0;

    public ResultadoMeta avaliar(Meta meta, SerieTemporal serie) {
        if (serie.isVazia()) {
            return new ResultadoMeta(meta, serie.getIndicador(), null, Double.NaN, 0,
                    meta.progressoPlanejado(meta.getPeriodoBase()), meta.getValorBase(), Double.NaN,
                    0, 0, Tendencia.ESTAVEL, StatusMeta.SEM_DADOS);
        }
        List<Map.Entry<YearMonth, Double>> pontos = serie.ultimos(JANELA);
        Map.Entry<YearMonth, Double> ultimo = pontos.get(pontos.size() - 1);
        YearMonth periodoAtual = ultimo.getKey();
        double atual = ultimo.getValue();

        YearMonth origem = pontos.get(0).getKey();
        double variacaoMensal = 0;
        double r2 = 0;
        double projecao = atual;
        if (pontos.size() >= 3) {
            double[] x = new double[pontos.size()];
            double[] y = new double[pontos.size()];
            for (int i = 0; i < pontos.size(); i++) {
                x[i] = origem.until(pontos.get(i).getKey(), ChronoUnit.MONTHS);
                y[i] = pontos.get(i).getValue();
            }
            RegressaoLinear.Ajuste ajuste = RegressaoLinear.ajustar(x, y);
            variacaoMensal = ajuste.inclinacao();
            r2 = ajuste.r2();
            projecao = Math.max(0, ajuste.prever(origem.until(meta.getPrazo(), ChronoUnit.MONTHS)));
        }

        double media = pontos.stream().mapToDouble(Map.Entry::getValue).average().orElse(0);
        Tendencia tendencia = classificarTendencia(meta, variacaoMensal, media);
        double progresso = meta.progresso(atual);
        double planejado = meta.progressoPlanejado(periodoAtual);
        StatusMeta status = decidirStatus(meta, atual, projecao, tendencia, planejado - progresso);

        return new ResultadoMeta(meta, serie.getIndicador(), periodoAtual, atual, progresso, planejado,
                meta.valorPlanejado(periodoAtual), projecao, variacaoMensal, r2, tendencia, status);
    }

    private Tendencia classificarTendencia(Meta meta, double inclinacao, double media) {
        double limiar = Math.abs(media) * LIMIAR_ESTABILIDADE / 100.0;
        if (Math.abs(inclinacao) <= limiar) {
            return Tendencia.ESTAVEL;
        }

        return meta.variacaoFavoravel(inclinacao) ? Tendencia.MELHORANDO : Tendencia.PIORANDO;
    }

    private StatusMeta decidirStatus(Meta meta, double atual, double projecao, Tendencia tendencia,
                                     double atraso) {
        if (meta.atingida(atual)) {
            return StatusMeta.ATINGIDA;
        }
        if (meta.atingida(projecao)) {
            return StatusMeta.NO_CAMINHO;
        }
        if (tendencia == Tendencia.PIORANDO) {
            return StatusMeta.CRITICA;
        }
        if (atraso <= TOLERANCIA_ATRASO) {
            return StatusMeta.ATENCAO;
        }
        return StatusMeta.EM_RISCO;
    }
}
