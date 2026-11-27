package com.cheikh.inventory;

import org.springframework.core.retry.RetryException;
import org.springframework.core.retry.RetryTemplate;

import java.util.List;

public class StockLookup {

    private final StockApi api;
    private final RetryTemplate retryTemplate;

    public StockLookup(StockApi api, RetryTemplate retryTemplate) {
        this.api = api;
        this.retryTemplate = retryTemplate;
    }

    public int availableOrThrow(String sku) {
        return retryTemplate.invoke(()->api.available(sku));
    }
    public int available(String sku){
        try {
            return retryTemplate.execute(() -> api.available(sku));
        }
        catch (RetryException e) {
            int attempts = e.getRetryCount()+1;
            List<Throwable> exceptions = e.getExceptions();
            throw new StockLookupFailedException(sku,attempts,exceptions);
        }
    }
}
