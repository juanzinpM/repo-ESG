package br.unip.aps.metaesg.modelo;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

public class Indicador extends Entidade {
    private String codigo;
    private String nome;
    private Pilar pilar;
    private String unidade;
    private Agregacao agregacao;
    private String referencia;
    private String descricao;

    public Indicador() {
    }

    public Indicador(String codigo, String nome, Pilar pilar, String unidade,
                     Agregacao agregacao, String referencia, String descricao) {
        this.codigo = exigirTexto(codigo, "código");
        this.nome = exigirTexto(nome, "nome");
        this.pilar = Objects.requireNonNull(pilar, "pilar é obrigatório");
        this.unidade = exigirTexto(unidade, "unidade");
        this.agregacao = Objects.requireNonNull(agregacao, "agregação é obrigatória");
        this.referencia = referencia == null ? "" : referencia;
        this.descricao = descricao == null ? "" : descricao;
    }

    static String exigirTexto(String valor, String campo) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException("O campo " + campo + " é obrigatório.");
        }
        return valor.trim();
    }

    public boolean isPercentual() {
        return "%".equals(unidade);
    }

    public String getCodigo() {
        return codigo;
    }

    public String getNome() {
        return nome;
    }

    public Pilar getPilar() {
        return pilar;
    }

    public String getUnidade() {
        return unidade;
    }

    public Agregacao getAgregacao() {
        return agregacao;
    }

    public String getReferencia() {
        return referencia;
    }

    public String getDescricao() {
        return descricao;
    }

    @Override
    public Map<String, Object> paraMapa() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", getId());
        m.put("codigo", codigo);
        m.put("nome", nome);
        m.put("pilar", pilar);
        m.put("pilarNome", pilar.getNome());
        m.put("unidade", unidade);
        m.put("agregacao", agregacao);
        m.put("referencia", referencia);
        m.put("descricao", descricao);
        return m;
    }

    @Override
    public String toString() {
        return codigo + " - " + nome;
    }
}
