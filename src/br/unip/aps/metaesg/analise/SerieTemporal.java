package br.unip.aps.metaesg.analise;

import br.unip.aps.metaesg.modelo.Indicador;
import br.unip.aps.metaesg.modelo.Medicao;
import br.unip.aps.metaesg.modelo.OrigemDado;

import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Collectors;

public class SerieTemporal {
    private final Indicador indicador;
    private final TreeMap<YearMonth, Double> valores = new TreeMap<>();
    private final TreeMap<YearMonth, Boolean> parcial = new TreeMap<>();

    public SerieTemporal(Indicador indicador, List<Medicao> medicoes, YearMonth mesAtual) {
        this.indicador = indicador;
        Map<YearMonth, List<Medicao>> porMes = medicoes.stream()
                .filter(m -> m.getStatus().entraNaAnalise())
                .collect(Collectors.groupingBy(Medicao::getPeriodo, TreeMap::new, Collectors.toList()));
        for (Map.Entry<YearMonth, List<Medicao>> e : porMes.entrySet()) {
            List<Double> consolidados = e.getValue().stream()
                    .filter(m -> m.getOrigem() != OrigemDado.SENSOR).map(Medicao::getValor).toList();
            List<Double> doMes = consolidados.isEmpty()
                    ? e.getValue().stream().map(Medicao::getValor).toList()
                    : consolidados;
            valores.put(e.getKey(), indicador.getAgregacao().aplicar(doMes));
            parcial.put(e.getKey(), consolidados.isEmpty() && !e.getKey().isBefore(mesAtual));
        }
    }

    public Indicador getIndicador() {
        return indicador;
    }

    public NavigableMap<YearMonth, Double> getValores() {
        return java.util.Collections.unmodifiableNavigableMap(valores);
    }

    public boolean isParcial(YearMonth mes) {
        return parcial.getOrDefault(mes, false);
    }

    public NavigableMap<YearMonth, Double> fechados() {
        TreeMap<YearMonth, Double> r = new TreeMap<>();
        valores.forEach((mes, v) -> {
            if (!isParcial(mes)) {
                r.put(mes, v);
            }
        });
        return r;
    }

    public Optional<Map.Entry<YearMonth, Double>> ultimoAte(YearMonth mes) {
        return Optional.ofNullable(fechados().floorEntry(mes));
    }

    public List<Map.Entry<YearMonth, Double>> ultimos(int n) {
        List<Map.Entry<YearMonth, Double>> todos = new ArrayList<>(fechados().entrySet());
        return todos.subList(Math.max(0, todos.size() - n), todos.size());
    }

    public boolean isVazia() {
        return fechados().isEmpty();
    }
}
