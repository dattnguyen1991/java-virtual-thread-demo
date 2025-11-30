package com.demo.virtualthread.cooperative.solutions;

import lombok.SneakyThrows;
import lombok.experimental.UtilityClass;
import lombok.extern.slf4j.Slf4j;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.demo.virtualthread.pinning.SynchronizedTest;
import com.demo.virtualthread.shared.ThreadUtils;

/**
 * Consolidated cooperative virtual thread solutions demonstrated through Prime Number calculation algorithms.
 * Each method demonstrates a different cooperative pattern using the same core algorithm.
 */
@Slf4j
@UtilityClass
public class CooperativeScheduling {

    private static final Logger logger = LoggerFactory.getLogger(CooperativeScheduling.class);
    
    // Noticable prime limit for demonstration
    private static final int PRIME_LIMIT = 30_000_000;

    public static void main(String[] args) {
        System.out.println("=== Cooperative Scheduling ===");

        // Default: Number of available CPU cores (typically matches `Runtime.getRuntime().availableProcessors()`)
        // Controls maximum concurrent execution capacity
        // System.setProperty("jdk.virtualThreadScheduler.parallelism", "1");

        // Default: 256 (Controls maximum pool size for carrier threads)
        System.setProperty("jdk.virtualThreadScheduler.maxPoolSize", "1");
        // System.setProperty("jdk.virtualThreadScheduler.minRunnable", "1");


        log("\n\n\n === 📊 Cooperative Problems    ===\n");
        demoCooperativeProblem();

        log("\n\n\n === 📊 Cooperative Patterns    ===\n");
        log("\n\n\n === 📊 Yield at interval    ===\n");
        demoYieldAtInterval();

        log("\n\n\n === 📊 Yield by size chunking    ===\n");
        demoYieldBySizeChunking();
        
        log("\n\n\n === 📊 Yield by time chunking    ===\n");
        demoYieldByTimeChunking();
        
        log("\n\n\n === 📊 Hybrid Cooperative Processing    ===\n");
        demoHybrid();

    }

    static void log(String message) {
        logger.info("{} | " + message, Thread.currentThread());
    }

    @SneakyThrows
    private static void sleep(long millis) {
        Thread.sleep(millis);
    }


    private static Thread workHealthy(long durationMillis) {
        return ThreadUtils.createVirtualThread("WorkNormally",
                () -> {
                    log("💼 Working normally for " + durationMillis + " ms...");
                    sleep(durationMillis);
                    log("💼✅ Finished normal work!");
                });
    }

    private static Thread workNonstop(Runnable runnable) {
        return ThreadUtils.createVirtualThread("WorkNonstop",
                () -> {
                    log("💼 Working Nonstop");
                    runnable.run(); // Simulate nonstop work
                    log("💼✅ Finished nonstop working work!");
                });
    }

    @SneakyThrows
    static void demoCooperativeProblem() {
        var task1 = workHealthy(100);
        var task2 = workNonstop(() -> {
            long result = countPrimeUntil(PRIME_LIMIT);
            log("Prime result: " + result);
        });

        task1.join();
        task2.join();
    }

    @SneakyThrows
    static void demoYieldAtInterval() {
        var task1 = workHealthy(100);
        var task2 = workNonstop(() -> {
            long result = primeWithManualYield(PRIME_LIMIT, 10);
            log("Prime result: " + result);
        });

        task1.join();
        task2.join();
    }

    @SneakyThrows
    static void demoYieldBySizeChunking() {
        var task1 = workHealthy(100);
        var task2 = workNonstop(() -> {
            long result = primeWithChunking(PRIME_LIMIT, 1000);
            log("Prime result: " + result);
        });

        task1.join();
        task2.join();
    }

    @SneakyThrows
    static void demoYieldByTimeChunking() {
        var task1 = workHealthy(100);
        var task2 = workNonstop(() -> {
            long result = primeWithTimeChunking(PRIME_LIMIT, 10);
            log("Prime result: " + result);
        });

        task1.join();
        task2.join();
    }



    @SneakyThrows
    static void demoHybrid() {
        int ioTaskCount = 10;
        int cpuTaskCount = 10;
        CountDownLatch latch = new CountDownLatch(cpuTaskCount + ioTaskCount);

        // Use platform threads for CPU-intensive prime calculations
        try (var platformExecutor = Executors.newFixedThreadPool(Runtime.getRuntime().availableProcessors());
             var virtualExecutor = Executors.newVirtualThreadPerTaskExecutor()) {
            
            // CPU-intensive prime work on platform threads
            for (int i = 0; i < cpuTaskCount; i++) {
                platformExecutor.submit(() -> {
                    var primeLimit = PRIME_LIMIT + (int)(Math.random() * 1_000_000); // Slightly vary limit
                    int count = primeWithChunking(primeLimit, 1000);
                    log("Platform thread prime calculation found " + count + " primes up to " + primeLimit);
                    latch.countDown();
                });
            }
            
            // I/O simulation work on virtual threads
            for (int i = 0; i < ioTaskCount; i++) {
                virtualExecutor.submit(() -> {
                    sleep(5); // Simulate I/O between prime batches
                    log("Virtual thread completed simulated I/O operation.");
                    latch.countDown();
                });
            }
        }

        latch.await();
        log("🟢 Hybrid processing complete.");
    }


    /**
     * Demonstrates Counting Prime number up to a limit
     */
    private int countPrimeUntil(int limit) {
        int count = 0;
        
        for (int num = 2; num <= limit; num++) {
            if (isPrime(num)) count++;
        }
        return count;
    }
    /**
     * Demonstrates prime calculation with manual yielding at intervals.
     */
    private int primeWithManualYield(int limit, long yieldInterval) {
        int count = 0;
        
        for (int num = 2; num <= limit; num++) {
            if (isPrime(num)) count++;
            
            // Strategic yielding during prime checking
            if (num % yieldInterval == 0) {
                Thread.yield();
            }
        }
        return count;
    }
    
    
    /**
     * Demonstrates prime calculation with iteration-based chunking.
     */
    private int primeWithChunking(int limit, int chunkSize) {
        int count = 0;
        
        // Process in chunks with yielding between
        for (int num = 2; num <= limit; num += chunkSize) {
            var end = Math.min(num + chunkSize, limit + 1);
            
            // Process chunk
            for (int i = num; i < end; i++) {
                if (isPrime(i)) count++;
            }
            
            // Yield between chunks
            Thread.yield();
        }
        return count;
    }
    
    /**
     * Demonstrates prime calculation with time-based chunking.
     */
    private int primeWithTimeChunking(int limit, long targetChunkMs) {
        int count = 0;
        var chunkStart = System.nanoTime();
        
        for (int num = 2; num <= limit; num++) {
            if (isPrime(num)) count++;
            
            // Time-based chunking
            var elapsed = (System.nanoTime() - chunkStart) / 1_000_000; // ms
            if (elapsed >= targetChunkMs) {
                Thread.yield();
                chunkStart = System.nanoTime();
            }
        }
        return count;
    }
    
    /**
     * Core prime checking algorithm.
     */
    private boolean isPrime(int num) {
        if (num < 2) return false;
        for (int i = 2; i * i <= num; i++) {
            if (num % i == 0) return false;
        }
        return true;
    }
}
