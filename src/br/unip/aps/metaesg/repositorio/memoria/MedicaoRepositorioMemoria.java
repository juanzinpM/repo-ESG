package br.unip.aps.metaesg.repositorio.memoria;

import br.unip.aps.metaesg.modelo.Medicao;
import br.unip.aps.metaesg.repositorio.MedicaoRepositorio;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public class MedicaoRepositorioMemoria extends RepositorioMemoria<Medicao> implements MedicaoRepositorio {
    @Override
    public List<Medicao> listarPorIndicador(long indicadorId) {
        return listarTodos().stream()
                .filter(m -> m.getIndicadorId() == indicadorId)
                .sorted(Comparator.comparing(Medicao::getPeriodo).thenComparing(Medicao::getId))
                .toList();
    }

    @Override
    public Optional<Medicao> buscarUltima() {
        List<Medicao> todas = listarTodos();
        return todas.isEmpty() ? Optional.empty() : Optional.of(todas.get(todas.size() - 1));
    }
}
