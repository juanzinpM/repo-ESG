package br.unip.aps.metaesg.analise;

import br.unip.aps.metaesg.coleta.CadeiaIntegridade;
import br.unip.aps.metaesg.excecao.NaoEncontradoException;
import br.unip.aps.metaesg.modelo.Indicador;
import br.unip.aps.metaesg.modelo.Medicao;
import br.unip.aps.metaesg.modelo.Meta;
import br.unip.aps.metaesg.modelo.Pilar;
import br.unip.aps.metaesg.modelo.StatusMedicao;
import br.unip.aps.metaesg.modelo.StatusMeta;
import br.unip.aps.metaesg.repositorio.IndicadorRepositorio;
import br.unip.aps.metaesg.repositorio.MedicaoRepositorio;
import br.unip.aps.metaesg.repositorio.MetaRepositorio;

import java.time.Clock;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

public class ServicoAnalise {
    public static final double SBCE_RELATO = 10_000;
    public static final double SBCE_CONCILIACAO = 25_000;

    static final int MESES_SEM_DADO = 2;

    private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");

    private final IndicadorRepositorio indicadores;
    private final MetaRepositorio metas;
    private final MedicaoRepositorio medicoes;
    private final Clock relogio;
    private final Map<Pilar, Double> pesosPilar;
    private final String codigoEmissoes;
    private final AvaliadorMeta avaliador = new AvaliadorMeta();

    public ServicoAnalise(IndicadorRepositorio indicadores, MetaRepositorio metas, MedicaoRepositorio medicoes,
                          Clock relogio, Map<Pilar, Double> pesosPilar, String codigoEmissoes) {
        this.indicadores = indicadores;
        this.metas = metas;
        this.medicoes = medicoes;
        this.relogio = relogio;
        this.pesosPilar = new EnumMap<>(pesosPilar);
        this.codigoEmissoes = codigoEmissoes;
    }

    public YearMonth mesAtual() {
        return YearMonth.now(relogio);
    }

    public SerieTemporal serieDe(Indicador indicador) {
        return new SerieTemporal(indicador, medicoes.listarPorIndicador(indicador.getId()), mesAtual());
    }

    public List<ResultadoMeta> avaliarMetas() {
        Map<Long, SerieTemporal> cache = new HashMap<>();
        List<ResultadoMeta> resultados = new ArrayList<>();
        for (Meta meta : metas.listarTodos()) {
            Indicador ind = indicadores.buscarPorId(meta.getIndicadorId())
                    .orElseThrow(() -> new IllegalStateException("Meta sem indicador: " + meta.getId()));
            SerieTemporal serie = cache.computeIfAbsent(ind.getId(), id -> serieDe(ind));
            resultados.add(avaliador.avaliar(meta, serie));
        }
        resultados.sort(Comparator.comparingInt((ResultadoMeta r) -> -gravidade(r.status()))
                .thenComparing(r -> r.indicador().getCodigo()));
        return resultados;
    }

    private static int gravidade(StatusMeta s) {
        return s == StatusMeta.SEM_DADOS ? -1 : s.getNivel();
    }

    public IndiceEsg indice(List<ResultadoMeta> resultados) {
        List<IndiceEsg.Item> itens = resultados.stream()
                .filter(r -> r.status() != StatusMeta.SEM_DADOS)
                .map(r -> new IndiceEsg.Item(r.indicador().getPilar(), r.meta().getPeso(), r.progresso()))
                .toList();
        return IndiceEsg.calcular(itens, pesosPilar);
    }

    public List<Map<String, Object>> historicoIndice(int meses) {
        Map<Long, SerieTemporal> series = new HashMap<>();
        Map<Long, Indicador> porId = new HashMap<>();
        indicadores.listarTodos().forEach(i -> {
            porId.put(i.getId(), i);
            series.put(i.getId(), serieDe(i));
        });
        List<Meta> todas = metas.listarTodos();
        List<Map<String, Object>> historico = new ArrayList<>();
        YearMonth fim = mesAtual().minusMonths(1);
        for (YearMonth mes = fim.minusMonths(meses - 1L); !mes.isAfter(fim); mes = mes.plusMonths(1)) {
            List<IndiceEsg.Item> itens = new ArrayList<>();
            for (Meta meta : todas) {
                Optional<Map.Entry<YearMonth, Double>> valor = series.get(meta.getIndicadorId()).ultimoAte(mes);
                if (valor.isPresent()) {
                    Indicador ind = porId.get(meta.getIndicadorId());
                    itens.add(new IndiceEsg.Item(ind.getPilar(), meta.getPeso(),
                            meta.progresso(valor.get().getValue())));
                }
            }
            if (itens.isEmpty()) {
                continue;
            }
            IndiceEsg indice = IndiceEsg.calcular(itens, pesosPilar);
            Map<String, Object> ponto = new LinkedHashMap<>();
            ponto.put("periodo", mes.toString());
            ponto.put("geral", indice.geral());
            indice.porPilar().forEach((p, v) -> ponto.put(p.name(), v));
            historico.add(ponto);
        }
        return historico;
    }

