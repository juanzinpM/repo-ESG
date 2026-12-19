package br.unip.aps.metaesg.repositorio.jdbc;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class ConexaoBanco {
    private final String url;
    private final String usuario;
    private final String senha;

    public ConexaoBanco(String url, String usuario, String senha) {
        this.url = url;
        this.usuario = usuario;
        this.senha = senha;
    }

    public Connection abrir() throws SQLException {
        return DriverManager.getConnection(url, usuario, senha);
    }

    public void criarTabelas(Path script) {
        try (Connection c = abrir(); Statement st = c.createStatement()) {
            String sql = Files.readString(script, StandardCharsets.UTF_8);
            for (String comando : sql.split(";")) {
                if (!comando.isBlank()) {
                    st.execute(comando);
                }
            }
        } catch (SQLException | IOException e) {
            throw new IllegalStateException("Falha ao preparar o banco: " + e.getMessage(), e);
        }
    }

    static RuntimeException erro(String operacao, SQLException e) {
        return new IllegalStateException("Erro no banco ao " + operacao + ": " + e.getMessage(), e);
    }
}
