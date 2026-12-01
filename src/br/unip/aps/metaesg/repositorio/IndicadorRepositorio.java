package br.unip.aps.metaesg.repositorio;

import br.unip.aps.metaesg.modelo.Indicador;

import java.util.Optional;

public interface IndicadorRepositorio extends Repositorio<Indicador> {
    Optional<Indicador> buscarPorCodigo(String codigo);
}
