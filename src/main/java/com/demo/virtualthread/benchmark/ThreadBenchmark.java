package com.demo.virtualthread.benchmark;

import lombok.extern.slf4j.Slf4j;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Simple Thread Benchmark - Compares Platform vs Virtual Threads
 * 
 * Usage: java ThreadBenchmark <platform|virtual> [output-file]
 */
@Slf4j
public class ThreadBenchmark {
    
    private final boolean usePlatformThreads;
    private final String outputFile;

    public ThreadBenchmark(boolean usePlatformThreads, String outputFile) {
        this.usePlatformThreads = usePlatformThreads;
        this.outputFile = outputFile;
    }

    public static void main(String[] args) {
        if (args.length < 1) {
            System.err.println("Usage: java ThreadBenchmark <platform|virtual> [output-file]");
            System.exit(1);
        }

        String mode = args[0].toLowerCase();
        String outputFile = args.length > 1 ? args[1] : null;

        if (!mode.equals("platform") && !mode.equals("virtual")) {
            System.err.println("Error: Mode must be 'platform' or 'virtual'");
            System.exit(1);
        }

        ThreadBenchmark benchmark = new ThreadBenchmark(mode.equals("platform"), outputFile);
        benchmark.run();
    }

    public void run() {
        StringBuilder output = new StringBuilder();
        
        printHeader(output);
        testIOBound(output);
        testConcurrency(output);
        testMixedWorkload(output);
        
        System.out.print(output.toString());
        if (outputFile != null) {
            saveToFile(output.toString());
        }
    }

    // Test 1: I/O Bound Operations
    private void testIOBound(StringBuilder output) {
        output.append("📊 Test 1: I/O-Bound Operations\n");
        output.append("-".repeat(50)).append("\n");

        int[] threadCounts = {100, 1000, 10000};
        int ioDelayMs = 100;

        for (int threads : threadCounts) {
            output.append("Testing ").append(threads).append(" threads (").append(ioDelayMs).append("ms I/O)\n");
            
            long time = measureTime(() -> runIOTest(threads, ioDelayMs));
            
            output.append("  Time: ").append(time).append("ms\n");
            output.append("  Throughput: ").append(String.format("%.2f", (double) threads / (time / 1000.0))).append(" threads/sec\n");
        }
        output.append("\n");
    }

    // Test 2: High Concurrency
    private void testConcurrency(StringBuilder output) {
        output.append("📊 Test 2: High Concurrency\n");
        output.append("-".repeat(50)).append("\n");

        int[] threadCounts = {10000, 50000, 100000};

        for (int threads : threadCounts) {
            if (usePlatformThreads && threads > 50000) {
                output.append("Skipping ").append(threads).append(" - too many platform threads\n");
                continue;
            }

            output.append("Testing ").append(threads).append(" threads\n");
            
            long time = measureTime(() -> runConcurrencyTest(threads));

            output.append("  Time: ").append(time).append("ms\n");
        }
        output.append("\n");
    }

    // Test 3: Mixed I/O + CPU Workload
    private void testMixedWorkload(StringBuilder output) {
        output.append("📊 Test 3: Mixed Workload (I/O + CPU)\n");
        output.append("-".repeat(50)).append("\n");

        int threads = 5000;
        output.append("Testing ").append(threads).append(" threads (mixed workload)\n");
        
        long time = measureTime(() -> runMixedTest(threads));
        
        output.append("  Time: ").append(time).append("ms\n");
        output.append("  Throughput: ").append(String.format("%.2f", (double) threads / (time / 1000.0))).append(" threads/sec\n\n");
    }

    // Core test implementations
    private long runIOTest(int numThreads, int sleepMs) {
        ExecutorService executor = createExecutor();
        try {
            List<Future<Void>> futures = new ArrayList<>();
            for (int i = 0; i < numThreads; i++) {
                futures.add(executor.submit(() -> {
                    Thread.sleep(sleepMs);
                    return null;
                }));
            }
            
            for (Future<Void> future : futures) {
                future.get();
            }
        } catch (Exception e) {
            log.error("I/O test error: {}", e.getMessage());
        } finally {
            shutdown(executor);
        }
        return 0; // Time measured externally
    }

