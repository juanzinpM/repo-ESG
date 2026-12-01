package br.unip.aps.metaesg.modelo;

public enum StatusMeta {
    ATINGIDA(0, "Atingida"),
    NO_CAMINHO(1, "No caminho"),
    ATENCAO(2, "Atenção"),
    EM_RISCO(3, "Em risco"),
    CRITICA(4, "Crítica"),
    SEM_DADOS(5, "Sem dados");

    private final int nivel;
    private final String rotulo;

    StatusMeta(int nivel, String rotulo) {
        this.nivel = nivel;
        this.rotulo = rotulo;
    }

    public int getNivel() {
        return nivel;
    }

    public String getRotulo() {
        return rotulo;
    }
}
