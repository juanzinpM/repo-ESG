package br.unip.aps.metaesg.modelo;

public enum StatusMedicao {
    VALIDA,

    SUSPEITA,

    CONFIRMADA;

    public boolean entraNaAnalise() {
        return this != SUSPEITA;
    }
}
