package br.unip.aps.metaesg.analise;

import br.unip.aps.metaesg.util.Jsonavel;

import java.util.LinkedHashMap;
import java.util.Map;

public record Alerta(Nivel nivel, Categoria categoria, String titulo, String descricao, String recomendacao)
        implements Jsonavel {
    public enum Nivel { CRITICO, ALTO, MEDIO, BAIXO }

    public enum Categoria {
        META("Desempenho de meta"),
        REGULATORIO("Regulatório"),
        QUALIDADE_DADOS("Qualidade dos dados"),
        INTEGRIDADE("Integridade");

        private final String rotulo;

        Categoria(String rotulo) {
            this.rotulo = rotulo;
        }

        public String getRotulo() {
            return rotulo;
        }
    }

    @Override
    public Map<String, Object> paraMapa() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("nivel", nivel);
        m.put("categoria", categoria);
        m.put("categoriaRotulo", categoria.getRotulo());
        m.put("titulo", titulo);
        m.put("descricao", descricao);
        m.put("recomendacao", recomendacao);
        return m;
    }
}
