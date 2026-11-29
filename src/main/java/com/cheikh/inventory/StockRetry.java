package com.cheikh.inventory;

import org.springframework.core.retry.RetryPolicy;

import java.time.Duration;

public class StockRetry {


    private StockRetry(){}

    public static RetryPolicy policy(long maxRetries,Duration delay,double multiplier,Duration maxDelay){

        return RetryPolicy.builder()
                .maxRetries(maxRetries)
                .delay(delay)
                .multiplier(multiplier)
                .maxDelay(maxDelay)
                .includes(StockUnavailableException.class)
                .build();
    }
}
