package br.unip.aps.metaesg.web.api;

import br.unip.aps.metaesg.SistemaEsg;
import br.unip.aps.metaesg.analise.ResultadoMeta;
import br.unip.aps.metaesg.analise.ServicoAnalise;
import br.unip.aps.metaesg.coleta.CadeiaIntegridade;
import br.unip.aps.metaesg.coleta.ImportadorCsv;
import br.unip.aps.metaesg.coleta.LeituraBruta;
import br.unip.aps.metaesg.coleta.ServicoColeta;
import br.unip.aps.metaesg.excecao.NaoEncontradoException;
import br.unip.aps.metaesg.excecao.RegraNegocioException;
import br.unip.aps.metaesg.modelo.Agregacao;
import br.unip.aps.metaesg.modelo.Indicador;
import br.unip.aps.metaesg.modelo.Medicao;
import br.unip.aps.metaesg.modelo.Meta;
import br.unip.aps.metaesg.modelo.OrigemDado;
import br.unip.aps.metaesg.modelo.Pilar;
import br.unip.aps.metaesg.modelo.StatusMeta;
import br.unip.aps.metaesg.web.Requisicao;
import br.unip.aps.metaesg.web.Resposta;
import br.unip.aps.metaesg.web.ServidorWeb;

import java.time.Instant;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ApiEsg {
    private final SistemaEsg sistema;
    private final ServicoColeta coleta;
    private final ServicoAnalise analise;

    public ApiEsg(SistemaEsg sistema) {
        this.sistema = sistema;
        this.coleta = sistema.getColeta();
        this.analise = sistema.getAnalise();
    }

    public void registrar(ServidorWeb s) {
        s.adicionar("GET", "/api/info", r -> Resposta.ok(info()));
        s.adicionar("GET", "/api/painel", r -> Resposta.ok(painel()));
        s.adicionar("GET", "/api/indicadores", r -> Resposta.ok(sistema.getIndicadores().listarTodos()));
        s.adicionar("POST", "/api/indicadores", this::criarIndicador);
        s.adicionar("GET", "/api/indicadores/{id}", r -> Resposta.ok(analise.detalharIndicador(r.parametroLong("id"))));
        s.adicionar("GET", "/api/metas", r -> Resposta.ok(analise.avaliarMetas()));
        s.adicionar("POST", "/api/metas", this::criarMeta);
        s.adicionar("GET", "/api/alertas", r -> Resposta.ok(alertas()));
        s.adicionar("POST", "/api/medicoes", this::registrarMedicao);
        s.adicionar("GET", "/api/medicoes/suspeitas", r -> Resposta.ok(suspeitas()));
        s.adicionar("POST", "/api/medicoes/{id}/confirmar", this::confirmar);
        s.adicionar("POST", "/api/importacoes/csv", this::importarCsv);
        s.adicionar("POST", "/api/coletas/sensores", r -> Resposta.ok(coleta.coletar(sistema.getSimulador())));
        s.adicionar("GET", "/api/integridade", r -> Resposta.ok(coleta.verificarIntegridade()));
        s.adicionar("GET", "/api/relatorio", r -> Resposta.ok(relatorio()));
        s.adicionar("GET", "/api/exportacao/medicoes.csv", r -> exportarCsv());
    }

    private Map<String, Object> info() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("sistema", "MetaESG");
        m.put("versao", "1.0");
        m.put("empresa", sistema.getConfig().empresa());
        m.put("mesAtual", analise.mesAtual().toString());
        m.put("persistencia", sistema.getConfig().persistencia());
        m.put("dadosFicticios", sistema.getConfig().carregarDadosExemplo());
        return m;
    }

    private Map<String, Object> painel() {
        List<ResultadoMeta> resultados = analise.avaliarMetas();
        CadeiaIntegridade.Resultado integridade = coleta.verificarIntegridade();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("info", info());
        m.put("indice", analise.indice(resultados));
        m.put("historico", analise.historicoIndice(12));
        m.put("contagemStatus", contarStatus(resultados));
        m.put("metas", resultados);
        m.put("alertas", analise.alertas(resultados, integridade));
        m.put("melhorias", analise.melhorias(resultados, 5));
        m.put("integridade", integridade);
        m.put("totalMedicoes", sistema.getMedicoes().contar());
        m.put("ultimaColeta", sistema.getMedicoes().buscarUltima()
                .map(Medicao::getRegistradoEm).map(Instant::toString).orElse(null));
        return m;
    }

    private Map<String, Object> alertas() {
        List<ResultadoMeta> resultados = analise.avaliarMetas();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("alertas", analise.alertas(resultados, coleta.verificarIntegridade()));
        m.put("melhorias", analise.melhorias(resultados, 10));
        return m;
    }

    private static Map<String, Integer> contarStatus(List<ResultadoMeta> resultados) {
        Map<StatusMeta, Integer> cont = new EnumMap<>(StatusMeta.class);
        for (StatusMeta s : StatusMeta.values()) {
            cont.put(s, 0);
        }
        resultados.forEach(r -> cont.merge(r.status(), 1, Integer::sum));
        Map<String, Integer> m = new LinkedHashMap<>();
        cont.forEach((k, v) -> m.put(k.name(), v));
        return m;
    }

    private Resposta registrarMedicao(Requisicao r) {
        Map<String, Object> json = r.corpoJson();
        String origemTexto = Requisicao.textoOpcional(json, "origem", "MANUAL").toUpperCase(Locale.ROOT);
        OrigemDado origem;
        try {
            origem = OrigemDado.valueOf(origemTexto);
        } catch (IllegalArgumentException e) {
            throw new RegraNegocioException("Origem inválida: " + origemTexto);
        }
        if (origem != OrigemDado.MANUAL && origem != OrigemDado.API) {
            throw new RegraNegocioException("Por esta rota a origem deve ser MANUAL ou API.");
        }
        Medicao m = coleta.registrar(new LeituraBruta(Requisicao.texto(json, "codigo"),
                Requisicao.texto(json, "periodo"), Requisicao.texto(json, "valor"), origem,
                Requisicao.textoOpcional(json, "observacao", "")));
        return Resposta.criado(m);
    }

    private Resposta confirmar(Requisicao r) {
        Map<String, Object> json = r.corpoJson();
        return Resposta.ok(coleta.confirmar(r.parametroLong("id"),
                Requisicao.textoOpcional(json, "justificativa", "")));
    }

    private List<Map<String, Object>> suspeitas() {
        return sistema.getMedicoes().listarTodos().stream()
                .filter(m -> m.getStatus() == br.unip.aps.metaesg.modelo.StatusMedicao.SUSPEITA)
                .map(m -> {
                    Map<String, Object> mapa = m.paraMapa();
                    mapa.put("codigo", sistema.getIndicadores().buscarPorId(m.getIndicadorId())
                            .map(Indicador::getCodigo).orElse("?"));
                    return mapa;
                }).toList();
    }

    private Resposta importarCsv(Requisicao r) {
        if (r.corpo() == null || r.corpo().isBlank()) {
            throw new RegraNegocioException("O arquivo CSV está vazio.");
        }
        return Resposta.ok(coleta.coletar(new ImportadorCsv(r.corpo(), r.consulta().get("nome"))));
    }

    private Resposta criarIndicador(Requisicao r) {
        Map<String, Object> json = r.corpoJson();
        String codigo = Requisicao.texto(json, "codigo").trim().toUpperCase(Locale.ROOT);
        if (sistema.getIndicadores().buscarPorCodigo(codigo).isPresent()) {
            throw new RegraNegocioException("Já existe um indicador com o código " + codigo + ".");
        }
        try {
            Pilar pilar = Pilar.de(Requisicao.texto(json, "pilar"));
            if (!codigo.startsWith(pilar.getSigla() + "-")) {
                throw new RegraNegocioException("O código de um indicador " + pilar.getNome().toLowerCase(Locale.ROOT)
                        + " deve começar com " + pilar.getSigla() + "-, por exemplo " + pilar.getSigla() + "-04.");
            }
            Agregacao agregacao = Agregacao.valueOf(
                    Requisicao.textoOpcional(json, "agregacao", "MEDIA").toUpperCase(Locale.ROOT));
            Indicador indicador = new Indicador(codigo, Requisicao.texto(json, "nome"), pilar,
                    Requisicao.texto(json, "unidade"), agregacao,
                    Requisicao.textoOpcional(json, "referencia", ""),
                    Requisicao.textoOpcional(json, "descricao", ""));
            return Resposta.criado(sistema.getIndicadores().salvar(indicador));
        } catch (IllegalArgumentException e) {
            throw new RegraNegocioException(e.getMessage().startsWith("No enum")
                    ? "A consolidação mensal deve ser SOMA ou MEDIA." : e.getMessage());
        }
    }

    private Resposta criarMeta(Requisicao r) {
        Map<String, Object> json = r.corpoJson();
        String codigo = Requisicao.texto(json, "codigo");
        Indicador ind = sistema.getIndicadores().buscarPorCodigo(codigo)
                .orElseThrow(() -> new NaoEncontradoException("Indicador '" + codigo + "' não cadastrado."));
        try {
            Meta meta = Meta.criar(Requisicao.texto(json, "tipo"), ind.getId(),
                    Requisicao.texto(json, "descricao"),
                    numero(Requisicao.texto(json, "valorBase")),
                    YearMonth.parse(Requisicao.texto(json, "periodoBase")),
                    numero(Requisicao.texto(json, "valorAlvo")),
                    YearMonth.parse(Requisicao.texto(json, "prazo")),
                    (int) numero(Requisicao.textoOpcional(json, "peso", "2")),
                    Requisicao.textoOpcional(json, "acaoSugerida", ""),
                    Requisicao.textoOpcional(json, "alinhamento", ""));
            return Resposta.criado(sistema.getMetas().salvar(meta));
        } catch (DateTimeParseException e) {
            throw new RegraNegocioException("Use o formato AAAA-MM nos períodos.");
        } catch (IllegalArgumentException e) {
            throw new RegraNegocioException(e.getMessage());
        }
    }

    private static double numero(String texto) {
        try {
            return Double.parseDouble(texto.replace(',', '.'));
        } catch (NumberFormatException e) {
            throw new RegraNegocioException("Número inválido: " + texto);
        }
    }

    private Map<String, Object> relatorio() {
        List<ResultadoMeta> resultados = analise.avaliarMetas();
        resultados.sort(Comparator.comparing((ResultadoMeta x) -> x.indicador().getCodigo()));
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("info", info());
        m.put("geradoEm", Instant.now(sistema.getRelogio()).toString());
        m.put("indice", analise.indice(resultados));
        m.put("contagemStatus", contarStatus(resultados));
        m.put("metas", resultados);
        m.put("alertas", analise.alertas(resultados, coleta.verificarIntegridade()));
        m.put("integridade", coleta.verificarIntegridade());
        return m;
    }

    private Resposta exportarCsv() {
        StringBuilder sb = new StringBuilder("id;codigo;periodo;valor;origem;status;registrado_em;hash\n");
        Map<Long, String> codigos = new java.util.HashMap<>();
        sistema.getIndicadores().listarTodos().forEach(i -> codigos.put(i.getId(), i.getCodigo()));
        for (Medicao m : sistema.getMedicoes().listarTodos()) {
            sb.append(m.getId()).append(';').append(codigos.get(m.getIndicadorId())).append(';')
                    .append(m.getPeriodo()).append(';')
                    .append(String.format(Locale.forLanguageTag("pt-BR"), "%.3f", m.getValor())).append(';')
                    .append(m.getOrigem()).append(';').append(m.getStatus()).append(';')
                    .append(m.getRegistradoEm()).append(';').append(m.getHash()).append('\n');
        }
        return Resposta.arquivo("text/csv; charset=UTF-8", "medicoes-metaesg.csv", "﻿" + sb);
    }
}
