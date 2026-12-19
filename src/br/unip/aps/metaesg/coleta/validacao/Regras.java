package br.unip.aps.metaesg.coleta.validacao;

import br.unip.aps.metaesg.modelo.Medicao;
import br.unip.aps.metaesg.modelo.OrigemDado;
import br.unip.aps.metaesg.modelo.StatusMedicao;

import java.time.YearMonth;
import java.util.List;
import java.util.Locale;
import java.util.TreeMap;
import java.util.stream.Collectors;

public final class Regras {
    static final YearMonth PERIODO_MINIMO = YearMonth.of(2000, 1);

    private Regras() {
    }

    public static List<RegraValidacao> padrao() {
        return List.of(new ValorFinito(), new ValorNaoNegativo(), new PercentualValido(),
                new PeriodoValido(), new SemDuplicidade(), new ForaDoPadrao());
    }

    public static final class ValorFinito implements RegraValidacao {
        @Override
        public Veredito avaliar(Medicao m, ContextoValidacao ctx) {
            return Double.isFinite(m.getValor()) ? Veredito.aprovada()
                    : Veredito.rejeitada("O valor informado não é um número válido.");
        }
    }

    public static final class ValorNaoNegativo implements RegraValidacao {
        @Override
        public Veredito avaliar(Medicao m, ContextoValidacao ctx) {
            return m.getValor() >= 0 ? Veredito.aprovada()
                    : Veredito.rejeitada("O valor não pode ser negativo.");
        }
    }

    public static final class PercentualValido implements RegraValidacao {
        @Override
        public Veredito avaliar(Medicao m, ContextoValidacao ctx) {
            if (ctx.indicador().isPercentual() && m.getValor() > 100) {
                return Veredito.rejeitada("Indicador percentual: o valor deve estar entre 0 e 100.");
            }
            return Veredito.aprovada();
        }
    }

    public static final class PeriodoValido implements RegraValidacao {
        @Override
        public Veredito avaliar(Medicao m, ContextoValidacao ctx) {
            YearMonth atual = YearMonth.now(ctx.relogio());
            if (m.getPeriodo().isAfter(atual)) {
                return Veredito.rejeitada("O período " + m.getPeriodo() + " está no futuro.");
            }
            if (m.getPeriodo().isBefore(PERIODO_MINIMO)) {
                return Veredito.rejeitada("Períodos anteriores a " + PERIODO_MINIMO + " não são aceitos.");
            }
            return Veredito.aprovada();
        }
    }

    public static final class SemDuplicidade implements RegraValidacao {
        @Override
        public Veredito avaliar(Medicao m, ContextoValidacao ctx) {
            if (m.getOrigem() == OrigemDado.SENSOR) {
                return Veredito.aprovada();
            }

            boolean duplicada = ctx.historico().stream().anyMatch(h ->
                    h.getPeriodo().equals(m.getPeriodo()) && h.getOrigem() != OrigemDado.SENSOR
                            && h.getStatus().entraNaAnalise());
            return duplicada
                    ? Veredito.rejeitada("Já existe valor de " + ctx.indicador().getCodigo() + " para "
                            + m.getPeriodo() + ". Corrija o lançamento existente em vez de duplicá-lo.")
                    : Veredito.aprovada();
        }
    }

    public static final class ForaDoPadrao implements RegraValidacao {
        static final double FATOR = 2.0;
        static final int MESES_REFERENCIA = 3;

        @Override
        public Veredito avaliar(Medicao m, ContextoValidacao ctx) {
            if (m.getOrigem() == OrigemDado.SENSOR) {
                return Veredito.aprovada();
            }

            TreeMap<YearMonth, List<Double>> porMes = ctx.historico().stream()
                    .filter(h -> h.getStatus().entraNaAnalise())
                    .filter(h -> h.getOrigem() != OrigemDado.SENSOR)
                    .filter(h -> h.getPeriodo().isBefore(m.getPeriodo()))
                    .collect(Collectors.groupingBy(Medicao::getPeriodo, TreeMap::new,
                            Collectors.mapping(Medicao::getValor, Collectors.toList())));
            List<Double> recentes = porMes.descendingMap().values().stream()
                    .limit(MESES_REFERENCIA)
                    .map(v -> ctx.indicador().getAgregacao().aplicar(v))
                    .sorted()
                    .toList();
            if (recentes.size() < MESES_REFERENCIA) {
                return Veredito.aprovada();
            }
            double referencia = recentes.get(recentes.size() / 2);
            if (referencia <= 0) {
                return Veredito.aprovada();
            }
            double razao = m.getValor() / referencia;
            if (razao > FATOR || razao < 1 / FATOR) {
                return Veredito.suspeita(String.format(Locale.forLanguageTag("pt-BR"),
                        "Valor %.2f equivale a %.2f vez(es) a mediana dos 3 meses anteriores (%.2f). "
                                + "Verifique a digitação e a unidade.", m.getValor(), razao, referencia));
            }
            return Veredito.aprovada();
        }
    }
}
