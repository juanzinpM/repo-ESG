package br.unip.aps.metaesg.analise;

import br.unip.aps.metaesg.modelo.Pilar;
import br.unip.aps.metaesg.util.Jsonavel;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public record IndiceEsg(double geral, Map<Pilar, Double> porPilar, String classificacao, int metas)
        implements Jsonavel {
    public record Item(Pilar pilar, int peso, double progresso) {
    }

    public static IndiceEsg calcular(List<Item> itens, Map<Pilar, Double> pesosPilar) {
        Map<Pilar, Double> soma = new EnumMap<>(Pilar.class);
        Map<Pilar, Integer> pesos = new EnumMap<>(Pilar.class);
        for (Item i : itens) {
            soma.merge(i.pilar(), i.progresso() * i.peso(), Double::sum);
            pesos.merge(i.pilar(), i.peso(), Integer::sum);
        }
        Map<Pilar, Double> porPilar = new EnumMap<>(Pilar.class);
        double numerador = 0;
        double denominador = 0;
        for (Pilar p : Pilar.values()) {
            if (pesos.containsKey(p)) {
                double indice = soma.get(p) / pesos.get(p);
                porPilar.put(p, indice);
                double peso = pesosPilar.getOrDefault(p, p.getPesoPadrao());
                numerador += indice * peso;
                denominador += peso;
            }
        }
        double geral = denominador == 0 ? Double.NaN : numerador / denominador;
        return new IndiceEsg(geral, porPilar, classificar(geral), itens.size());
    }

    static String classificar(double indice) {
        if (Double.isNaN(indice)) {
            return "Sem dados";
        }
        if (indice >= 80) {
            return "Avançado";
        }
        if (indice >= 60) {
            return "Em evolução";
        }
        if (indice >= 40) {
            return "Inicial";
        }
        return "Crítico";
    }

    @Override
    public Map<String, Object> paraMapa() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("geral", geral);
        m.put("classificacao", classificacao);
        Map<String, Object> pilares = new LinkedHashMap<>();
        porPilar.forEach((p, v) -> pilares.put(p.name(), v));
        m.put("porPilar", pilares);
        m.put("metasConsideradas", metas);
        return m;
    }
}
