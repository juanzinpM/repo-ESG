package br.unip.aps.metaesg.analise;

public enum Tendencia {
    MELHORANDO("Melhorando"),
    ESTAVEL("Estável"),
    PIORANDO("Piorando");

    private final String rotulo;

    Tendencia(String rotulo) {
        this.rotulo = rotulo;
    }

    public String getRotulo() {
        return rotulo;
    }
}
