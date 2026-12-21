package kg.course.library.service;

import org.junit.jupiter.api.Test;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;

class ViewCounterConcurrencyTest {
    @Test void demonstratesRaceConditionWithHashMapCounter() throws Exception {
        Map<String, Integer> unsafe = new HashMap<>();
        CyclicBarrier readBarrier = new CyclicBarrier(50);
        CyclicBarrier writeBarrier = new CyclicBarrier(50);
        ExecutorService pool = Executors.newFixedThreadPool(50);
        try {
            for (int i = 0; i < 1000; i++) {
                pool.submit(() -> {
                    int observed = unsafe.getOrDefault("9780132350884", 0);
                    readBarrier.await();
                    unsafe.put("9780132350884", observed + 1);
                    writeBarrier.await();
                    return null;
                });
            }
            pool.shutdown();
            assertTrue(pool.awaitTermination(15, TimeUnit.SECONDS));
            assertTrue(unsafe.get("9780132350884") < 1000,
                    "Небезопасный HashMap-счётчик должен демонстрировать потерю обновлений");
        } finally {
            pool.shutdownNow();
        }
    }

    @Test void concurrentUpdatesAreNotLostWithConcurrentHashMapAndLongAdder() throws Exception {
        ViewCounter counter = new ViewCounter();
        ExecutorService pool = Executors.newFixedThreadPool(50);
        CountDownLatch start = new CountDownLatch(1);
        for (int i = 0; i < 1000; i++) {
            pool.submit(() -> {
                try { start.await(); counter.increment("9780132350884"); }
                catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            });
        }
        start.countDown();
        pool.shutdown();
        assertTrue(pool.awaitTermination(10, TimeUnit.SECONDS));
        assertEquals(1000L, counter.snapshot().get("9780132350884"));
    }
}
