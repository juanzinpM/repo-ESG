package br.unip.aps.metaesg.util;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class Json {
    private Json() {
    }

    public static String escrever(Object valor) {
        StringBuilder sb = new StringBuilder();
        escreverValor(sb, valor);
        return sb.toString();
    }

    private static void escreverValor(StringBuilder sb, Object valor) {
        if (valor == null) {
            sb.append("null");
        } else if (valor instanceof Jsonavel j) {
            escreverValor(sb, j.paraMapa());
        } else if (valor instanceof String s) {
            escreverTexto(sb, s);
        } else if (valor instanceof Double d) {
            if (d.isNaN() || d.isInfinite()) {
                sb.append("null");
            } else {
                sb.append(formatarNumero(d));
            }
        } else if (valor instanceof Number || valor instanceof Boolean) {
            sb.append(valor);
        } else if (valor instanceof Enum<?> e) {
            escreverTexto(sb, e.name());
        } else if (valor instanceof Map<?, ?> mapa) {
            sb.append('{');
            Iterator<? extends Map.Entry<?, ?>> it = mapa.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<?, ?> entrada = it.next();
                escreverTexto(sb, String.valueOf(entrada.getKey()));
                sb.append(':');
                escreverValor(sb, entrada.getValue());
                if (it.hasNext()) {
                    sb.append(',');
                }
            }
            sb.append('}');
        } else if (valor instanceof Iterable<?> lista) {
            sb.append('[');
            Iterator<?> it = lista.iterator();
            while (it.hasNext()) {
                escreverValor(sb, it.next());
                if (it.hasNext()) {
                    sb.append(',');
                }
            }
            sb.append(']');
        } else {
            escreverTexto(sb, valor.toString());
        }
    }

    private static String formatarNumero(double d) {
        if (d == Math.rint(d) && Math.abs(d) < 1e15) {
            return String.valueOf((long) d);
        }
        double arredondado = Math.round(d * 10000.0) / 10000.0;
        return String.valueOf(arredondado);
    }

    private static void escreverTexto(StringBuilder sb, String s) {
        sb.append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                case '<' -> sb.append("\\u003c");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        sb.append('"');
    }

    public static Object ler(String texto) {
        Leitor leitor = new Leitor(texto);
        leitor.pularEspacos();
        Object valor = leitor.lerValor();
        leitor.pularEspacos();
        if (!leitor.fim()) {
            throw new IllegalArgumentException("JSON inválido: conteúdo extra na posição " + leitor.pos);
        }
        return valor;
    }

    @SuppressWarnings("unchecked")
    public static Map<String, Object> lerObjeto(String texto) {
        Object valor = ler(texto);
        if (!(valor instanceof Map)) {
            throw new IllegalArgumentException("JSON inválido: era esperado um objeto.");
        }
        return (Map<String, Object>) valor;
    }

    private static final class Leitor {
        private final String s;
        private int pos;

        Leitor(String s) {
            if (s == null) {
                throw new IllegalArgumentException("JSON inválido: corpo vazio.");
            }
            this.s = s;
        }

        boolean fim() {
            return pos >= s.length();
        }

        void pularEspacos() {
            while (!fim() && Character.isWhitespace(s.charAt(pos))) {
                pos++;
            }
        }

        Object lerValor() {
            if (fim()) {
                throw erro("fim inesperado");
            }
            char c = s.charAt(pos);
            return switch (c) {
                case '{' -> lerObjeto();
                case '[' -> lerLista();
                case '"' -> lerTexto();
                case 't' -> lerLiteral("true", Boolean.TRUE);
                case 'f' -> lerLiteral("false", Boolean.FALSE);
                case 'n' -> lerLiteral("null", null);
                default -> {
                    if (c == '-' || Character.isDigit(c)) {
                        yield lerNumero();
                    }
                    throw erro("caractere inesperado '" + c + "'");
                }
            };
        }

        Map<String, Object> lerObjeto() {
            Map<String, Object> mapa = new LinkedHashMap<>();
            pos++;
            pularEspacos();
            if (!fim() && s.charAt(pos) == '}') {
                pos++;
                return mapa;
            }
            while (true) {
                pularEspacos();
                if (fim() || s.charAt(pos) != '"') {
                    throw erro("nome de campo esperado");
                }
                String chave = lerTexto();
                pularEspacos();
                esperar(':');
                pularEspacos();
                mapa.put(chave, lerValor());
                pularEspacos();
                if (!fim() && s.charAt(pos) == ',') {
                    pos++;
                    continue;
                }
                esperar('}');
                return mapa;
            }
        }

        List<Object> lerLista() {
            List<Object> lista = new ArrayList<>();
            pos++;
            pularEspacos();
            if (!fim() && s.charAt(pos) == ']') {
                pos++;
                return lista;
            }
            while (true) {
                pularEspacos();
                lista.add(lerValor());
                pularEspacos();
                if (!fim() && s.charAt(pos) == ',') {
                    pos++;
                    continue;
                }
                esperar(']');
                return lista;
            }
        }

        String lerTexto() {
            StringBuilder sb = new StringBuilder();
            pos++;
            while (true) {
                if (fim()) {
                    throw erro("texto não terminado");
                }
                char c = s.charAt(pos++);
                if (c == '"') {
                    return sb.toString();
                }
                if (c == '\\') {
                    if (fim()) {
                        throw erro("escape incompleto");
                    }
                    char e = s.charAt(pos++);
                    switch (e) {
                        case '"', '\\', '/' -> sb.append(e);
                        case 'n' -> sb.append('\n');
                        case 'r' -> sb.append('\r');
                        case 't' -> sb.append('\t');
                        case 'b' -> sb.append('\b');
                        case 'f' -> sb.append('\f');
                        case 'u' -> {
                            if (pos + 4 > s.length()) {
                                throw erro("escape unicode incompleto");
                            }
                            sb.append((char) Integer.parseInt(s.substring(pos, pos + 4), 16));
                            pos += 4;
                        }
                        default -> throw erro("escape inválido");
                    }
                } else {
                    sb.append(c);
                }
            }
        }

        Double lerNumero() {
            int inicio = pos;
            while (!fim() && "+-0123456789.eE".indexOf(s.charAt(pos)) >= 0) {
                pos++;
            }
            try {
                return Double.valueOf(s.substring(inicio, pos));
            } catch (NumberFormatException ex) {
                throw erro("número inválido");
            }
        }

        Object lerLiteral(String literal, Object valor) {
            if (!s.startsWith(literal, pos)) {
                throw erro("literal inválido");
            }
            pos += literal.length();
            return valor;
        }

        void esperar(char c) {
            if (fim() || s.charAt(pos) != c) {
                throw erro("'" + c + "' esperado");
            }
            pos++;
        }

        IllegalArgumentException erro(String msg) {
            return new IllegalArgumentException("JSON inválido: " + msg + " (posição " + pos + ")");
        }
    }
}
