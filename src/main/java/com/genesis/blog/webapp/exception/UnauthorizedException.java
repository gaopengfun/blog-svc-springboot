package com.genesis.blog.webapp.exception;

public class UnauthorizedException extends RuntimeException {

    public UnauthorizedException() {
        super("unauthorized");
    }

    public UnauthorizedException(String message) {
        super(message);
    }
}
