package br.unip.aps.metaesg;

import br.unip.aps.metaesg.coleta.ColetorAgendado;
import br.unip.aps.metaesg.config.Configuracao;
import br.unip.aps.metaesg.web.ServidorWeb;
import br.unip.aps.metaesg.web.api.ApiEsg;

import java.nio.file.Path;
import java.time.Clock;
import java.util.logging.Logger;

public final class App {
    private static final Logger LOG = Logger.getLogger(App.class.getName());

    private App() {
    }

    public static void main(String[] args) throws Exception {
        System.setProperty("java.util.logging.SimpleFormatter.format", "%1$tT %4$s %5$s%6$s%n");

        Path arquivoConfig = Path.of(args.length > 0 ? args[0] : "metaesg.properties");
        Configuracao config = Configuracao.carregar(arquivoConfig);

        SistemaEsg sistema = new SistemaEsg(config, Clock.systemDefaultZone());
        sistema.prepararDados();

        ServidorWeb servidor = new ServidorWeb(config.pastaWeb());
        new ApiEsg(sistema).registrar(servidor);
        int porta = servidor.iniciar(config.porta());

        ColetorAgendado coletor = new ColetorAgendado();
        if (config.simuladorAtivo()) {
            coletor.iniciar(sistema.getColeta(), sistema.getSimulador(), config.intervaloColetaSegundos());
        }

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            coletor.close();
            servidor.parar();
        }));

        LOG.info("MetaESG em execução: http://localhost:" + porta
                + "  (persistência: " + config.persistencia() + ")");
    }
}
