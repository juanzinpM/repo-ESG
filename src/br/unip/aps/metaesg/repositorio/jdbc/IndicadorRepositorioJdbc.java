package br.unip.aps.metaesg.repositorio.jdbc;

import br.unip.aps.metaesg.modelo.Agregacao;
import br.unip.aps.metaesg.modelo.Indicador;
import br.unip.aps.metaesg.modelo.Pilar;
import br.unip.aps.metaesg.repositorio.IndicadorRepositorio;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class IndicadorRepositorioJdbc implements IndicadorRepositorio {
    private static final String COLUNAS = "id, codigo, nome, pilar, unidade, agregacao, referencia, descricao";
    private final ConexaoBanco banco;

    public IndicadorRepositorioJdbc(ConexaoBanco banco) {
        this.banco = banco;
    }

    @Override
    public Indicador salvar(Indicador i) {
        String sql = "INSERT INTO indicador (codigo, nome, pilar, unidade, agregacao, referencia, descricao) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection c = banco.abrir();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            preencher(ps, i);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                rs.next();
                i.setId(rs.getLong(1));
            }
            return i;
        } catch (SQLException e) {
            throw ConexaoBanco.erro("salvar indicador", e);
        }
    }

    @Override
    public void atualizar(Indicador i) {
        String sql = "UPDATE indicador SET codigo=?, nome=?, pilar=?, unidade=?, agregacao=?, "
                + "referencia=?, descricao=? WHERE id=?";
        try (Connection c = banco.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            preencher(ps, i);
            ps.setLong(8, i.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw ConexaoBanco.erro("atualizar indicador", e);
        }
    }

    private void preencher(PreparedStatement ps, Indicador i) throws SQLException {
        ps.setString(1, i.getCodigo());
        ps.setString(2, i.getNome());
        ps.setString(3, i.getPilar().name());
        ps.setString(4, i.getUnidade());
        ps.setString(5, i.getAgregacao().name());
        ps.setString(6, i.getReferencia());
        ps.setString(7, i.getDescricao());
    }

    @Override
    public Optional<Indicador> buscarPorId(long id) {
        return consultarUm("SELECT " + COLUNAS + " FROM indicador WHERE id = ?", id);
    }

    @Override
    public Optional<Indicador> buscarPorCodigo(String codigo) {
        return consultarUm("SELECT " + COLUNAS + " FROM indicador WHERE UPPER(codigo) = UPPER(?)", codigo);
    }

    @Override
    public List<Indicador> listarTodos() {
        List<Indicador> lista = new ArrayList<>();
        try (Connection c = banco.abrir();
             PreparedStatement ps = c.prepareStatement("SELECT " + COLUNAS + " FROM indicador ORDER BY id");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(mapear(rs));
            }
            return lista;
        } catch (SQLException e) {
            throw ConexaoBanco.erro("listar indicadores", e);
        }
    }

    private Optional<Indicador> consultarUm(String sql, Object parametro) {
        try (Connection c = banco.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setObject(1, parametro);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapear(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw ConexaoBanco.erro("buscar indicador", e);
        }
    }

    private Indicador mapear(ResultSet rs) throws SQLException {
        Indicador i = new Indicador(rs.getString("codigo"), rs.getString("nome"),
                Pilar.valueOf(rs.getString("pilar")), rs.getString("unidade"),
                Agregacao.valueOf(rs.getString("agregacao")), rs.getString("referencia"),
                rs.getString("descricao"));
        i.setId(rs.getLong("id"));
        return i;
    }
}
