package com.calabacyn.mesadeayuda.exception;

/** Pedido válido en forma pero que rompe una regla del negocio (por ejemplo, una transición de estado no permitida). */
public class BusinessRuleException extends RuntimeException {
    public BusinessRuleException(String message) {
        super(message);
    }
}