    public List<Alerta> alertas(List<ResultadoMeta> resultados, CadeiaIntegridade.Resultado integridade) {
        List<Alerta> lista = new ArrayList<>();

        if (!integridade.integra()) {
            lista.add(new Alerta(Alerta.Nivel.CRITICO, Alerta.Categoria.INTEGRIDADE,
                    "Histórico de medições adulterado", integridade.mensagem(),
                    "Bloquear a divulgação de relatórios e auditar os acessos ao banco de dados."));
        }

        for (ResultadoMeta r : resultados) {
            String cod = r.indicador().getCodigo();
            String desc = String.format(PT_BR, "%s: progresso de %.0f%% contra %.0f%% planejado; "
                    + "projeção para %s: %s %s (alvo %s).", r.indicador().getNome(), r.progresso(),
                    r.progressoPlanejado(), r.meta().getPrazo(), numero(r.projecaoNoPrazo()),
                    r.indicador().getUnidade(), numero(r.meta().getValorAlvo()));
            switch (r.status()) {
                case CRITICA -> lista.add(new Alerta(Alerta.Nivel.CRITICO, Alerta.Categoria.META,
                        cod + " em piora contínua", desc, r.meta().getAcaoSugerida()));
                case EM_RISCO -> lista.add(new Alerta(Alerta.Nivel.ALTO, Alerta.Categoria.META,
                        cod + " não deve atingir a meta no prazo", desc, r.meta().getAcaoSugerida()));
                case ATENCAO -> lista.add(new Alerta(Alerta.Nivel.MEDIO, Alerta.Categoria.META,
                        cod + " abaixo do ritmo necessário", desc, r.meta().getAcaoSugerida()));
                default -> {
                }
            }
        }

        alertaRegulatorio().ifPresent(lista::add);

        for (Indicador ind : indicadores.listarTodos()) {
            List<Medicao> doIndicador = medicoes.listarPorIndicador(ind.getId());
            for (Medicao m : doIndicador) {
                boolean corrigida = doIndicador.stream().anyMatch(o -> o.getPeriodo().equals(m.getPeriodo())
                        && o.getStatus().entraNaAnalise() && o.getOrigem() != br.unip.aps.metaesg.modelo.OrigemDado.SENSOR);
                if (m.getStatus() == StatusMedicao.SUSPEITA && !corrigida) {
                    lista.add(new Alerta(Alerta.Nivel.MEDIO, Alerta.Categoria.QUALIDADE_DADOS,
                            "Medição suspeita de " + ind.getCodigo() + " em " + m.getPeriodo(),
                            m.getMotivoStatus(),
                            "Conferir o documento de origem e confirmar ou corrigir o valor (medição nº "
                                    + m.getId() + ")."));
                }
            }
            SerieTemporal serie = serieDe(ind);
            YearMonth limite = mesAtual().minusMonths(MESES_SEM_DADO);
            Optional<YearMonth> ultimo = serie.isVazia() ? Optional.empty()
                    : Optional.of(serie.fechados().lastKey());
            if (ultimo.isEmpty() || ultimo.get().isBefore(limite)) {
                lista.add(new Alerta(Alerta.Nivel.MEDIO, Alerta.Categoria.QUALIDADE_DADOS,
                        ind.getCodigo() + " sem dados recentes",
                        "Último valor definitivo: " + ultimo.map(YearMonth::toString).orElse("nenhum") + ".",
                        "Cobrar a área responsável pelo lançamento do indicador."));
            }
        }

        lista.sort(Comparator.comparing(Alerta::nivel));
        return lista;
    }

    Optional<Alerta> alertaRegulatorio() {
        Optional<Indicador> emissoes = indicadores.buscarPorCodigo(codigoEmissoes);
        if (emissoes.isEmpty()) {
            return Optional.empty();
        }
        SerieTemporal serie = serieDe(emissoes.get());
        List<Map.Entry<YearMonth, Double>> ano = serie.ultimos(12);
        if (ano.size() < 12) {
            return Optional.empty();
        }
        double total = ano.stream().mapToDouble(Map.Entry::getValue).sum();
        String periodo = ano.get(0).getKey() + " a " + ano.get(11).getKey();
        if (total > SBCE_CONCILIACAO) {
            return Optional.of(new Alerta(Alerta.Nivel.ALTO, Alerta.Categoria.REGULATORIO,
                    "Emissões acima de 25 mil tCO₂e/ano (SBCE)",
                    String.format(PT_BR, "Emissões de %s: %s tCO₂e.", periodo, numero(total)),
                    "Além do plano de monitoramento e relato anual, preparar a conciliação periódica "
                            + "de obrigações (Lei 15.042/2024)."));
        }
        if (total > SBCE_RELATO) {
            return Optional.of(new Alerta(Alerta.Nivel.ALTO, Alerta.Categoria.REGULATORIO,
                    "Emissões acima de 10 mil tCO₂e/ano: avaliar o SBCE",
                    String.format(PT_BR, "Emissões de %s: %s tCO₂e, somando todas as plantas. A Lei 15.042/2024 "
                            + "aplica o limite a cada instalação ou fonte, conforme a regulamentação; este aviso "
                            + "indica que vale verificar o enquadramento, não que ele já existe.", periodo, numero(total)),
                    "Levantar as emissões de cada instalação e verificar, com a área jurídica, se alguma "
                            + "passa do limite do SBCE."));
        }
        return Optional.empty();
    }

