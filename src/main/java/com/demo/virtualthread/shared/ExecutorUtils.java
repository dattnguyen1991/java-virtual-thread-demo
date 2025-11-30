package com.demo.virtualthread.shared;

import lombok.experimental.UtilityClass;
import lombok.extern.slf4j.Slf4j;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Shared executor utilities for virtual thread demonstrations.
 */
@Slf4j
@UtilityClass
public class ExecutorUtils {
    
    /**
     * Create a virtual thread per task executor.
     */
    public static ExecutorService createVirtualExecutor() {
        return Executors.newVirtualThreadPerTaskExecutor();
    }
    
    /**
     * Create a platform thread executor with fixed pool size.
     */
    public static ExecutorService createPlatformExecutor(int poolSize) {
        return Executors.newFixedThreadPool(poolSize);
    }
    
    /**
     * Execute a task with a virtual thread executor and handle cleanup.
     */
    public static void runWithVirtualExecutor(Runnable task) {
        try (var executor = createVirtualExecutor()) {
            task.run();
        }
    }
    
    /**
     * Execute a task with a platform thread executor and handle cleanup.
     */
    public static void runWithPlatformExecutor(int poolSize, Runnable task) {
        try (var executor = createPlatformExecutor(poolSize)) {
            task.run();
        }
    }
}
