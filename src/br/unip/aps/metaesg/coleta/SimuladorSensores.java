package br.unip.aps.metaesg.coleta;

import br.unip.aps.metaesg.modelo.OrigemDado;

import java.time.Clock;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

public class SimuladorSensores implements FonteDeDados {
    private final Map<String, Double> consumoMensalTipico = new LinkedHashMap<>();
    private final Clock relogio;
    private final Random aleatorio;

    public SimuladorSensores(Clock relogio, long semente) {
        this.relogio = relogio;
        this.aleatorio = new Random(semente);
    }

    public SimuladorSensores adicionarMedidor(String codigoIndicador, double valorMensal) {
        consumoMensalTipico.put(codigoIndicador, valorMensal);
        return this;
    }

    @Override
    public String nome() {
        return "Medidores IoT (simulados)";
    }

    @Override
    public List<LeituraBruta> coletar() {
        String periodo = YearMonth.now(relogio).toString();
        List<LeituraBruta> leituras = new ArrayList<>();
        for (Map.Entry<String, Double> medidor : consumoMensalTipico.entrySet()) {
            double diario = medidor.getValue() / 30.0;
            double variacao = 0.85 + aleatorio.nextDouble() * 0.30;
            String valor = String.format(Locale.ROOT, "%.3f", diario * variacao).replace('.', ',');
            leituras.add(new LeituraBruta(medidor.getKey(), periodo, valor, OrigemDado.SENSOR,
                    "Leitura automática diária"));
        }
        return leituras;
    }
}
