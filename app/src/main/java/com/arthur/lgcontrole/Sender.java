package com.arthur.lgcontrole;

/** Recebe os comandos dos botões. repeat = true quando é repetição por botão segurado. */
public interface Sender {
    void send(long code, String name, boolean repeat);
}
