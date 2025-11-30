package com.demo.virtualthread.shared;

import lombok.Value;
import lombok.extern.slf4j.Slf4j;

import java.time.Duration;

/**
 * Immutable execution metrics with Lombok @Value for simplicity.
 */
@Value
@Slf4j
public class ExecutionMetrics {
    String name;
    Duration duration;
    long memoryUsedMB;
    int availableProcessors;
    int threadCount;
    
    public double getDurationSeconds() {
        return duration.toMillis() / 1000.0;
    }
    
    public String getFormattedDuration() {
        return String.format("%.2f s", getDurationSeconds());
    }
    
    public void logMetrics() {
        log.info("📊 {}: {} | Memory: {} MB | Threads: {}", 
                name, getFormattedDuration(), memoryUsedMB, threadCount);
    }
}
