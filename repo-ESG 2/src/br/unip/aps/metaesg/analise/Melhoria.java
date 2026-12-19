package br.unip.aps.metaesg.analise;

import br.unip.aps.metaesg.util.Jsonavel;

import java.util.LinkedHashMap;
import java.util.Map;

public record Melhoria(ResultadoMeta resultado, double prioridade, double ganhoIndice) implements Jsonavel {
    @Override
    public Map<String, Object> paraMapa() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("codigo", resultado.indicador().getCodigo());
        m.put("indicador", resultado.indicador().getNome());
        m.put("pilar", resultado.indicador().getPilar());
        m.put("meta", resultado.meta().getDescricao());
        m.put("status", resultado.status());
        m.put("statusRotulo", resultado.status().getRotulo());
        m.put("progresso", resultado.progresso());
        m.put("progressoPlanejado", resultado.progressoPlanejado());
        m.put("prioridade", prioridade);
        m.put("ganhoIndice", ganhoIndice);
        m.put("acao", resultado.meta().getAcaoSugerida());
        return m;
    }
}
