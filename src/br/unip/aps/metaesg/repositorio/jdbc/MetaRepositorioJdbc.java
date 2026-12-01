package br.unip.aps.metaesg.repositorio.jdbc;

import br.unip.aps.metaesg.modelo.Meta;
import br.unip.aps.metaesg.repositorio.MetaRepositorio;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class MetaRepositorioJdbc implements MetaRepositorio {
    private static final String COLUNAS = "id, tipo, indicador_id, descricao, valor_base, periodo_base, "
            + "valor_alvo, prazo, peso, acao_sugerida, alinhamento";
    private final ConexaoBanco banco;

    public MetaRepositorioJdbc(ConexaoBanco banco) {
        this.banco = banco;
    }

    @Override
    public Meta salvar(Meta m) {
        String sql = "INSERT INTO meta (tipo, indicador_id, descricao, valor_base, periodo_base, valor_alvo, "
                + "prazo, peso, acao_sugerida, alinhamento) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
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
            throw ConexaoBanco.erro("salvar meta", e);
        }
    }

    @Override
    public void atualizar(Meta m) {
        String sql = "UPDATE meta SET tipo=?, indicador_id=?, descricao=?, valor_base=?, periodo_base=?, "
                + "valor_alvo=?, prazo=?, peso=?, acao_sugerida=?, alinhamento=? WHERE id=?";
        try (Connection c = banco.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            preencher(ps, m);
            ps.setLong(11, m.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw ConexaoBanco.erro("atualizar meta", e);
        }
    }

    private void preencher(PreparedStatement ps, Meta m) throws SQLException {
        ps.setString(1, m.getTipo());
        ps.setLong(2, m.getIndicadorId());
        ps.setString(3, m.getDescricao());
        ps.setDouble(4, m.getValorBase());
        ps.setString(5, m.getPeriodoBase().toString());
        ps.setDouble(6, m.getValorAlvo());
        ps.setString(7, m.getPrazo().toString());
        ps.setInt(8, m.getPeso());
        ps.setString(9, m.getAcaoSugerida());
        ps.setString(10, m.getAlinhamento());
    }

    @Override
    public Optional<Meta> buscarPorId(long id) {
        List<Meta> r = consultar("SELECT " + COLUNAS + " FROM meta WHERE id = ?", id);
        return r.isEmpty() ? Optional.empty() : Optional.of(r.get(0));
    }

    @Override
    public List<Meta> listarTodos() {
        return consultar("SELECT " + COLUNAS + " FROM meta ORDER BY id", null);
    }

    @Override
    public List<Meta> listarPorIndicador(long indicadorId) {
        return consultar("SELECT " + COLUNAS + " FROM meta WHERE indicador_id = ? ORDER BY id", indicadorId);
    }

    private List<Meta> consultar(String sql, Object parametro) {
        List<Meta> lista = new ArrayList<>();
        try (Connection c = banco.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            if (parametro != null) {
                ps.setObject(1, parametro);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Meta m = Meta.criar(rs.getString("tipo"), rs.getLong("indicador_id"),
                            rs.getString("descricao"), rs.getDouble("valor_base"),
                            YearMonth.parse(rs.getString("periodo_base")), rs.getDouble("valor_alvo"),
                            YearMonth.parse(rs.getString("prazo")), rs.getInt("peso"),
                            rs.getString("acao_sugerida"), rs.getString("alinhamento"));
                    m.setId(rs.getLong("id"));
                    lista.add(m);
                }
            }
            return lista;
        } catch (SQLException e) {
            throw ConexaoBanco.erro("consultar metas", e);
        }
    }
}
