package br.unip.aps.metaesg.web;

import br.unip.aps.metaesg.util.Json;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

public record Resposta(int status, String tipoConteudo, byte[] corpo, Map<String, String> cabecalhos) {
    public static final String JSON = "application/json; charset=UTF-8";

    public static Resposta ok(Object valor) {
        return json(200, valor);
    }

    public static Resposta criado(Object valor) {
        return json(201, valor);
    }

    public static Resposta json(int status, Object valor) {
        return new Resposta(status, JSON, Json.escrever(valor).getBytes(StandardCharsets.UTF_8), Map.of());
    }

    public static Resposta erro(int status, String erro, String mensagem) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("status", status);
        m.put("erro", erro);
        m.put("mensagem", mensagem);
        return json(status, m);
    }

    public static Resposta arquivo(String tipo, String nome, String conteudo) {
        return new Resposta(200, tipo, conteudo.getBytes(StandardCharsets.UTF_8),
                Map.of("Content-Disposition", "attachment; filename=\"" + nome + "\""));
    }
}
