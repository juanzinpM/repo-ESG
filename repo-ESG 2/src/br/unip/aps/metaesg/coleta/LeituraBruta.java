package br.unip.aps.metaesg.coleta;

import br.unip.aps.metaesg.modelo.OrigemDado;

public record LeituraBruta(String codigoIndicador, String periodo, String valor,
                           OrigemDado origem, String observacao) {
}
