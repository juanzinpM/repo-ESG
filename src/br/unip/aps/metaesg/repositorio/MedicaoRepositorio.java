package br.unip.aps.metaesg.repositorio;

import br.unip.aps.metaesg.modelo.Medicao;

import java.util.List;
import java.util.Optional;

public interface MedicaoRepositorio extends Repositorio<Medicao> {
    List<Medicao> listarPorIndicador(long indicadorId);

    Optional<Medicao> buscarUltima();
}
