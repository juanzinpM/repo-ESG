package br.unip.aps.metaesg.coleta;

import br.unip.aps.metaesg.coleta.validacao.ContextoValidacao;
import br.unip.aps.metaesg.coleta.validacao.RegraValidacao;
import br.unip.aps.metaesg.coleta.validacao.Veredito;
import br.unip.aps.metaesg.excecao.NaoEncontradoException;
import br.unip.aps.metaesg.excecao.RegraNegocioException;
import br.unip.aps.metaesg.modelo.Indicador;
import br.unip.aps.metaesg.modelo.Medicao;
import br.unip.aps.metaesg.modelo.StatusMedicao;
import br.unip.aps.metaesg.repositorio.IndicadorRepositorio;
import br.unip.aps.metaesg.repositorio.MedicaoRepositorio;
import br.unip.aps.metaesg.util.Jsonavel;

import java.time.Clock;
import java.time.Instant;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

public class ServicoColeta {
    private static final Logger LOG = Logger.getLogger(ServicoColeta.class.getName());

    private final IndicadorRepositorio indicadores;
    private final MedicaoRepositorio medicoes;
    private final List<RegraValidacao> regras;
    private final Clock relogio;

    public ServicoColeta(IndicadorRepositorio indicadores, MedicaoRepositorio medicoes,
                         List<RegraValidacao> regras, Clock relogio) {
        this.indicadores = indicadores;
        this.medicoes = medicoes;
        this.regras = List.copyOf(regras);
        this.relogio = relogio;
    }

    public synchronized Medicao registrar(LeituraBruta leitura) {
        Indicador indicador = indicadores.buscarPorCodigo(leitura.codigoIndicador())
                .orElseThrow(() -> new NaoEncontradoException(
                        "Indicador '" + leitura.codigoIndicador() + "' não cadastrado."));
        Medicao medicao = new Medicao(indicador.getId(), converterPeriodo(leitura.periodo()),
                converterValor(leitura.valor()), leitura.origem(), leitura.observacao());

        ContextoValidacao contexto = new ContextoValidacao(indicador,
                medicoes.listarPorIndicador(indicador.getId()), relogio);
        for (RegraValidacao regra : regras) {
            Veredito v = regra.avaliar(medicao, contexto);
            if (v.getTipo() == Veredito.Tipo.REJEITADA) {
                throw new RegraNegocioException(v.getMensagem());
            }
            if (v.getTipo() == Veredito.Tipo.SUSPEITA) {
                medicao.setStatus(StatusMedicao.SUSPEITA);
                medicao.setMotivoStatus(v.getMensagem());
            }
        }

        String hashAnterior = medicoes.buscarUltima().map(Medicao::getHash).orElse(CadeiaIntegridade.GENESE);
        medicao.setRegistradoEm(Instant.now(relogio));
        medicoes.salvar(medicao);
        medicao.setHashAnterior(hashAnterior);
        medicao.setHash(CadeiaIntegridade.calcular(medicao, hashAnterior));
        medicoes.atualizar(medicao);

        if (medicao.getStatus() == StatusMedicao.SUSPEITA) {
            LOG.warning(() -> "Medição suspeita registrada: " + indicador.getCodigo() + " "
                    + medicao.getPeriodo() + " = " + medicao.getValor());
        }
        return medicao;
    }

    public ResumoColeta coletar(FonteDeDados fonte) {
        ResumoColeta resumo = new ResumoColeta(fonte.nome());
        int linha = 0;
        for (LeituraBruta leitura : fonte.coletar()) {
            linha++;
            try {
                Medicao m = registrar(leitura);
                if (m.getStatus() == StatusMedicao.SUSPEITA) {
                    resumo.suspeitas++;
                    resumo.mensagens.add("Item " + linha + " (" + leitura.codigoIndicador() + "): suspeita - "
                            + m.getMotivoStatus());
                } else {
                    resumo.aceitas++;
                }
            } catch (RegraNegocioException | NaoEncontradoException e) {
                resumo.rejeitadas++;
                resumo.mensagens.add("Item " + linha + " (" + leitura.codigoIndicador() + "): " + e.getMessage());
            }
        }
        return resumo;
    }

    public synchronized Medicao confirmar(long medicaoId, String justificativa) {
        Medicao m = medicoes.buscarPorId(medicaoId)
                .orElseThrow(() -> new NaoEncontradoException("Medição " + medicaoId + " não encontrada."));
        if (m.getStatus() != StatusMedicao.SUSPEITA) {
            throw new RegraNegocioException("Apenas medições suspeitas podem ser confirmadas.");
        }
        if (justificativa == null || justificativa.isBlank()) {
            throw new RegraNegocioException("Informe a justificativa da confirmação.");
        }
        m.setStatus(StatusMedicao.CONFIRMADA);
        m.setMotivoStatus("Confirmada: " + justificativa.trim());
        medicoes.atualizar(m);
        return m;
    }

    public CadeiaIntegridade.Resultado verificarIntegridade() {
        return CadeiaIntegridade.verificar(medicoes.listarTodos());
    }

    private static YearMonth converterPeriodo(String texto) {
        try {
            return YearMonth.parse(texto == null ? "" : texto.trim());
        } catch (DateTimeParseException e) {
            throw new RegraNegocioException("Período inválido: '" + texto + "'. Use o formato AAAA-MM.");
        }
    }

    static double converterValor(String texto) {
        if (texto == null || texto.isBlank()) {
            throw new RegraNegocioException("O valor é obrigatório.");
        }
        String t = texto.trim();
        if (t.contains(",")) {
            t = t.replace(".", "").replace(",", ".");
        } else if (t.matches("-?\\d{1,3}(\\.\\d{3})+")) {
            t = t.replace(".", "");
        }
        try {
            return Double.parseDouble(t);
        } catch (NumberFormatException e) {
            throw new RegraNegocioException("Valor inválido: '" + texto + "'.");
        }
    }

    public static class ResumoColeta implements Jsonavel {
        private final String fonte;
        int aceitas;
        int suspeitas;
        int rejeitadas;
        final List<String> mensagens = new ArrayList<>();

        ResumoColeta(String fonte) {
            this.fonte = fonte;
        }

        public int getAceitas() {
            return aceitas;
        }

        public int getSuspeitas() {
            return suspeitas;
        }

        public int getRejeitadas() {
            return rejeitadas;
        }

        public List<String> getMensagens() {
            return List.copyOf(mensagens);
        }

        @Override
        public Map<String, Object> paraMapa() {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("fonte", fonte);
            m.put("aceitas", aceitas);
            m.put("suspeitas", suspeitas);
            m.put("rejeitadas", rejeitadas);
            m.put("mensagens", mensagens);
            return m;
        }
    }
}
