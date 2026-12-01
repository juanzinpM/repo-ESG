package br.unip.aps.metaesg.repositorio.jdbc;

import br.unip.aps.metaesg.modelo.Medicao;
import br.unip.aps.metaesg.modelo.OrigemDado;
import br.unip.aps.metaesg.modelo.StatusMedicao;
import br.unip.aps.metaesg.repositorio.MedicaoRepositorio;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class MedicaoRepositorioJdbc implements MedicaoRepositorio {
    private static final String COLUNAS = "id, indicador_id, periodo, valor, origem, observacao, registrado_em, "
            + "status, motivo_status, hash_anterior, hash";
    private final ConexaoBanco banco;

    public MedicaoRepositorioJdbc(ConexaoBanco banco) {
        this.banco = banco;
    }

    @Override
    public Medicao salvar(Medicao m) {
        String sql = "INSERT INTO medicao (indicador_id, periodo, valor, origem, observacao, registrado_em, "
                + "status, motivo_status, hash_anterior, hash) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection c = banco.abrir();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            preencher(ps, m);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                rs.next();
                m.setId(rs.getLong(1));
            }
            return m;
        } catch (SQLException e) {
            throw ConexaoBanco.erro("salvar medição", e);
        }
    }

    @Override
    public void atualizar(Medicao m) {
        String sql = "UPDATE medicao SET indicador_id=?, periodo=?, valor=?, origem=?, observacao=?, "
                + "registrado_em=?, status=?, motivo_status=?, hash_anterior=?, hash=? WHERE id=?";
        try (Connection c = banco.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            preencher(ps, m);
            ps.setLong(11, m.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw ConexaoBanco.erro("atualizar medição", e);
        }
    }

    private void preencher(PreparedStatement ps, Medicao m) throws SQLException {
        ps.setLong(1, m.getIndicadorId());
        ps.setString(2, m.getPeriodo().toString());
        ps.setDouble(3, m.getValor());
        ps.setString(4, m.getOrigem().name());
        ps.setString(5, m.getObservacao());
        ps.setTimestamp(6, m.getRegistradoEm() == null ? null : Timestamp.from(m.getRegistradoEm()));
        ps.setString(7, m.getStatus().name());
        ps.setString(8, m.getMotivoStatus());
        ps.setString(9, m.getHashAnterior());
        ps.setString(10, m.getHash());
    }

    @Override
    public Optional<Medicao> buscarPorId(long id) {
        List<Medicao> r = consultar("SELECT " + COLUNAS + " FROM medicao WHERE id = ?", id);
        return r.isEmpty() ? Optional.empty() : Optional.of(r.get(0));
    }

    @Override
    public List<Medicao> listarTodos() {
        return consultar("SELECT " + COLUNAS + " FROM medicao ORDER BY id", null);
    }

    @Override
    public List<Medicao> listarPorIndicador(long indicadorId) {
        return consultar("SELECT " + COLUNAS + " FROM medicao WHERE indicador_id = ? ORDER BY periodo, id",
                indicadorId);
    }

    @Override
    public Optional<Medicao> buscarUltima() {
        List<Medicao> r = consultar("SELECT " + COLUNAS + " FROM medicao ORDER BY id DESC LIMIT 1", null);
        return r.isEmpty() ? Optional.empty() : Optional.of(r.get(0));
    }

    private List<Medicao> consultar(String sql, Object parametro) {
        List<Medicao> lista = new ArrayList<>();
        try (Connection c = banco.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            if (parametro != null) {
                ps.setObject(1, parametro);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Medicao m = new Medicao(rs.getLong("indicador_id"), YearMonth.parse(rs.getString("periodo")),
                            rs.getDouble("valor"), OrigemDado.valueOf(rs.getString("origem")),
                            rs.getString("observacao"));
                    m.setId(rs.getLong("id"));
                    Timestamp t = rs.getTimestamp("registrado_em");
                    m.setRegistradoEm(t == null ? null : t.toInstant());
                    m.setStatus(StatusMedicao.valueOf(rs.getString("status")));
                    m.setMotivoStatus(rs.getString("motivo_status"));
                    m.setHashAnterior(rs.getString("hash_anterior"));
                    m.setHash(rs.getString("hash"));
                    lista.add(m);
                }
            }
            return lista;
        } catch (SQLException e) {
            throw ConexaoBanco.erro("consultar medições", e);
        }
    }
}
