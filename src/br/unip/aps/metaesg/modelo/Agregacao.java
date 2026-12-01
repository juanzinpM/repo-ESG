package br.unip.aps.metaesg.modelo;

import java.util.List;

public enum Agregacao {
    SOMA {
        @Override
        public double aplicar(List<Double> valores) {
            return valores.stream().mapToDouble(Double::doubleValue).sum();
        }
    },
    MEDIA {
        @Override
        public double aplicar(List<Double> valores) {
            return valores.stream().mapToDouble(Double::doubleValue).average().orElse(Double.NaN);
        }
    };

    public abstract double aplicar(List<Double> valores);
}
