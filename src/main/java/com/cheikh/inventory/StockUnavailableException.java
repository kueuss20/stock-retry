package com.cheikh.inventory;

/** Transient: the stock API is down or timed out. Worth retrying. */
public class StockUnavailableException extends RuntimeException {
    public StockUnavailableException(String message) { super(message); }
}
