package br.unip.aps.metaesg.web;

import br.unip.aps.metaesg.excecao.RegraNegocioException;
import br.unip.aps.metaesg.util.Json;

import java.util.Map;

public record Requisicao(String metodo, String caminho, Map<String, String> parametros,
                         Map<String, String> consulta, String corpo) {
    public long parametroLong(String nome) {
        try {
            return Long.parseLong(parametros.get(nome));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Parâmetro '" + nome + "' deve ser numérico.");
        }
    }

    public Map<String, Object> corpoJson() {
        if (corpo == null || corpo.isBlank()) {
            throw new IllegalArgumentException("O corpo da requisição está vazio.");
        }
        return Json.lerObjeto(corpo);
    }

    public static String texto(Map<String, Object> json, String campo) {
        Object v = json.get(campo);
        if (v == null || v.toString().isBlank()) {
            throw new RegraNegocioException("O campo '" + campo + "' é obrigatório.");
        }
        if (v instanceof Double d) {
            return d == Math.rint(d) ? String.valueOf(d.longValue())
                    : java.math.BigDecimal.valueOf(d).toPlainString().replace('.', ',');
        }
        return v.toString();
    }

    public static String textoOpcional(Map<String, Object> json, String campo, String padrao) {
        Object v = json.get(campo);
        return v == null ? padrao : v.toString();
    }
}
