package com.nelumbo.webflux.exception.exceptions;

public class MallCenterNotFoundException extends RuntimeException {
    public MallCenterNotFoundException( String message ) {
        super(message);
    }

    public MallCenterNotFoundException( String message, Throwable cause) {super(message, cause);}
}