    public List<Melhoria> melhorias(List<ResultadoMeta> resultados, int limite) {
        Map<Pilar, Integer> somaPesos = new EnumMap<>(Pilar.class);
        resultados.stream().filter(r -> r.status() != StatusMeta.SEM_DADOS)
                .forEach(r -> somaPesos.merge(r.indicador().getPilar(), r.meta().getPeso(), Integer::sum));
        double somaPesosPilar = somaPesos.keySet().stream()
                .mapToDouble(p -> pesosPilar.getOrDefault(p, p.getPesoPadrao())).sum();

        List<Melhoria> lista = new ArrayList<>();
        for (ResultadoMeta r : resultados) {
            double fator = switch (r.status()) {
                case CRITICA -> 2.0;
                case EM_RISCO -> 1.5;
                case ATENCAO -> 1.0;
                case NO_CAMINHO -> 0.3;
                default -> 0;
            };
            if (fator == 0) {
                continue;
            }
            Pilar p = r.indicador().getPilar();
            double ganhoPilar = Math.max(0, r.atraso()) * r.meta().getPeso() / somaPesos.get(p);
            double ganhoGeral = ganhoPilar * pesosPilar.getOrDefault(p, p.getPesoPadrao()) / somaPesosPilar;
            lista.add(new Melhoria(r, (100 - r.progresso()) * r.meta().getPeso() * fator, ganhoGeral));
        }
        lista.sort(Comparator.comparingDouble(Melhoria::prioridade).reversed());
        return lista.subList(0, Math.min(limite, lista.size()));
    }

    public Map<String, Object> detalharIndicador(long indicadorId) {
        Indicador ind = indicadores.buscarPorId(indicadorId)
                .orElseThrow(() -> new NaoEncontradoException("Indicador " + indicadorId + " não encontrado."));
        SerieTemporal serie = serieDe(ind);

        List<Map<String, Object>> pontos = new ArrayList<>();
        serie.getValores().forEach((mes, valor) -> {
            Map<String, Object> p = new LinkedHashMap<>();
            p.put("periodo", mes.toString());
            p.put("valor", valor);
            p.put("parcial", serie.isParcial(mes));
            pontos.add(p);
        });

        List<Map<String, Object>> metasInd = new ArrayList<>();
        for (Meta meta : metas.listarPorIndicador(indicadorId)) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("resultado", avaliador.avaliar(meta, serie));
            m.put("trajetoria", List.of(
                    Map.of("periodo", meta.getPeriodoBase().toString(), "valor", meta.getValorBase()),
                    Map.of("periodo", meta.getPrazo().toString(), "valor", meta.getValorAlvo())));
            m.put("tendencia", retaTendencia(serie, meta.getPrazo()));
            metasInd.add(m);
        }

        List<Medicao> registros = new ArrayList<>(medicoes.listarPorIndicador(indicadorId));
        registros.sort(Comparator.comparing(Medicao::getId).reversed());

        Map<String, Object> r = new LinkedHashMap<>();
        r.put("indicador", ind);
        r.put("pontos", pontos);
        r.put("metas", metasInd);
        r.put("medicoes", registros.subList(0, Math.min(40, registros.size())));
        return r;
    }

    private List<Map<String, Object>> retaTendencia(SerieTemporal serie, YearMonth prazo) {
        List<Map.Entry<YearMonth, Double>> pts = serie.ultimos(AvaliadorMeta.JANELA);
        if (pts.size() < 3) {
            return List.of();
        }
        YearMonth origem = pts.get(0).getKey();
        double[] x = new double[pts.size()];
        double[] y = new double[pts.size()];
        for (int i = 0; i < pts.size(); i++) {
            x[i] = origem.until(pts.get(i).getKey(), ChronoUnit.MONTHS);
            y[i] = pts.get(i).getValue();
        }
        RegressaoLinear.Ajuste a = RegressaoLinear.ajustar(x, y);
        return List.of(
                Map.of("periodo", origem.toString(), "valor", a.prever(0)),
                Map.of("periodo", prazo.toString(),
                        "valor", Math.max(0, a.prever(origem.until(prazo, ChronoUnit.MONTHS)))));
    }

    static String numero(double v) {
        if (Double.isNaN(v)) {
            return "-";
        }
        return String.format(PT_BR, Math.abs(v) >= 100 ? "%,.0f" : "%,.1f", v);
    }
}
