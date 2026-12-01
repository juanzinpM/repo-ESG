package br.unip.aps.metaesg.modelo;

import java.time.Instant;
import java.time.YearMonth;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

public class Medicao extends Entidade {
    private long indicadorId;
    private YearMonth periodo;
    private double valor;
    private OrigemDado origem;
    private String observacao;
    private Instant registradoEm;
    private StatusMedicao status;
    private String motivoStatus;
    private String hashAnterior;
    private String hash;

    public Medicao() {
    }

    public Medicao(long indicadorId, YearMonth periodo, double valor, OrigemDado origem, String observacao) {
        this.indicadorId = indicadorId;
        this.periodo = Objects.requireNonNull(periodo, "período é obrigatório");
        this.valor = valor;
        this.origem = Objects.requireNonNull(origem, "origem é obrigatória");
        this.observacao = observacao == null ? "" : observacao.trim();
        this.status = StatusMedicao.VALIDA;
        this.motivoStatus = "";
    }

    public String conteudoParaHash() {
        return getId() + "|" + indicadorId + "|" + periodo + "|" + valor + "|" + origem
                + "|" + observacao + "|" + registradoEm;
    }

    public long getIndicadorId() {
        return indicadorId;
    }

    public void setIndicadorId(long indicadorId) {
        this.indicadorId = indicadorId;
    }

    public YearMonth getPeriodo() {
        return periodo;
    }

    public void setPeriodo(YearMonth periodo) {
        this.periodo = periodo;
    }

    public double getValor() {
        return valor;
    }

    public void setValor(double valor) {
        this.valor = valor;
    }

    public OrigemDado getOrigem() {
        return origem;
    }

    public void setOrigem(OrigemDado origem) {
        this.origem = origem;
    }

    public String getObservacao() {
        return observacao;
    }

    public void setObservacao(String observacao) {
        this.observacao = observacao;
    }

    public Instant getRegistradoEm() {
        return registradoEm;
    }

    public void setRegistradoEm(Instant registradoEm) {
        this.registradoEm = registradoEm;
    }

    public StatusMedicao getStatus() {
        return status;
    }

    public void setStatus(StatusMedicao status) {
        this.status = status;
    }

    public String getMotivoStatus() {
        return motivoStatus;
    }

    public void setMotivoStatus(String motivoStatus) {
        this.motivoStatus = motivoStatus == null ? "" : motivoStatus;
    }

    public String getHashAnterior() {
        return hashAnterior;
    }

    public void setHashAnterior(String hashAnterior) {
        this.hashAnterior = hashAnterior;
    }

    public String getHash() {
        return hash;
    }

    public void setHash(String hash) {
        this.hash = hash;
    }

    @Override
    public Map<String, Object> paraMapa() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", getId());
        m.put("indicadorId", indicadorId);
        m.put("periodo", periodo.toString());
        m.put("valor", valor);
        m.put("origem", origem);
        m.put("origemDescricao", origem.getDescricao());
        m.put("observacao", observacao);
        m.put("registradoEm", registradoEm == null ? null : registradoEm.toString());
        m.put("status", status);
        m.put("motivoStatus", motivoStatus);
        m.put("hash", hash);
        return m;
    }
}
