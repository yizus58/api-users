package com.nelumbo.webflux.domain.exception;

public class MallCenterNotFoundException extends DomainException {
    public static final String MESSAGE = "No se encontro el centro comercial";

    public MallCenterNotFoundException() {
        super(MESSAGE);
    }
}
