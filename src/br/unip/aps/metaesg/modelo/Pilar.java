package br.unip.aps.metaesg.modelo;

public enum Pilar {
    AMBIENTAL("E", "Ambiental", 0.40),
    SOCIAL("S", "Social", 0.30),
    GOVERNANCA("G", "Governança", 0.30);

    private final String sigla;
    private final String nome;
    private final double pesoPadrao;

    Pilar(String sigla, String nome, double pesoPadrao) {
        this.sigla = sigla;
        this.nome = nome;
        this.pesoPadrao = pesoPadrao;
    }

    public String getSigla() {
        return sigla;
    }

    public String getNome() {
        return nome;
    }

    public double getPesoPadrao() {
        return pesoPadrao;
    }

    public static Pilar de(String texto) {
        for (Pilar p : values()) {
            if (p.name().equalsIgnoreCase(texto) || p.sigla.equalsIgnoreCase(texto)) {
                return p;
            }
        }
        throw new IllegalArgumentException("Pilar desconhecido: " + texto);
    }
}
