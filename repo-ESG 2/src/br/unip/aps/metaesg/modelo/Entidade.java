package br.unip.aps.metaesg.modelo;

import br.unip.aps.metaesg.util.Jsonavel;

public abstract class Entidade implements Jsonavel {
    private long id;

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public boolean isNova() {
        return id == 0;
    }
}
