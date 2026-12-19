package br.unip.aps.metaesg.repositorio;

import br.unip.aps.metaesg.modelo.Entidade;

import java.util.List;
import java.util.Optional;

public interface Repositorio<T extends Entidade> {
    T salvar(T entidade);

    void atualizar(T entidade);

    Optional<T> buscarPorId(long id);

    List<T> listarTodos();

    default long contar() {
        return listarTodos().size();
    }
}
