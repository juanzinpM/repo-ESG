package br.unip.aps.metaesg.config;

import br.unip.aps.metaesg.coleta.LeituraBruta;
import br.unip.aps.metaesg.coleta.ServicoColeta;
import br.unip.aps.metaesg.modelo.Agregacao;
import br.unip.aps.metaesg.modelo.Indicador;
import br.unip.aps.metaesg.modelo.Meta;
import br.unip.aps.metaesg.modelo.OrigemDado;
import br.unip.aps.metaesg.modelo.Pilar;
import br.unip.aps.metaesg.repositorio.IndicadorRepositorio;
import br.unip.aps.metaesg.repositorio.MetaRepositorio;

import java.time.YearMonth;
import java.util.Locale;
import java.util.Random;
import java.util.function.IntToDoubleFunction;

public final class DadosExemplo {
    static final YearMonth INICIO = YearMonth.of(2024, 1);

    static final YearMonth BASE = YearMonth.of(2024, 12);

    private DadosExemplo() {
    }

    public static void carregar(IndicadorRepositorio indicadores, MetaRepositorio metas,
                                ServicoColeta coleta, YearMonth mesAtual) {
        Random r = new Random(42);
        YearMonth fim = mesAtual.minusMonths(1);

        Indicador e01 = indicadores.salvar(new Indicador("E-01", "Emissões de GEE (escopos 1 e 2)",
                Pilar.AMBIENTAL, "tCO₂e", Agregacao.SOMA, "GHG Protocol; GRI 305-1/305-2; ODS 13",
                "Emissões diretas (caldeiras, frota) e indiretas da energia comprada."));
        metas.salvar(Meta.criar("REDUCAO", e01.getId(), "Reduzir 43% das emissões mensais até 2030",
                1150, BASE, 650, YearMonth.of(2030, 12), 3,
                "Substituir as caldeiras a óleo por biomassa e eletrificar a frota de entregas urbanas.",
                "NDC brasileira 2035 (−59% a −67% vs. 2005); ODS 13"));
        historico(coleta, "E-01", fim, r, 0.025, t -> t < 12 ? 1180 : 1150 - 5.0 * (t - 12));

        Indicador e02 = indicadores.salvar(new Indicador("E-02", "Consumo de energia elétrica",
                Pilar.AMBIENTAL, "MWh", Agregacao.SOMA, "GRI 302-1; ODS 7",
                "Energia elétrica consumida nas duas plantas industriais."));
        metas.salvar(Meta.criar("REDUCAO", e02.getId(), "Reduzir 15% do consumo de energia até 2027",
                2400, BASE, 2040, YearMonth.of(2027, 12), 2,
                "Ampliar a troca de motores por modelos de alto rendimento e a automação da iluminação.",
                "ODS 7.3 (eficiência energética)"));
        historico(coleta, "E-02", fim, r, 0.02, t -> t < 12 ? 2420 : 2400 - 15.0 * (t - 12));

        Indicador e03 = indicadores.salvar(new Indicador("E-03", "Energia de fontes renováveis",
                Pilar.AMBIENTAL, "%", Agregacao.MEDIA, "GRI 302-1; ODS 7.2",
                "Participação de fontes renováveis certificadas no consumo de energia elétrica."));
        metas.salvar(Meta.criar("AUMENTO", e03.getId(), "Chegar a 75% de energia renovável até 2028",
                38, BASE, 75, YearMonth.of(2028, 12), 2,
                "Contratar energia incentivada no mercado livre e instalar geração solar nas coberturas.",
                "ODS 7.2; Missão Belém 1,5 °C (COP30)"));
        historico(coleta, "E-03", fim, r, 0.015,
                t -> t < 18 ? 38 + 0.2 * Math.max(0, t - 12) : Math.min(100, 58 + 0.7 * (t - 18)));

        Indicador e04 = indicadores.salvar(new Indicador("E-04", "Intensidade de uso de água",
                Pilar.AMBIENTAL, "m³/t", Agregacao.MEDIA, "GRI 303-5; ODS 6.4",
                "Metros cúbicos de água captada por tonelada de produto acabado."));
        metas.salvar(Meta.criar("REDUCAO", e04.getId(), "Reduzir a intensidade hídrica para 2,9 m³/t até 2028",
                3.8, BASE, 2.9, YearMonth.of(2028, 12), 2,
                "Instalar reúso da água de lavagem (CIP) e medição setorizada para localizar perdas.",
                "ODS 6.4 (eficiência no uso da água)"));
        historico(coleta, "E-04", fim, r, 0.015, t -> t < 12 ? 3.8 : 3.8 + 0.02 * (t - 12));

        Indicador e05 = indicadores.salvar(new Indicador("E-05", "Resíduos destinados a aterro",
                Pilar.AMBIENTAL, "%", Agregacao.MEDIA, "GRI 306-5; ODS 12.5",
                "Percentual dos resíduos sólidos gerados que vai para aterro sanitário."));
        metas.salvar(Meta.criar("REDUCAO", e05.getId(), "Reduzir para 5% os resíduos em aterro até 2027",
                28, BASE, 5, YearMonth.of(2027, 12), 1,
                "Ampliar a compostagem de orgânicos e os contratos com cooperativas de reciclagem.",
                "ODS 12.5; Política Nacional de Resíduos Sólidos"));
        historico(coleta, "E-05", fim, r, 0.03, t -> t < 12 ? 29 : Math.max(2, 28 - 0.85 * (t - 12)));

        Indicador s01 = indicadores.salvar(new Indicador("S-01", "Taxa de frequência de acidentes",
                Pilar.SOCIAL, "acid./milhão h", Agregacao.MEDIA, "GRI 403-9; NR-4",
                "Acidentes com afastamento por milhão de horas trabalhadas."));
        metas.salvar(Meta.criar("LIMITE", s01.getId(), "Manter a taxa de frequência em até 2,0",
                3.4, BASE, 2.0, YearMonth.of(2026, 12), 3,
                "Reforçar o diálogo diário de segurança e a investigação de quase-acidentes.",
                "ODS 8.8 (trabalho seguro)"));
        historico(coleta, "S-01", fim, r, 0.12, t -> t < 12 ? 3.4 - 0.05 * t : 2.0 - 0.01 * (t - 12));

        Indicador s02 = indicadores.salvar(new Indicador("S-02", "Mulheres em cargos de liderança",
                Pilar.SOCIAL, "%", Agregacao.MEDIA, "GRI 405-1; ODS 5.5",
                "Participação feminina em cargos de coordenação, gerência e diretoria."));
        metas.salvar(Meta.criar("AUMENTO", s02.getId(), "Ter 40% de mulheres na liderança até 2030",
                24, BASE, 40, YearMonth.of(2030, 12), 2,
                "Adotar listas finais de seleção com ao menos uma candidata e mentoria para gestoras.",
                "ODS 5.5; IDIVERSA B3"));
        historico(coleta, "S-02", fim, r, 0.01, t -> t < 12 ? 24 : 24 + 0.14 * (t - 12));

        Indicador s03 = indicadores.salvar(new Indicador("S-03", "Horas de treinamento por colaborador",
                Pilar.SOCIAL, "h/mês", Agregacao.MEDIA, "GRI 404-1; ODS 4.4",
                "Média mensal de horas de capacitação por colaborador."));
        metas.salvar(Meta.criar("AUMENTO", s03.getId(), "Chegar a 2,5 h/mês de treinamento até 2027",
                1.2, BASE, 2.5, YearMonth.of(2027, 12), 1,
                "Expandir a trilha on-line e reconhecer gestores com equipes capacitadas.",
                "ODS 4.4"));
        historico(coleta, "S-03", fim, r, 0.04, t -> t < 12 ? 1.2 : 1.2 + 0.05 * (t - 12));

        Indicador g01 = indicadores.salvar(new Indicador("G-01", "Treinamento em ética e anticorrupção",
                Pilar.GOVERNANCA, "%", Agregacao.MEDIA, "GRI 205-2; Lei 12.846/2013",
                "Percentual de colaboradores com o treinamento anual de integridade concluído."));
        metas.salvar(Meta.criar("AUMENTO", g01.getId(), "Treinar 100% dos colaboradores até dez/2026",
                55, BASE, 100, YearMonth.of(2026, 12), 2,
                "Tornar o curso pré-requisito para a avaliação de desempenho.",
                "ODS 16.5; Programa de Integridade"));
        historico(coleta, "G-01", fim, r, 0.01, t -> t < 12 ? 55 : Math.min(98.5, 55 + 2.0 * (t - 12)));

        Indicador g02 = indicadores.salvar(new Indicador("G-02", "Fornecedores críticos avaliados em ESG",
                Pilar.GOVERNANCA, "%", Agregacao.MEDIA, "GRI 308-1/414-1",
                "Percentual dos fornecedores críticos com avaliação socioambiental vigente."));
        metas.salvar(Meta.criar("AUMENTO", g02.getId(), "Avaliar 80% dos fornecedores críticos até 2027",
                15, BASE, 80, YearMonth.of(2027, 12), 2,
                "Incluir a avaliação ESG como cláusula de renovação contratual.",
                "ODS 12.6; ABNT PR 2030"));
        historico(coleta, "G-02", fim, r, 0.02, t -> t < 12 ? 15 : 15 + 0.8 * (t - 12));

        Indicador g03 = indicadores.salvar(new Indicador("G-03", "Denúncias do canal de ética no prazo",
                Pilar.GOVERNANCA, "%", Agregacao.MEDIA, "GRI 2-26; ISO 37002",
                "Percentual das denúncias concluídas em até 60 dias."));
        metas.salvar(Meta.criar("AUMENTO", g03.getId(), "Concluir 95% das denúncias em até 60 dias até 2027",
                70, BASE, 95, YearMonth.of(2027, 6), 1,
                "Reforçar o comitê de ética e terceirizar a triagem inicial das denúncias.",
                "ODS 16.6; ISO 37002"));
        historico(coleta, "G-03", fim, r, 0.015, t -> t < 12 ? 70 : 70 + 0.75 * (t - 12));

        YearMonth mesErro = fim.plusMonths(1);
        coleta.registrar(new LeituraBruta("E-04", mesErro.toString(), "40,2", OrigemDado.MANUAL,
                "Lançamento da planta 2"));
    }

    private static void historico(ServicoColeta coleta, String codigo, YearMonth fim, Random r,
                                  double ruido, IntToDoubleFunction funcao) {
        int t = 0;
        for (YearMonth mes = INICIO; !mes.isAfter(fim); mes = mes.plusMonths(1), t++) {
            double valor = funcao.applyAsDouble(t) * (1 + (r.nextDouble() * 2 - 1) * ruido);
            valor = Math.max(0, valor);

            String texto = String.format(Locale.ROOT, "%.3f", valor).replace('.', ',');
            coleta.registrar(new LeituraBruta(codigo, mes.toString(), texto, OrigemDado.CSV,
                    "Carga inicial (dados fictícios)"));
        }
    }
}
