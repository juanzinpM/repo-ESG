package br.unip.aps.metaesg.repositorio.memoria;

import br.unip.aps.metaesg.modelo.Entidade;
import br.unip.aps.metaesg.repositorio.Repositorio;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.TreeMap;

public abstract class RepositorioMemoria<T extends Entidade> implements Repositorio<T> {
    private final TreeMap<Long, T> dados = new TreeMap<>();
    private long proximoId = 1;

    @Override
    public synchronized T salvar(T entidade) {
        if (!entidade.isNova()) {
            throw new IllegalStateException("Entidade já possui id; use atualizar().");
        }
        entidade.setId(proximoId++);
        dados.put(entidade.getId(), entidade);
        return entidade;
    }

    @Override
    public synchronized void atualizar(T entidade) {
        if (!dados.containsKey(entidade.getId())) {
            throw new IllegalArgumentException("Registro " + entidade.getId() + " não existe.");
        }
        dados.put(entidade.getId(), entidade);
    }

    @Override
    public synchronized Optional<T> buscarPorId(long id) {
        return Optional.ofNullable(dados.get(id));
    }

    @Override
    public synchronized List<T> listarTodos() {
        return new ArrayList<>(dados.values());
    }

    @Override
    public synchronized long contar() {
        return dados.size();
    }
}
