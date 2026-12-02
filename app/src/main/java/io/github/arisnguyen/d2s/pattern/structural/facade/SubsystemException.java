package io.github.arisnguyen.d2s.pattern.structural.facade;

/** A subsystem refused or failed an operation (out of stock, card declined, undeliverable...). */
public class SubsystemException extends RuntimeException {

    public SubsystemException(String message) {
        super(message);
    }
}
