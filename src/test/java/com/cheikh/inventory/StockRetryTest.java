package com.cheikh.inventory;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.core.retry.RetryPolicy;
import org.springframework.core.retry.RetryTemplate;
import org.springframework.util.backoff.BackOffExecution;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

public class StockRetryTest {


    static class FakeStaticApi implements StockApi {
        private final List<Throwable> errors;
        private  int calls;

        public FakeStaticApi(Throwable... errors) {
            this.errors = List.of(errors);
        }

        @Override
        public int available(String sku){
            int index = calls++;
            if (index < errors.size()) {
                Throwable error = errors.get(index);
                if (error instanceof RuntimeException e) {
                    throw e;
                }
                throw new RuntimeException(error);

            }
            return 1;

        }
        int calls(){
            return calls;
        }
    }

@Test
public void maxRetriesZeroMeansExactOneCall(){
    StockRetryTest.FakeStaticApi api = new StockRetryTest.FakeStaticApi(new StockUnavailableException("down"));
    RetryTemplate retryTemplate = new RetryTemplate(StockRetry.policy(0L, Duration.ofMillis(200L),1.5,Duration.ofMillis(500)));

    StockUnavailableException ex = Assertions.assertThrows(StockUnavailableException.class, () -> retryTemplate.
            invoke(()->api.available("sku-1")));
    Assertions.assertEquals("down", ex.getMessage());
    Assertions.assertEquals(1, api.calls());

}
@Test
public void retryAtMaxRetriesAfterInitialCall(){
    StockRetryTest.FakeStaticApi api = new StockRetryTest.FakeStaticApi(
            new StockUnavailableException("down-1"),
            new StockUnavailableException("down-2"),
            new StockUnavailableException("down-3"));
    RetryTemplate retryTemplate = new RetryTemplate(StockRetry.policy(2L,Duration.ofMillis(200L),1.5,Duration.ofMillis(500)));

    StockUnavailableException ex = Assertions.assertThrows(StockUnavailableException.class, () -> retryTemplate.
            invoke(()->api.available("sku-1")));
    Assertions.assertEquals("down-3", ex.getMessage());
    Assertions.assertEquals(3, api.calls());
}
@Test
public void doesNotRetrySkuNotFoundException(){
    StockRetryTest.FakeStaticApi api = new StockRetryTest.FakeStaticApi(
            new SkuNotFoundException("notfound"));
       RetryTemplate retryTemplate = new RetryTemplate(StockRetry.policy(2L,Duration.ofMillis(200L),1.5,Duration.ofMillis(500)));

    StockUnavailableException ex = Assertions.assertThrows(StockUnavailableException.class, () -> retryTemplate.
            invoke(()->api.available("sku-1")));
    Assertions.assertEquals("notfound", ex.getMessage());
    Assertions.assertEquals(1, api.calls());
}

    @Test
    public void retriesWithStockUnavailableExceptionNested(){
        StockRetryTest.FakeStaticApi api = new StockRetryTest.FakeStaticApi(new RuntimeException("wrapper",new StockUnavailableException("down")));
        RetryTemplate retryTemplate = new RetryTemplate(StockRetry.policy(1L,Duration.ofMillis(200L),1.5,Duration.ofMillis(500)));
        RuntimeException ex = Assertions.assertThrows(RuntimeException.class, () -> retryTemplate.
                invoke(()->api.available("sku-1")));
        Assertions.assertEquals("wrapper", ex.getMessage());
        Assertions.assertEquals(2, api.calls());
    }

    @Test
    public void policyCapsBackoffAndStopsAfterExactlyMaxRetries(){
        RetryPolicy policy = StockRetry.policy(4L,Duration.ofMillis(200L),1.5,Duration.ofMillis(500));

        BackOffExecution backOffExecution = policy.getBackOff().start();
        List<Long> waits = new ArrayList<>();
        long next ;
        while ((next = backOffExecution.nextBackOff())!=BackOffExecution.STOP){
            waits.add(next);
        }
        Assertions.assertEquals(List.of(200L,300L,450L,500L), waits);
    }
    @Test
    public void availableOrThrowOutageMaxRetries(){
        int maxRetries = 3;
        StockUnavailableException f1 = new StockUnavailableException("attempt-1");
        StockUnavailableException f2 = new StockUnavailableException("attempt-2");
        StockUnavailableException f3 = new StockUnavailableException("attempt-3");
        StockUnavailableException f4 = new StockUnavailableException("attempt-4");

        FakeStaticApi api = new FakeStaticApi(f1,f2,f3,f4);
        RetryTemplate retryTemplate = new RetryTemplate(StockRetry.policy(maxRetries,Duration.ofMillis(200L),1.5,Duration.ofMillis(500)));
        StockLookup lookup = new StockLookup(api,retryTemplate);

        StockUnavailableException unavailableException = Assertions.assertThrows(StockUnavailableException.class, () -> lookup.availableOrThrow("sku-1"));
        Assertions.assertEquals(maxRetries+1,api.calls());
        Assertions.assertSame(f4,unavailableException);


    }
    @Test
    public void availableOnUknownSkuFailAfterOneCall(){
        SkuNotFoundException f1 = new SkuNotFoundException("unknown");
        FakeStaticApi api = new FakeStaticApi(f1);
        RetryTemplate retryTemplate = new RetryTemplate(StockRetry.policy(3L,Duration.ofMillis(200L),1.5,Duration.ofMillis(500)));
        StockLookup lookup = new StockLookup(api,retryTemplate);

        StockLookupFailedException ex = Assertions.assertThrows(StockLookupFailedException.class, () -> lookup.available("UNKNOWN-SKU"));

        Assertions.assertEquals(1, api.calls());
        Assertions.assertEquals(1,ex.attempts());
        Assertions.assertSame(f1,ex.getCause());
    }
}
