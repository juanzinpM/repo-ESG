package br.unip.aps.metaesg.web;

import br.unip.aps.metaesg.excecao.NaoEncontradoException;
import br.unip.aps.metaesg.excecao.RegraNegocioException;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.logging.Level;
import java.util.logging.Logger;

public class ServidorWeb {
    private static final Logger LOG = Logger.getLogger(ServidorWeb.class.getName());

    static final int LIMITE_CORPO = 2 * 1024 * 1024;

    private static final Map<String, String> TIPOS = Map.of(
            "html", "text/html; charset=UTF-8",
            "css", "text/css; charset=UTF-8",
            "js", "application/javascript; charset=UTF-8",
            "svg", "image/svg+xml",
            "png", "image/png",
            "ico", "image/x-icon",
            "csv", "text/csv; charset=UTF-8");

    private final List<Rota> rotas = new ArrayList<>();
    private final Path pastaWeb;
    private HttpServer servidor;
    private ExecutorService threads;

    public ServidorWeb(Path pastaWeb) {
        this.pastaWeb = pastaWeb.toAbsolutePath().normalize();
    }

    public void adicionar(String metodo, String padrao, Rota.Tratador tratador) {
        rotas.add(new Rota(metodo, padrao, tratador));
    }

    public int iniciar(int porta) throws IOException {
        servidor = HttpServer.create(new InetSocketAddress(porta), 0);
        threads = Executors.newFixedThreadPool(8);
        servidor.setExecutor(threads);
        servidor.createContext("/", this::atender);
        servidor.start();
        return servidor.getAddress().getPort();
    }

    public void parar() {
        if (servidor != null) {
            servidor.stop(0);
            threads.shutdownNow();
        }
    }

    private void atender(HttpExchange troca) throws IOException {
        Resposta resposta;
        String caminho = troca.getRequestURI().getPath();
        try {
            if (caminho.startsWith("/api/")) {
                resposta = despacharApi(troca, caminho);
            } else {
                resposta = servirArquivo(caminho);
            }
        } catch (RegraNegocioException e) {
            resposta = Resposta.erro(422, "Regra de negócio violada", e.getMessage());
        } catch (NaoEncontradoException e) {
            resposta = Resposta.erro(404, "Não encontrado", e.getMessage());
        } catch (IllegalArgumentException e) {
            resposta = Resposta.erro(400, "Requisição inválida", e.getMessage());
        } catch (CorpoGrandeException e) {
            resposta = Resposta.erro(413, "Conteúdo muito grande", "O limite é de 2 MB por requisição.");
        } catch (RuntimeException e) {
            LOG.log(Level.SEVERE, "Erro ao atender " + caminho, e);
            resposta = Resposta.erro(500, "Erro interno", "Ocorreu um erro inesperado no servidor.");
        }
        enviar(troca, resposta);
    }

    private Resposta despacharApi(HttpExchange troca, String caminho) throws IOException {
        String metodo = troca.getRequestMethod();
        boolean caminhoExiste = false;
        for (Rota rota : rotas) {
            Optional<Map<String, String>> params = rota.casar(caminho);
            if (params.isPresent()) {
                caminhoExiste = true;
                if (rota.getMetodo().equals(metodo)) {
                    Requisicao req = new Requisicao(metodo, caminho, params.get(),
                            lerConsulta(troca.getRequestURI().getRawQuery()), lerCorpo(troca.getRequestBody()));
                    return rota.getTratador().tratar(req);
                }
            }
        }
        return caminhoExiste
                ? Resposta.erro(405, "Método não permitido", "O método " + metodo + " não é aceito nesta rota.")
                : Resposta.erro(404, "Não encontrado", "Rota " + caminho + " não existe.");
    }

    private Resposta servirArquivo(String caminho) throws IOException {
        String relativo = caminho.equals("/") ? "index.html" : caminho.substring(1);
        Path arquivo = pastaWeb.resolve(relativo).normalize();
        if (!arquivo.startsWith(pastaWeb) || !Files.isRegularFile(arquivo)) {
            return Resposta.erro(404, "Não encontrado", "Arquivo " + caminho + " não existe.");
        }
        String nome = arquivo.getFileName().toString();
        String ext = nome.substring(nome.lastIndexOf('.') + 1).toLowerCase();
        return new Resposta(200, TIPOS.getOrDefault(ext, "application/octet-stream"),
                Files.readAllBytes(arquivo), Map.of());
    }

    private static void enviar(HttpExchange troca, Resposta r) throws IOException {
        troca.getResponseHeaders().set("Content-Type", r.tipoConteudo());
        troca.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
        troca.getResponseHeaders().set("Cache-Control", "no-store");
        r.cabecalhos().forEach((k, v) -> troca.getResponseHeaders().set(k, v));
        troca.sendResponseHeaders(r.status(), r.corpo().length == 0 ? -1 : r.corpo().length);
        try (OutputStream out = troca.getResponseBody()) {
            out.write(r.corpo());
        }
    }

    private static String lerCorpo(InputStream in) throws IOException {
        byte[] bytes = in.readNBytes(LIMITE_CORPO + 1);
        if (bytes.length > LIMITE_CORPO) {
            throw new CorpoGrandeException();
        }
        return new String(bytes, StandardCharsets.UTF_8);
    }

    private static Map<String, String> lerConsulta(String query) {
        Map<String, String> mapa = new HashMap<>();
        if (query == null || query.isBlank()) {
            return mapa;
        }
        for (String par : query.split("&")) {
            String[] kv = par.split("=", 2);
            mapa.put(URLDecoder.decode(kv[0], StandardCharsets.UTF_8),
                    kv.length > 1 ? URLDecoder.decode(kv[1], StandardCharsets.UTF_8) : "");
        }
        return mapa;
    }

    private static final class CorpoGrandeException extends RuntimeException {
        private static final long serialVersionUID = 1L;

        CorpoGrandeException() {
            super("corpo muito grande");
        }
    }
}
