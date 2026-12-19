package br.unip.aps.metaesg.coleta;

import br.unip.aps.metaesg.modelo.Medicao;
import br.unip.aps.metaesg.util.Jsonavel;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class CadeiaIntegridade {
    public static final String GENESE = "0".repeat(64);

    private CadeiaIntegridade() {
    }

    public static String calcular(Medicao medicao, String hashAnterior) {
        try {
            MessageDigest sha = MessageDigest.getInstance("SHA-256");
            String texto = hashAnterior + "#" + medicao.conteudoParaHash();
            return HexFormat.of().formatHex(sha.digest(texto.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 indisponível", e);
        }
    }

    public static Resultado verificar(List<Medicao> medicoes) {
        String anterior = GENESE;
        for (Medicao m : medicoes) {
            if (!anterior.equals(m.getHashAnterior())) {
                return new Resultado(false, medicoes.size(), m.getId(),
                        "O elo da medição " + m.getId() + " não aponta para a medição anterior.");
            }
            String esperado = calcular(m, anterior);
            if (!esperado.equals(m.getHash())) {
                return new Resultado(false, medicoes.size(), m.getId(),
                        "Os dados da medição " + m.getId() + " foram alterados após o registro.");
            }
            anterior = m.getHash();
        }
        return new Resultado(true, medicoes.size(), 0,
                "Todas as " + medicoes.size() + " medições conferem com a cadeia de hashes.");
    }

    public record Resultado(boolean integra, int totalVerificado, long primeiraFalha, String mensagem)
            implements Jsonavel {
        @Override
        public Map<String, Object> paraMapa() {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("integra", integra);
            m.put("totalVerificado", totalVerificado);
            m.put("primeiraFalha", primeiraFalha);
            m.put("mensagem", mensagem);
            return m;
        }
    }
}
