package br.unip.aps.metaesg.web;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class Rota {
    @FunctionalInterface
    public interface Tratador {
        Resposta tratar(Requisicao requisicao);
    }

    private final String metodo;
    private final String[] segmentos;
    private final Tratador tratador;

    public Rota(String metodo, String padrao, Tratador tratador) {
        this.metodo = metodo;
        this.segmentos = padrao.split("/");
        this.tratador = tratador;
    }

    public String getMetodo() {
        return metodo;
    }

    public Tratador getTratador() {
        return tratador;
    }

    public Optional<Map<String, String>> casar(String caminho) {
        String[] partes = caminho.split("/");
        if (partes.length != segmentos.length) {
            return Optional.empty();
        }
        Map<String, String> parametros = new HashMap<>();
        for (int i = 0; i < partes.length; i++) {
            String s = segmentos[i];
            if (s.startsWith("{") && s.endsWith("}")) {
                parametros.put(s.substring(1, s.length() - 1), partes[i]);
            } else if (!s.equals(partes[i])) {
                return Optional.empty();
            }
        }
        return Optional.of(parametros);
    }
}
