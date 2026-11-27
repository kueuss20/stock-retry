package com.cheikh.inventory;

import java.util.List;

public class StockLookupFailedException extends RuntimeException {

    private final String sku;
    private final int attempts;
    private final List<Throwable> failures;
    public StockLookupFailedException(String sku, int attempts, List<Throwable> failures) {
        super(failures.getLast());
        this.sku = sku;
        this.attempts = attempts;
        this.failures = failures;

    }


    public String sku(){ return this.sku; }
    public int attempts(){ return  attempts;}                     // StockApi calls made
    public List<Throwable> failures(){ return failures;}         // in order of occurrence
}
