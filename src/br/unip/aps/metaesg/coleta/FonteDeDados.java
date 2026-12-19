package br.unip.aps.metaesg.coleta;

import java.util.List;

public interface FonteDeDados {
    String nome();

    List<LeituraBruta> coletar();
}
