package br.unip.aps.metaesg;

import br.unip.aps.metaesg.analise.AvaliadorMeta;
import br.unip.aps.metaesg.analise.IndiceEsg;
import br.unip.aps.metaesg.analise.RegressaoLinear;
import br.unip.aps.metaesg.analise.ResultadoMeta;
import br.unip.aps.metaesg.analise.SerieTemporal;
import br.unip.aps.metaesg.coleta.CadeiaIntegridade;
import br.unip.aps.metaesg.coleta.ImportadorCsv;
import br.unip.aps.metaesg.coleta.LeituraBruta;
import br.unip.aps.metaesg.coleta.ServicoColeta;
import br.unip.aps.metaesg.coleta.SimuladorSensores;
import br.unip.aps.metaesg.config.Configuracao;
import br.unip.aps.metaesg.excecao.NaoEncontradoException;
import br.unip.aps.metaesg.excecao.RegraNegocioException;
import br.unip.aps.metaesg.modelo.Agregacao;
import br.unip.aps.metaesg.modelo.Indicador;
import br.unip.aps.metaesg.modelo.Medicao;
import br.unip.aps.metaesg.modelo.Meta;
import br.unip.aps.metaesg.modelo.OrigemDado;
import br.unip.aps.metaesg.modelo.Pilar;
import br.unip.aps.metaesg.modelo.StatusMedicao;
import br.unip.aps.metaesg.modelo.StatusMeta;
import br.unip.aps.metaesg.util.Json;
import br.unip.aps.metaesg.web.ServidorWeb;
import br.unip.aps.metaesg.web.api.ApiEsg;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Clock;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class Testes {
    static final Clock RELOGIO = Clock.fixed(Instant.parse("2026-11-15T12:00:00Z"), ZoneId.of("America/Sao_Paulo"));

    private static int aprovados;
    private static final List<String> falhas = new ArrayList<>();

    @FunctionalInterface
    interface Teste {
        void executar() throws Exception;
    }

    public static void main(String[] args) {
        rodar("JSON: escrita e leitura preservam os dados", Testes::jsonIdaEVolta);
        rodar("JSON: texto malformado é recusado", Testes::jsonInvalido);

        rodar("Meta de redução: progresso e trajetória", Testes::metaReducao);
        rodar("Meta de aumento: progresso", Testes::metaAumento);
        rodar("Meta de limite: 100% abaixo do teto", Testes::metaLimite);
        rodar("Meta: regras do construtor e fábrica", Testes::metaInvalida);

        rodar("Coleta: valor válido gera medição com hash", Testes::coletaValida);
        rodar("Coleta: valor negativo é rejeitado", Testes::coletaNegativo);
        rodar("Coleta: percentual acima de 100 é rejeitado", Testes::coletaPercentual);
        rodar("Coleta: período futuro é rejeitado", Testes::coletaFuturo);
        rodar("Coleta: mês duplicado é rejeitado", Testes::coletaDuplicada);
        rodar("Coleta: indicador inexistente", Testes::coletaIndicadorInexistente);
        rodar("Coleta: valor 10x maior fica suspeito e pode ser corrigido", Testes::coletaSuspeita);
        rodar("Coleta: confirmação de medição suspeita", Testes::confirmarSuspeita);
        rodar("Coleta: vírgula decimal e milhar", Testes::coletaFormatoBrasileiro);
        rodar("Integridade: cadeia íntegra e adulteração detectada", Testes::integridade);
        rodar("Importador CSV: cabeçalho, separadores e erros", Testes::importadorCsv);
        rodar("Simulador de sensores: leituras no mês atual", Testes::simulador);

        rodar("Regressão linear: reta exata", Testes::regressao);
        rodar("Série: valor consolidado prevalece sobre sensores", Testes::serieConsolidacao);
        rodar("Avaliador: meta atingida", Testes::statusAtingida);
        rodar("Avaliador: no caminho pela projeção", Testes::statusNoCaminho);
        rodar("Avaliador: tendência piorando é crítica", Testes::statusCritica);
        rodar("Avaliador: atraso grande é risco", Testes::statusRisco);
        rodar("Avaliador: sem dados", Testes::statusSemDados);
        rodar("Índice ESG: média ponderada por pilar", Testes::indiceEsg);
        rodar("Alerta regulatório do SBCE acima de 10 mil tCO2e", Testes::alertaSbce);
        rodar("Dados de exemplo: carga completa e íntegra", Testes::dadosExemplo);

        rodar("API: fluxo completo e códigos HTTP", Testes::api);
        rodar("API: cadastro de indicador, meta e medição", Testes::apiCadastro);

        System.out.println();
        System.out.println(aprovados + " teste(s) aprovado(s), " + falhas.size() + " falha(s).");
        falhas.forEach(f -> System.out.println("  FALHOU: " + f));
        System.exit(falhas.isEmpty() ? 0 : 1);
    }

    private static void rodar(String nome, Teste t) {
        try {
            t.executar();
            aprovados++;
            System.out.println("[ok]    " + nome);
        } catch (Throwable e) {
            falhas.add(nome + " -> " + e);
            System.out.println("[FALHA] " + nome + " -> " + e);
        }
    }

    static void verificar(boolean condicao, String mensagem) {
        if (!condicao) {
            throw new AssertionError(mensagem);
        }
    }

    static void verificarIgual(Object esperado, Object obtido) {
        if (esperado == null ? obtido != null : !esperado.equals(obtido)) {
            throw new AssertionError("esperado <" + esperado + "> mas foi <" + obtido + ">");
        }
    }

    static void verificarProximo(double esperado, double obtido) {
        if (Math.abs(esperado - obtido) > 1e-6) {
            throw new AssertionError("esperado " + esperado + " mas foi " + obtido);
        }
    }

    static <E extends Throwable> E verificarExcecao(Class<E> tipo, Teste t) {
        try {
            t.executar();
        } catch (Throwable e) {
            if (tipo.isInstance(e)) {
                return tipo.cast(e);
            }
            throw new AssertionError("esperada " + tipo.getSimpleName() + " mas veio " + e);
        }
        throw new AssertionError("esperada " + tipo.getSimpleName() + ", mas nada foi lançado");
    }

    static SistemaEsg novoSistema() {
        return new SistemaEsg(new Configuracao().com("metaesg.dados.exemplo", "false"), RELOGIO);
    }

    static Indicador indicador(SistemaEsg s, String codigo, Pilar pilar, String unidade, Agregacao ag) {
        return s.getIndicadores().salvar(new Indicador(codigo, "Indicador " + codigo, pilar, unidade, ag, "", ""));
    }

    static Medicao lancar(SistemaEsg s, String codigo, String periodo, String valor) {
        return s.getColeta().registrar(new LeituraBruta(codigo, periodo, valor, OrigemDado.MANUAL, ""));
    }

    static void serie(SistemaEsg s, String codigo, YearMonth inicio, double... valores) {
        for (int i = 0; i < valores.length; i++) {
            lancar(s, codigo, inicio.plusMonths(i).toString(), String.valueOf(valores[i]));
        }
    }

    static ResultadoMeta avaliarUnica(SistemaEsg s) {
        return s.getAnalise().avaliarMetas().get(0);
    }

    static void jsonIdaEVolta() {
        String texto = Json.escrever(Map.of("nome", "Água \"potável\"", "lista", List.of(1.5, 2, true)));
        Map<String, Object> lido = Json.lerObjeto(texto);
        verificarIgual("Água \"potável\"", lido.get("nome"));
        verificarIgual(List.of(1.5, 2.0, true), lido.get("lista"));
        verificarIgual("null", Json.escrever(Double.NaN));
    }

    static void jsonInvalido() {
        verificarExcecao(IllegalArgumentException.class, () -> Json.ler("{\"a\": }"));
        verificarExcecao(IllegalArgumentException.class, () -> Json.ler("[1, 2"));
        verificarExcecao(IllegalArgumentException.class, () -> Json.lerObjeto("[1]"));
    }

    static void metaReducao() {
        Meta m = Meta.criar("REDUCAO", 1, "Reduzir", 100, YearMonth.of(2025, 1), 50, YearMonth.of(2027, 1), 1, "", "");
        verificarProximo(40, m.progresso(80));
        verificarProximo(0, m.progresso(120));
        verificarProximo(-40, m.progressoBruto(120));
        verificarProximo(50, m.progressoPlanejado(YearMonth.of(2026, 1)));
        verificarProximo(75, m.valorPlanejado(YearMonth.of(2026, 1)));
        verificar(m.atingida(50) && !m.atingida(51), "atingida deveria valer só a partir do alvo");
        verificar(m.variacaoFavoravel(-1), "queda é favorável na redução");
    }

    static void metaAumento() {
        Meta m = Meta.criar("AUMENTO", 1, "Aumentar", 20, YearMonth.of(2025, 1), 40, YearMonth.of(2027, 1), 1, "", "");
        verificarProximo(25, m.progresso(25));
        verificarProximo(100, m.progresso(45));
        verificar(m.variacaoFavoravel(0.5), "alta é favorável no aumento");
    }

    static void metaLimite() {
        Meta m = Meta.criar("LIMITE", 1, "Limite", 3, YearMonth.of(2025, 1), 2, YearMonth.of(2027, 1), 1, "", "");
        verificarProximo(100, m.progresso(1.5));
        verificarProximo(75, m.progresso(2.5));
        verificarProximo(100, m.progressoPlanejado(YearMonth.of(2025, 2)));
    }

    static void metaInvalida() {
        verificarExcecao(IllegalArgumentException.class, () -> Meta.criar("REDUCAO", 1, "x", 10,
                YearMonth.of(2025, 1), 20, YearMonth.of(2026, 1), 1, "", ""));
        verificarExcecao(IllegalArgumentException.class, () -> Meta.criar("AUMENTO", 1, "x", 10,
                YearMonth.of(2025, 1), 20, YearMonth.of(2024, 1), 1, "", ""));
        verificarExcecao(IllegalArgumentException.class, () -> Meta.criar("AUMENTO", 1, "x", 10,
                YearMonth.of(2025, 1), 20, YearMonth.of(2026, 1), 5, "", ""));
        verificarExcecao(IllegalArgumentException.class, () -> Meta.criar("OUTRO", 1, "x", 10,
                YearMonth.of(2025, 1), 20, YearMonth.of(2026, 1), 1, "", ""));
    }

    static void coletaValida() {
        SistemaEsg s = novoSistema();
        indicador(s, "E-01", Pilar.AMBIENTAL, "tCO₂e", Agregacao.SOMA);
        Medicao m = lancar(s, "E-01", "2026-10", "1000");
        verificarIgual(1L, m.getId());
        verificarIgual(StatusMedicao.VALIDA, m.getStatus());
        verificarIgual(CadeiaIntegridade.GENESE, m.getHashAnterior());
        verificarIgual(64, m.getHash().length());
    }

    static void coletaNegativo() {
        SistemaEsg s = novoSistema();
        indicador(s, "E-01", Pilar.AMBIENTAL, "tCO₂e", Agregacao.SOMA);
        verificarExcecao(RegraNegocioException.class, () -> lancar(s, "E-01", "2026-10", "-5"));
        verificarIgual(0L, s.getMedicoes().contar());
    }

    static void coletaPercentual() {
        SistemaEsg s = novoSistema();
        indicador(s, "S-02", Pilar.SOCIAL, "%", Agregacao.MEDIA);
        verificarExcecao(RegraNegocioException.class, () -> lancar(s, "S-02", "2026-10", "101"));
        lancar(s, "S-02", "2026-10", "100");
    }

    static void coletaFuturo() {
        SistemaEsg s = novoSistema();
        indicador(s, "E-01", Pilar.AMBIENTAL, "tCO₂e", Agregacao.SOMA);
        lancar(s, "E-01", "2026-11", "10");
        RegraNegocioException e = verificarExcecao(RegraNegocioException.class,
                () -> lancar(s, "E-01", "2026-12", "10"));
        verificar(e.getMessage().contains("futuro"), "mensagem deveria citar o futuro");
        verificarExcecao(RegraNegocioException.class, () -> lancar(s, "E-01", "13/2026", "10"));
    }

    static void coletaDuplicada() {
        SistemaEsg s = novoSistema();
        indicador(s, "E-02", Pilar.AMBIENTAL, "MWh", Agregacao.SOMA);
        lancar(s, "E-02", "2026-09", "2000");
        verificarExcecao(RegraNegocioException.class, () -> lancar(s, "E-02", "2026-09", "2010"));

        s.getColeta().registrar(new LeituraBruta("E-02", "2026-09", "60", OrigemDado.SENSOR, ""));
        s.getColeta().registrar(new LeituraBruta("E-02", "2026-09", "61", OrigemDado.SENSOR, ""));
        verificarIgual(3L, s.getMedicoes().contar());
    }

    static void coletaIndicadorInexistente() {
        SistemaEsg s = novoSistema();
        verificarExcecao(NaoEncontradoException.class, () -> lancar(s, "X-99", "2026-10", "1"));
    }

    static void coletaSuspeita() {
        SistemaEsg s = novoSistema();
        indicador(s, "E-04", Pilar.AMBIENTAL, "m³/t", Agregacao.MEDIA);
        serie(s, "E-04", YearMonth.of(2026, 6), 4.0, 4.1, 3.9, 4.0);
        Medicao m = lancar(s, "E-04", "2026-10", "40,2");
        verificarIgual(StatusMedicao.SUSPEITA, m.getStatus());

        Medicao corrigida = lancar(s, "E-04", "2026-10", "4,02");
        verificarIgual(StatusMedicao.VALIDA, corrigida.getStatus());
        Indicador e04 = s.getIndicadores().buscarPorCodigo("E-04").get();
        verificarProximo(4.02, s.getAnalise().serieDe(e04).getValores().get(YearMonth.of(2026, 10)));

        Medicao normal = lancar(s, "E-04", "2026-11", "4,4");
        verificarIgual(StatusMedicao.VALIDA, normal.getStatus());
    }

    static void confirmarSuspeita() {
        SistemaEsg s = novoSistema();
        indicador(s, "E-04", Pilar.AMBIENTAL, "m³/t", Agregacao.MEDIA);
        serie(s, "E-04", YearMonth.of(2026, 6), 4.0, 4.1, 3.9, 4.0);
        Medicao m = lancar(s, "E-04", "2026-10", "40");
        verificarExcecao(RegraNegocioException.class, () -> s.getColeta().confirmar(m.getId(), " "));
        s.getColeta().confirmar(m.getId(), "Conferido com o hidrômetro");
        verificarIgual(StatusMedicao.CONFIRMADA, s.getMedicoes().buscarPorId(m.getId()).get().getStatus());
        verificar(s.getColeta().verificarIntegridade().integra(), "confirmar não pode quebrar a cadeia");
        verificarExcecao(RegraNegocioException.class, () -> s.getColeta().confirmar(1, "x"));
    }

    static void coletaFormatoBrasileiro() {
        SistemaEsg s = novoSistema();
        indicador(s, "E-02", Pilar.AMBIENTAL, "MWh", Agregacao.SOMA);
        verificarProximo(2051.4, lancar(s, "E-02", "2026-10", "2.051,4").getValor());
        verificarProximo(2051.4, lancar(s, "E-02", "2026-09", "2051.4").getValor());
        verificarProximo(10500, lancar(s, "E-02", "2026-07", "10.500").getValor());
        verificarProximo(4.02, lancar(s, "E-02", "2026-06", "4.02").getValor());
        verificarExcecao(RegraNegocioException.class, () -> lancar(s, "E-02", "2026-08", "abc"));
    }

    static void integridade() {
        SistemaEsg s = novoSistema();
        indicador(s, "E-01", Pilar.AMBIENTAL, "tCO₂e", Agregacao.SOMA);
        serie(s, "E-01", YearMonth.of(2026, 1), 100, 101, 102, 103);
        verificar(s.getColeta().verificarIntegridade().integra(), "cadeia deveria estar íntegra");

        Medicao m = s.getMedicoes().buscarPorId(2).get();
        m.setValor(50);
        s.getMedicoes().atualizar(m);
        CadeiaIntegridade.Resultado r = s.getColeta().verificarIntegridade();
        verificar(!r.integra(), "a adulteração deveria ser detectada");
        verificarIgual(2L, r.primeiraFalha());
    }

    static void importadorCsv() {
        SistemaEsg s = novoSistema();
        indicador(s, "E-02", Pilar.AMBIENTAL, "MWh", Agregacao.SOMA);
        indicador(s, "S-02", Pilar.SOCIAL, "%", Agregacao.MEDIA);
        String csv = "﻿codigo;periodo;valor;observacao\n"
                + "# comentário\n"
                + "E-02;2026-09;2.051,4;Fatura\n"
                + "S-02,2026-09,27.5,RH\n"
                + "\n"
                + "S-02;2026-09;28;duplicada\n"
                + "X-01;2026-09;1;inexistente\n";
        ImportadorCsv fonte = new ImportadorCsv(csv, "teste.csv");
        verificarIgual(4, fonte.coletar().size());
        ServicoColeta.ResumoColeta r = s.getColeta().coletar(fonte);
        verificarIgual(2, r.getAceitas());
        verificarIgual(2, r.getRejeitadas());
        verificarIgual(2, r.getMensagens().size());
    }

    static void simulador() {
        SimuladorSensores sim = new SimuladorSensores(RELOGIO, 1).adicionarMedidor("E-02", 3000);
        List<LeituraBruta> l = sim.coletar();
        verificarIgual(1, l.size());
        verificarIgual("2026-11", l.get(0).periodo());
        double v = Double.parseDouble(l.get(0).valor().replace(',', '.'));
        verificar(v >= 85 && v <= 115, "leitura diária fora da faixa: " + v);
        verificar(l.get(0).valor().contains(","), "o simulador deve usar vírgula decimal");
    }

    static void regressao() {
        RegressaoLinear.Ajuste a = RegressaoLinear.ajustar(new double[]{0, 1, 2, 3}, new double[]{10, 8, 6, 4});
        verificarProximo(-2, a.inclinacao());
        verificarProximo(10, a.intercepto());
        verificarProximo(1, a.r2());
        verificarProximo(0, a.prever(5));
        verificarExcecao(IllegalArgumentException.class, () -> RegressaoLinear.ajustar(new double[]{1}, new double[]{1}));
    }

    static void serieConsolidacao() {
        SistemaEsg s = novoSistema();
        Indicador ind = indicador(s, "E-02", Pilar.AMBIENTAL, "MWh", Agregacao.SOMA);
        s.getColeta().registrar(new LeituraBruta("E-02", "2026-10", "70", OrigemDado.SENSOR, ""));
        s.getColeta().registrar(new LeituraBruta("E-02", "2026-10", "65", OrigemDado.SENSOR, ""));
        lancar(s, "E-02", "2026-10", "2000");
        s.getColeta().registrar(new LeituraBruta("E-02", "2026-11", "70", OrigemDado.SENSOR, ""));
        s.getColeta().registrar(new LeituraBruta("E-02", "2026-11", "30", OrigemDado.SENSOR, ""));
        SerieTemporal serie = s.getAnalise().serieDe(ind);
        verificarProximo(2000, serie.getValores().get(YearMonth.of(2026, 10)));
        verificarProximo(100, serie.getValores().get(YearMonth.of(2026, 11)));
        verificar(serie.isParcial(YearMonth.of(2026, 11)), "novembro deveria ser parcial");
        verificar(!serie.fechados().containsKey(YearMonth.of(2026, 11)), "parcial não entra nos cálculos");
    }

    static ResultadoMeta cenario(String tipo, double base, double alvo, YearMonth prazo, double... valores) {
        SistemaEsg s = novoSistema();
        Indicador ind = indicador(s, "T-01", Pilar.AMBIENTAL, "u", Agregacao.MEDIA);
        s.getMetas().salvar(Meta.criar(tipo, ind.getId(), "Meta de teste", base, YearMonth.of(2025, 12), alvo,
                prazo, 1, "Ação", ""));
        serie(s, "T-01", YearMonth.of(2026, 10).minusMonths(valores.length - 1L), valores);
        return avaliarUnica(s);
    }

    static void statusAtingida() {
        ResultadoMeta r = cenario("REDUCAO", 100, 80, YearMonth.of(2028, 12), 90, 85, 79);
        verificarIgual(StatusMeta.ATINGIDA, r.status());
    }

    static void statusNoCaminho() {
        ResultadoMeta r = cenario("REDUCAO", 100, 70, YearMonth.of(2027, 12), 96, 94, 92, 90);
        verificarIgual(StatusMeta.NO_CAMINHO, r.status());
        verificarIgual("MELHORANDO", r.tendencia().name());
    }

    static void statusCritica() {
        ResultadoMeta r = cenario("REDUCAO", 100, 50, YearMonth.of(2030, 12), 100, 102, 104, 106);
        verificarIgual(StatusMeta.CRITICA, r.status());
    }

    static void statusRisco() {
        ResultadoMeta r = cenario("AUMENTO", 10, 50, YearMonth.of(2027, 1), 11, 11.1, 11.2, 11.3);
        verificarIgual(StatusMeta.EM_RISCO, r.status());
    }

    static void statusSemDados() {
        ResultadoMeta r = cenario("AUMENTO", 10, 50, YearMonth.of(2027, 1));
        verificarIgual(StatusMeta.SEM_DADOS, r.status());
    }

    static void indiceEsg() {
        IndiceEsg i = IndiceEsg.calcular(List.of(
                new IndiceEsg.Item(Pilar.AMBIENTAL, 3, 100),
                new IndiceEsg.Item(Pilar.AMBIENTAL, 1, 20),
                new IndiceEsg.Item(Pilar.SOCIAL, 1, 50)),
                Map.of(Pilar.AMBIENTAL, 0.4, Pilar.SOCIAL, 0.3, Pilar.GOVERNANCA, 0.3));
        verificarProximo(80, i.porPilar().get(Pilar.AMBIENTAL));
        verificarProximo(50, i.porPilar().get(Pilar.SOCIAL));
        verificarProximo((80 * 0.4 + 50 * 0.3) / 0.7, i.geral());
        verificarIgual("Em evolução", i.classificacao());
    }

    static void alertaSbce() {
        SistemaEsg s = novoSistema();
        indicador(s, "E-01", Pilar.AMBIENTAL, "tCO₂e", Agregacao.SOMA);
        double[] meses = new double[12];
        java.util.Arrays.fill(meses, 900);
        serie(s, "E-01", YearMonth.of(2025, 11), meses);
        var alertas = s.getAnalise().alertas(List.of(), s.getColeta().verificarIntegridade());
        verificar(alertas.stream().anyMatch(a -> a.titulo().contains("10 mil")), "deveria alertar o SBCE");
    }

    static void dadosExemplo() {
        SistemaEsg s = new SistemaEsg(new Configuracao(), RELOGIO);
        s.prepararDados();
        verificarIgual(11L, s.getIndicadores().contar());
        verificarIgual(11L, s.getMetas().contar());
        verificar(s.getColeta().verificarIntegridade().integra(), "carga inicial deveria ser íntegra");
        long suspeitas = s.getMedicoes().listarTodos().stream()
                .filter(m -> m.getStatus() == StatusMedicao.SUSPEITA).count();
        verificarIgual(1L, suspeitas);
        var status = s.getAnalise().avaliarMetas().stream().map(ResultadoMeta::status).distinct().toList();
        for (StatusMeta esperado : List.of(StatusMeta.ATINGIDA, StatusMeta.NO_CAMINHO, StatusMeta.ATENCAO,
                StatusMeta.EM_RISCO, StatusMeta.CRITICA)) {
            verificar(status.contains(esperado), "a demonstração deveria ter uma meta " + esperado);
        }
    }

    static void api() throws Exception {
        SistemaEsg s = new SistemaEsg(new Configuracao(), RELOGIO);
        s.prepararDados();
        ServidorWeb servidor = new ServidorWeb(java.nio.file.Path.of("web"));
        new ApiEsg(s).registrar(servidor);
        int porta = servidor.iniciar(0);
        HttpClient cliente = HttpClient.newHttpClient();
        String base = "http://localhost:" + porta;
        try {
            HttpResponse<String> r = get(cliente, base + "/api/painel");
            verificarIgual(200, r.statusCode());
            verificar(r.headers().firstValue("Content-Type").orElse("").contains("UTF-8"), "charset ausente");
            verificar(Json.lerObjeto(r.body()).containsKey("indice"), "painel sem índice");

            HttpResponse<String> criada = post(cliente, base + "/api/medicoes",
                    "{\"codigo\":\"S-03\",\"periodo\":\"2026-11\",\"valor\":2.375}");
            verificarIgual(201, criada.statusCode());
            verificarProximo(2.375, (Double) Json.lerObjeto(criada.body()).get("valor"));
            verificarIgual(422, post(cliente, base + "/api/medicoes",
                    "{\"codigo\":\"S-03\",\"periodo\":\"2026-11\",\"valor\":\"2,5\"}").statusCode());
            verificarIgual(400, post(cliente, base + "/api/medicoes", "{codigo:").statusCode());
            verificarIgual(404, post(cliente, base + "/api/medicoes",
                    "{\"codigo\":\"Z-9\",\"periodo\":\"2026-10\",\"valor\":\"1\"}").statusCode());
            verificarIgual(405, get(cliente, base + "/api/medicoes").statusCode());
            verificarIgual(404, get(cliente, base + "/api/nada").statusCode());
            verificarIgual(404, get(cliente, base + "/api/indicadores/999").statusCode());
            verificarIgual(400, get(cliente, base + "/api/indicadores/abc").statusCode());
            verificarIgual(200, get(cliente, base + "/api/indicadores/1").statusCode());
            verificarIgual(200, get(cliente, base + "/").statusCode());
            verificarIgual(404, get(cliente, base + "/../metaesg.properties").statusCode());

            HttpResponse<String> csv = post(cliente, base + "/api/importacoes/csv?nome=t.csv",
                    "G-02;2026-11;33,1;teste\nG-02;2027-01;40;futuro\n");
            Map<String, Object> resumo = Json.lerObjeto(csv.body());
            verificarProximo(1, (Double) resumo.get("aceitas"));
            verificarProximo(1, (Double) resumo.get("rejeitadas"));

            verificarIgual(201, post(cliente, base + "/api/metas", "{\"codigo\":\"E-02\",\"tipo\":\"REDUCAO\","
                    + "\"descricao\":\"Nova meta\",\"valorBase\":\"2400\",\"periodoBase\":\"2024-12\","
                    + "\"valorAlvo\":\"2000\",\"prazo\":\"2029-12\"}").statusCode());
            verificarIgual(422, post(cliente, base + "/api/metas", "{\"codigo\":\"E-02\",\"tipo\":\"REDUCAO\","
                    + "\"descricao\":\"Alvo maior que base\",\"valorBase\":\"10\",\"periodoBase\":\"2024-12\","
                    + "\"valorAlvo\":\"20\",\"prazo\":\"2029-12\"}").statusCode());

            verificarIgual(200, post(cliente, base + "/api/coletas/sensores", "").statusCode());
            verificar(get(cliente, base + "/api/exportacao/medicoes.csv").body().contains("id;codigo;periodo"),
                    "exportação CSV sem cabeçalho");
            verificar(Json.lerObjeto(get(cliente, base + "/api/integridade").body()).get("integra") == Boolean.TRUE,
                    "integridade deveria continuar válida após as operações");
        } finally {
            servidor.parar();
        }
    }

    static void apiCadastro() throws Exception {
        SistemaEsg s = new SistemaEsg(new Configuracao(), RELOGIO);
        s.prepararDados();
        ServidorWeb servidor = new ServidorWeb(java.nio.file.Path.of("web"));
        new ApiEsg(s).registrar(servidor);
        int porta = servidor.iniciar(0);
        HttpClient cliente = HttpClient.newHttpClient();
        String base = "http://localhost:" + porta;
        try {
            String indicador = "{\"codigo\":\"s-04\",\"nome\":\"Rotatividade de colaboradores\","
                    + "\"pilar\":\"S\",\"unidade\":\"%\",\"agregacao\":\"MEDIA\"}";
            HttpResponse<String> criado = post(cliente, base + "/api/indicadores", indicador);
            verificarIgual(201, criado.statusCode());
            verificarIgual("S-04", Json.lerObjeto(criado.body()).get("codigo"));
            verificarIgual(422, post(cliente, base + "/api/indicadores", indicador).statusCode());
            verificarIgual(422, post(cliente, base + "/api/indicadores", "{\"codigo\":\"E-09\",\"nome\":\"X\","
                    + "\"pilar\":\"G\",\"unidade\":\"%\"}").statusCode());
            verificarIgual(422, post(cliente, base + "/api/indicadores", "{\"codigo\":\"G-09\",\"nome\":\"X\","
                    + "\"pilar\":\"G\",\"unidade\":\"%\",\"agregacao\":\"MAXIMO\"}").statusCode());

            verificarIgual(201, post(cliente, base + "/api/metas", "{\"codigo\":\"S-04\",\"tipo\":\"REDUCAO\","
                    + "\"descricao\":\"Reduzir a rotatividade\",\"valorBase\":\"3,2\",\"periodoBase\":\"2026-06\","
                    + "\"valorAlvo\":\"2\",\"prazo\":\"2027-12\",\"peso\":\"2\"}").statusCode());
            for (String mes : new String[] {"2026-07", "2026-08", "2026-09", "2026-10"}) {
                verificarIgual(201, post(cliente, base + "/api/medicoes",
                        "{\"codigo\":\"S-04\",\"periodo\":\"" + mes + "\",\"valor\":\"3\"}").statusCode());
            }
            boolean avaliada = get(cliente, base + "/api/metas").body().contains("Reduzir a rotatividade");
            verificar(avaliada, "a meta nova deveria aparecer no diagnóstico");
        } finally {
            servidor.parar();
        }
    }

    private static HttpResponse<String> get(HttpClient c, String url) throws Exception {
        return c.send(HttpRequest.newBuilder(URI.create(url)).GET().build(), HttpResponse.BodyHandlers.ofString());
    }

    private static HttpResponse<String> post(HttpClient c, String url, String corpo) throws Exception {
        return c.send(HttpRequest.newBuilder(URI.create(url)).POST(HttpRequest.BodyPublishers.ofString(corpo))
                .header("Content-Type", "application/json").build(), HttpResponse.BodyHandlers.ofString());
    }
}
