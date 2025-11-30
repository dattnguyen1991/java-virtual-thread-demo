package com.demo.virtualthread.pinning;

import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;

import java.time.Duration;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.demo.virtualthread.shared.ThreadUtils;

/**
 * Synchronized Test demonstrating VT pinning with Bathroom analogy.
 * 
 * RUN WITH: -Djdk.tracePinnedThreads=full to see pinning evidence
 */
public class SynchronizedTest {

    private static final Logger logger = LoggerFactory.getLogger(SynchronizedTest.class);

    public static void main(String[] args) {
        System.out.println("=== Synchronized Test with Java version " +System.getProperty("java.version") + " ===");

        // Default: Number of available CPU cores (typically matches `Runtime.getRuntime().availableProcessors()`)
        // Controls maximum concurrent execution capacity
        // System.setProperty("jdk.virtualThreadScheduler.parallelism", "1");

        // Default: 256 (Controls maximum pool size for carrier threads)
        System.setProperty("jdk.virtualThreadScheduler.maxPoolSize", "1");
        // System.setProperty("jdk.virtualThreadScheduler.minRunnable", "1");

        demonstratePinning();

        log("\n\n\n === 📊 ReentrantLock Demonstration    ===\n");
        
        demonstrateReentrantLock();
    }

    static void log(String message) {
        logger.info("{} | " + message, Thread.currentThread());
    }


    @SneakyThrows
    private static void sleep(long millis) {
        Thread.sleep(millis);
    }

    private static class Canteen {
        private final Lock lock = new ReentrantLock();

        void doCooking(long durationMillis) {
            synchronized (this) {
                log("🔥 Concentrate on Cooking...");
                sleep(durationMillis);
                log("🔥✅ Cooking is done!");
            }
        }

        @SneakyThrows
        void doCookingWithLock(long durationMillis) {
            if (lock.tryLock(5, TimeUnit.SECONDS)) {

                log("🔥 Concentrate on Cooking with Lock...");
                sleep(durationMillis);
                log("🔥✅ Cooking with Lock is done!");
                lock.unlock();
            }
        }
    }

    private static Thread doCooking(long durationMillis) {
        return ThreadUtils.createVirtualThread("Cooking",
                () -> {
                    new Canteen().doCooking(durationMillis);
                });
    }

    private static Thread doCookingWithLock(long durationMillis) {
        return ThreadUtils.createVirtualThread("CookingWithLock",
                () -> {
                    new Canteen().doCookingWithLock(durationMillis);
                });
    }

    private static Thread makeCoffee() {
        return ThreadUtils.createVirtualThread("MakeCoffee",
                () -> {
                    log("🥤 Making coffee...");
                    sleep(1000);
                    log("🥤✅ Coffee is ready!");
                });
    }

    private static Thread takeABreak() {
        return ThreadUtils.createVirtualThread("TakeABreak",
                () -> {
                    log("😪 Take a break...");
                    sleep(1000);
                    log("😪✅ Break is over!");
                });
    }

    @SneakyThrows
    public static void demonstratePinning() {
        log("=== 🧪 Pinning demonstration 1 ===");
        var emp1 = takeABreak();
        var emp2 = makeCoffee();

        emp1.join();
        emp2.join();

        log("=== 📊 Pinning demonstration 2 ===");
        var emp3 = doCooking(1_000);
        var emp4 = takeABreak();

        emp3.join();
        emp4.join();


        log("=== 📊 Pinning demonstration 3 ===");
        var emp5 = takeABreak();
        var emp6 = takeABreak();
        var emp7 = doCooking(5_000);
        var emp8 = takeABreak();
        var emp9 = takeABreak();

        emp5.join();
        emp6.join();
        emp7.join();
        emp8.join();
        emp9.join();
    }

    @SneakyThrows
    public static void demonstrateReentrantLock() {
        log("=== 📊 ReentrantLock demonstration 1 ===");
        var emp1 = doCookingWithLock(1_000);
        var emp2 = takeABreak();

        emp1.join();
        emp2.join();


        log("=== 📊 ReentrantLock demonstration 2 ===");
        var emp3 = takeABreak();
        var emp4 = takeABreak();
        var emp5 = doCookingWithLock(5_000);
        var emp6 = takeABreak();
        var emp7 = takeABreak();

        emp3.join();
        emp4.join();
        emp5.join();
        emp6.join();
        emp7.join();
    }

}
