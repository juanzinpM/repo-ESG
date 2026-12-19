package br.unip.aps.metaesg.repositorio.memoria;

import br.unip.aps.metaesg.modelo.Meta;
import br.unip.aps.metaesg.repositorio.MetaRepositorio;

import java.util.List;

public class MetaRepositorioMemoria extends RepositorioMemoria<Meta> implements MetaRepositorio {
    @Override
    public List<Meta> listarPorIndicador(long indicadorId) {
        return listarTodos().stream().filter(m -> m.getIndicadorId() == indicadorId).toList();
    }
}
