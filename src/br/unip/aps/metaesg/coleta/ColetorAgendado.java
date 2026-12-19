package br.unip.aps.metaesg.coleta;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

public class ColetorAgendado implements AutoCloseable {
    private static final Logger LOG = Logger.getLogger(ColetorAgendado.class.getName());

    private final ScheduledExecutorService agendador = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "coletor-automatico");
        t.setDaemon(true);
        return t;
    });

    public void iniciar(ServicoColeta servico, FonteDeDados fonte, long intervaloSegundos) {
        agendador.scheduleAtFixedRate(() -> {
            try {
                ServicoColeta.ResumoColeta r = servico.coletar(fonte);
                LOG.info(() -> fonte.nome() + ": " + r.getAceitas() + " leitura(s) registradas.");
            } catch (RuntimeException e) {
                LOG.log(Level.WARNING, "Falha na coleta automática", e);
            }
        }, intervaloSegundos, intervaloSegundos, TimeUnit.SECONDS);
    }

    @Override
    public void close() {
        agendador.shutdownNow();
    }
}
