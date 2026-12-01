package br.unip.aps.metaesg.analise;

public final class RegressaoLinear {
    private RegressaoLinear() {
    }

    public static Ajuste ajustar(double[] x, double[] y) {
        if (x.length != y.length || x.length < 2) {
            throw new IllegalArgumentException("A regressão exige ao menos 2 pontos pareados.");
        }
        int n = x.length;
        double mx = 0;
        double my = 0;
        for (int i = 0; i < n; i++) {
            mx += x[i];
            my += y[i];
        }
        mx /= n;
        my /= n;
        double sxy = 0;
        double sxx = 0;
        for (int i = 0; i < n; i++) {
            sxy += (x[i] - mx) * (y[i] - my);
            sxx += (x[i] - mx) * (x[i] - mx);
        }
        double b = sxx == 0 ? 0 : sxy / sxx;
        double a = my - b * mx;
        double ssRes = 0;
        double ssTot = 0;
        for (int i = 0; i < n; i++) {
            double previsto = a + b * x[i];
            ssRes += (y[i] - previsto) * (y[i] - previsto);
            ssTot += (y[i] - my) * (y[i] - my);
        }
        double r2 = ssTot == 0 ? 1.0 : 1 - ssRes / ssTot;
        return new Ajuste(a, b, r2, n);
    }

    public record Ajuste(double intercepto, double inclinacao, double r2, int pontos) {
        public double prever(double x) {
            return intercepto + inclinacao * x;
        }
    }
}
