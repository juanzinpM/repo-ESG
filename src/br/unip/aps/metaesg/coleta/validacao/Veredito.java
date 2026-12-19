package br.unip.aps.metaesg.coleta.validacao;

public final class Veredito {
    public enum Tipo { APROVADA, SUSPEITA, REJEITADA }

    private static final Veredito APROVADO = new Veredito(Tipo.APROVADA, "");

    private final Tipo tipo;
    private final String mensagem;

    private Veredito(Tipo tipo, String mensagem) {
        this.tipo = tipo;
        this.mensagem = mensagem;
    }

    public static Veredito aprovada() {
        return APROVADO;
    }

    public static Veredito suspeita(String motivo) {
        return new Veredito(Tipo.SUSPEITA, motivo);
    }

    public static Veredito rejeitada(String motivo) {
        return new Veredito(Tipo.REJEITADA, motivo);
    }

    public Tipo getTipo() {
        return tipo;
    }

    public String getMensagem() {
        return mensagem;
    }
}
