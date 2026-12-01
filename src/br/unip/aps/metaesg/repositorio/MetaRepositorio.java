package br.unip.aps.metaesg.repositorio;

import br.unip.aps.metaesg.modelo.Meta;

import java.util.List;

public interface MetaRepositorio extends Repositorio<Meta> {
    List<Meta> listarPorIndicador(long indicadorId);
}
