package br.unip.aps.metaesg;

import br.unip.aps.metaesg.analise.ServicoAnalise;
import br.unip.aps.metaesg.coleta.ServicoColeta;
import br.unip.aps.metaesg.coleta.SimuladorSensores;
import br.unip.aps.metaesg.coleta.validacao.Regras;
import br.unip.aps.metaesg.config.Configuracao;
import br.unip.aps.metaesg.config.DadosExemplo;
import br.unip.aps.metaesg.repositorio.IndicadorRepositorio;
import br.unip.aps.metaesg.repositorio.MedicaoRepositorio;
import br.unip.aps.metaesg.repositorio.MetaRepositorio;
import br.unip.aps.metaesg.repositorio.jdbc.ConexaoBanco;
import br.unip.aps.metaesg.repositorio.jdbc.IndicadorRepositorioJdbc;
import br.unip.aps.metaesg.repositorio.jdbc.MedicaoRepositorioJdbc;
import br.unip.aps.metaesg.repositorio.jdbc.MetaRepositorioJdbc;
import br.unip.aps.metaesg.repositorio.memoria.IndicadorRepositorioMemoria;
import br.unip.aps.metaesg.repositorio.memoria.MedicaoRepositorioMemoria;
import br.unip.aps.metaesg.repositorio.memoria.MetaRepositorioMemoria;

import java.nio.file.Path;
import java.time.Clock;
import java.time.YearMonth;

public class SistemaEsg {
    private final Configuracao config;
    private final Clock relogio;
    private final IndicadorRepositorio indicadores;
    private final MetaRepositorio metas;
    private final MedicaoRepositorio medicoes;
    private final ServicoColeta coleta;
    private final ServicoAnalise analise;
    private final SimuladorSensores simulador;

    public SistemaEsg(Configuracao config, Clock relogio) {
        this.config = config;
        this.relogio = relogio;
        if ("postgres".equals(config.persistencia())) {
            ConexaoBanco banco = new ConexaoBanco(config.bancoUrl(), config.bancoUsuario(), config.bancoSenha());
            banco.criarTabelas(Path.of("banco", "schema.sql"));
            indicadores = new IndicadorRepositorioJdbc(banco);
            metas = new MetaRepositorioJdbc(banco);
            medicoes = new MedicaoRepositorioJdbc(banco);
        } else {
            indicadores = new IndicadorRepositorioMemoria();
            metas = new MetaRepositorioMemoria();
            medicoes = new MedicaoRepositorioMemoria();
        }
        coleta = new ServicoColeta(indicadores, medicoes, Regras.padrao(), relogio);
        analise = new ServicoAnalise(indicadores, metas, medicoes, relogio, config.pesosPilares(),
                config.codigoIndicadorEmissoes());

        simulador = new SimuladorSensores(relogio, 7)
                .adicionarMedidor("E-02", 2050)
                .adicionarMedidor("E-01", 1050);
    }

    public void prepararDados() {
        if (config.carregarDadosExemplo() && indicadores.contar() == 0) {
            DadosExemplo.carregar(indicadores, metas, coleta, YearMonth.now(relogio));
        }
    }

    public Configuracao getConfig() {
        return config;
    }

    public Clock getRelogio() {
        return relogio;
    }

    public IndicadorRepositorio getIndicadores() {
        return indicadores;
    }

    public MetaRepositorio getMetas() {
        return metas;
    }

    public MedicaoRepositorio getMedicoes() {
        return medicoes;
    }

    public ServicoColeta getColeta() {
        return coleta;
    }

    public ServicoAnalise getAnalise() {
        return analise;
    }

    public SimuladorSensores getSimulador() {
        return simulador;
    }
}
