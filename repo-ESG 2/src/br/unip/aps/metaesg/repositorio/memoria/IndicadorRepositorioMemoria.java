package br.unip.aps.metaesg.repositorio.memoria;

import br.unip.aps.metaesg.modelo.Indicador;
import br.unip.aps.metaesg.repositorio.IndicadorRepositorio;

import java.util.Optional;

public class IndicadorRepositorioMemoria extends RepositorioMemoria<Indicador> implements IndicadorRepositorio {
    @Override
    public Optional<Indicador> buscarPorCodigo(String codigo) {
        return listarTodos().stream()
                .filter(i -> i.getCodigo().equalsIgnoreCase(codigo == null ? "" : codigo.trim()))
                .findFirst();
    }
}