    private long runConcurrencyTest(int numThreads) {
        ExecutorService executor = createExecutor();
        AtomicInteger counter = new AtomicInteger(0);
        
        try {
            List<Future<Void>> futures = new ArrayList<>();
            for (int i = 0; i < numThreads; i++) {
                futures.add(executor.submit(() -> {
                    counter.incrementAndGet();
                    Thread.sleep(1); // Minimal I/O
                    return null;
                }));
            }
            
            for (Future<Void> future : futures) {
                future.get();
            }
        } catch (Exception e) {
            log.error("Concurrency test error: {}", e.getMessage());
        } finally {
            shutdown(executor);
        }
        return 0; // Time measured externally
    }

    private long runMixedTest(int numThreads) {
        ExecutorService executor = createExecutor();
        
        try {
            List<Future<Long>> futures = new ArrayList<>();
            for (int i = 0; i < numThreads; i++) {
                final int taskId = i;
                futures.add(executor.submit(() -> {
                    // I/O simulation
                    Thread.sleep(25);
                    
                    // Realistic CPU-intensive work
                    long result = 0;
                    
                    // Mathematical computations
                    for (int j = 0; j < 100000; j++) {
                        result += (long) (Math.sin(j) * Math.cos(taskId) * 1000);
                    }
                    
                    // Array operations and sorting
                    int[] array = new int[1000];
                    for (int j = 0; j < 1000; j++) {
                        array[j] = (taskId * j) % 1000;
                    }
                    
                    // Simple bubble sort (CPU intensive)
                    for (int j = 0; j < array.length - 1; j++) {
                        for (int k = 0; k < array.length - j - 1; k++) {
                            if (array[k] > array[k + 1]) {
                                int temp = array[k];
                                array[k] = array[k + 1];
                                array[k + 1] = temp;
                            }
                        }
                    }
                    
                    // String processing
                    StringBuilder sb = new StringBuilder();
                    for (int j = 0; j < 500; j++) {
                        sb.append("Task").append(taskId).append("-").append(j).append(",");
                    }
                    String processed = sb.toString().toUpperCase();
                    
                    // Final computation
                    result += processed.hashCode() + array[array.length / 2];
                    
                    // More I/O
                    Thread.sleep(15);
                    
                    return result;
                }));
            }
            
            for (Future<Long> future : futures) {
                future.get();
            }
        } catch (Exception e) {
            log.error("Mixed test error: {}", e.getMessage());
        } finally {
            shutdown(executor);
        }
        return 0; // Time measured externally
    }

    // Utility methods
    private long measureTime(Runnable test) {
        long start = System.nanoTime();
        test.run();
        return (System.nanoTime() - start) / 1_000_000; // Convert to ms
    }

    private ExecutorService createExecutor() {
        return usePlatformThreads 
            ? Executors.newCachedThreadPool()
            : Executors.newVirtualThreadPerTaskExecutor();
    }

    private void shutdown(ExecutorService executor) {
        executor.shutdown();
        try {
            if (!executor.awaitTermination(30, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            executor.shutdownNow();
        }
    }

    private void printHeader(StringBuilder output) {
        String threadType = usePlatformThreads ? "PLATFORM" : "VIRTUAL";
        output.append("=".repeat(60)).append("\n");
        output.append(threadType).append(" THREAD BENCHMARK\n");
        output.append("=".repeat(60)).append("\n");
        output.append("Java: ").append(System.getProperty("java.version")).append("\n");
        output.append("CPUs: ").append(Runtime.getRuntime().availableProcessors()).append("\n");
        output.append("=".repeat(60)).append("\n\n");
    }

    private void saveToFile(String content) {
        try (FileWriter writer = new FileWriter(outputFile)) {
            writer.write(content);
            System.out.println("Results saved to: " + outputFile);
        } catch (IOException e) {
            log.error("Failed to save: {}", e.getMessage());
        }
    }
}
