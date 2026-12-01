package br.unip.aps.metaesg.config;

import br.unip.aps.metaesg.modelo.Pilar;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.Map;
import java.util.Properties;

public class Configuracao {
    private final Properties p = new Properties();

    public Configuracao() {
    }

    public static Configuracao carregar(Path arquivo) throws IOException {
        Configuracao c = new Configuracao();
        if (Files.exists(arquivo)) {
            try (Reader r = Files.newBufferedReader(arquivo, StandardCharsets.UTF_8)) {
                c.p.load(r);
            }
        }
        return c;
    }

    public Configuracao com(String chave, String valor) {
        p.setProperty(chave, valor);
        return this;
    }

    private String texto(String chave, String padrao) {
        return p.getProperty(chave, padrao).trim();
    }

    private double numero(String chave, double padrao) {
        return Double.parseDouble(texto(chave, String.valueOf(padrao)).replace(',', '.'));
    }

    public int porta() {
        return (int) numero("metaesg.porta", 8080);
    }

    public String persistencia() {
        return texto("metaesg.persistencia", "memoria").toLowerCase();
    }

    public String bancoUrl() {
        return texto("metaesg.db.url", "jdbc:postgresql://localhost:5432/metaesg");
    }

    public String bancoUsuario() {
        return texto("metaesg.db.usuario", "postgres");
    }

    public String bancoSenha() {
        return texto("metaesg.db.senha", "");
    }

    public String empresa() {
        return texto("metaesg.empresa", "Alimentos Serra Azul S.A. (empresa fictícia)");
    }

    public boolean carregarDadosExemplo() {
        return Boolean.parseBoolean(texto("metaesg.dados.exemplo", "true"));
    }

    public boolean simuladorAtivo() {
        return Boolean.parseBoolean(texto("metaesg.coleta.simulador", "true"));
    }

    public long intervaloColetaSegundos() {
        return (long) numero("metaesg.coleta.intervaloSegundos", 60);
    }

    public String codigoIndicadorEmissoes() {
        return texto("metaesg.indicador.emissoes", "E-01");
    }

    public Path pastaWeb() {
        return Path.of(texto("metaesg.web.pasta", "web"));
    }

    public Map<Pilar, Double> pesosPilares() {
        Map<Pilar, Double> pesos = new EnumMap<>(Pilar.class);
        for (Pilar pilar : Pilar.values()) {
            pesos.put(pilar, numero("metaesg.peso." + pilar.name().toLowerCase(), pilar.getPesoPadrao()));
        }
        return pesos;
    }
}
