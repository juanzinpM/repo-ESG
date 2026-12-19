package br.unip.aps.metaesg.modelo;

public enum OrigemDado {
    MANUAL("Formulário"),

    CSV("Planilha CSV"),

    SENSOR("Sensor IoT"),

    API("Integração API");

    private final String descricao;

    OrigemDado(String descricao) {
        this.descricao = descricao;
    }

    public String getDescricao() {
        return descricao;
    }
}
