package br.unip.aps.metaesg.analise;

import br.unip.aps.metaesg.modelo.Indicador;
import br.unip.aps.metaesg.modelo.Meta;
import br.unip.aps.metaesg.modelo.StatusMeta;
import br.unip.aps.metaesg.util.Jsonavel;

import java.time.YearMonth;
import java.util.LinkedHashMap;
import java.util.Map;

public record ResultadoMeta(Meta meta, Indicador indicador, YearMonth periodoAtual, double valorAtual,
                            double progresso, double progressoPlanejado, double valorPlanejado,
                            double projecaoNoPrazo, double variacaoMensal, double r2,
                            Tendencia tendencia, StatusMeta status) implements Jsonavel {
    public double atraso() {
        return progressoPlanejado - progresso;
    }

    @Override
    public Map<String, Object> paraMapa() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("meta", meta);
        m.put("indicador", indicador);
        m.put("periodoAtual", periodoAtual == null ? null : periodoAtual.toString());
        m.put("valorAtual", valorAtual);
        m.put("progresso", progresso);
        m.put("progressoPlanejado", progressoPlanejado);
        m.put("valorPlanejado", valorPlanejado);
        m.put("projecaoNoPrazo", projecaoNoPrazo);
        m.put("variacaoMensal", variacaoMensal);
        m.put("r2", r2);
        m.put("tendencia", tendencia);
        m.put("tendenciaRotulo", tendencia.getRotulo());
        m.put("status", status);
        m.put("statusRotulo", status.getRotulo());
        return m;
    }
}
