package br.unip.aps.metaesg.coleta.validacao;

import br.unip.aps.metaesg.modelo.Indicador;
import br.unip.aps.metaesg.modelo.Medicao;

import java.time.Clock;
import java.util.List;

public record ContextoValidacao(Indicador indicador, List<Medicao> historico, Clock relogio) {
}
