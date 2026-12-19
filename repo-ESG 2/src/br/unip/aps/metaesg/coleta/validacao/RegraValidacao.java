package br.unip.aps.metaesg.coleta.validacao;

import br.unip.aps.metaesg.modelo.Medicao;

@FunctionalInterface
public interface RegraValidacao {
    Veredito avaliar(Medicao medicao, ContextoValidacao contexto);
}
