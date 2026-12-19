package br.unip.aps.metaesg.coleta;

import br.unip.aps.metaesg.excecao.RegraNegocioException;
import br.unip.aps.metaesg.modelo.OrigemDado;

import java.util.ArrayList;
import java.util.List;

public class ImportadorCsv implements FonteDeDados {
    public static final int MAX_LINHAS = 5000;

    private final String conteudo;
    private final String nomeArquivo;

    public ImportadorCsv(String conteudo, String nomeArquivo) {
        this.conteudo = conteudo == null ? "" : conteudo;
        this.nomeArquivo = nomeArquivo == null || nomeArquivo.isBlank() ? "arquivo.csv" : nomeArquivo;
    }

    @Override
    public String nome() {
        return "Importação CSV (" + nomeArquivo + ")";
    }

    @Override
    public List<LeituraBruta> coletar() {
        List<LeituraBruta> leituras = new ArrayList<>();
        String[] linhas = conteudo.replace("﻿", "").split("\\r?\\n");
        if (linhas.length > MAX_LINHAS) {
            throw new RegraNegocioException("O arquivo tem mais de " + MAX_LINHAS + " linhas.");
        }
        for (String linha : linhas) {
            String l = linha.trim();
            if (l.isEmpty() || l.startsWith("#") || l.toLowerCase().startsWith("codigo")) {
                continue;
            }

            String separador = l.contains(";") ? ";" : ",";
            String[] c = l.split(separador, -1);
            String codigo = c.length > 0 ? c[0].trim() : "";
            String periodo = c.length > 1 ? c[1].trim() : "";
            String valor = c.length > 2 ? c[2].trim() : "";
            String obs = c.length > 3 ? c[3].trim() : "";
            leituras.add(new LeituraBruta(codigo, periodo, valor, OrigemDado.CSV, obs));
        }
        return leituras;
    }
}
