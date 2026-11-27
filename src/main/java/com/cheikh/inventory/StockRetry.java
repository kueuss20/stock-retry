package com.cheikh.inventory;

import org.springframework.core.retry.RetryPolicy;

import java.time.Duration;

public class StockRetry {


    private StockRetry(){}

    public static RetryPolicy policy(long maxRetries,long delay,double multiplier,long maxDelay){

        return RetryPolicy.builder()
                .maxRetries(maxRetries)
                .delay(Duration.ofMillis(delay))
                .multiplier(multiplier)
                .maxDelay(Duration.ofMillis(maxDelay))
                .includes(StockUnavailableException.class)
                .excludes(SkuNotFoundException.class)
                .build();
    }
}
