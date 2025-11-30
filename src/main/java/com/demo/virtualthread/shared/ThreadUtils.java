package com.demo.virtualthread.shared;

import lombok.experimental.UtilityClass;
import lombok.extern.slf4j.Slf4j;

import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;
import java.lang.management.ThreadMXBean;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * Shared thread utilities for virtual thread demonstrations.
 */
@Slf4j
@UtilityClass
public class ThreadUtils {
    
    private static final ThreadMXBean threadMBean = ManagementFactory.getThreadMXBean();

    
    public static Thread createVirtualThread(String name, Runnable runnable) {
        return Thread.ofVirtual()
                .name(name)
                .start(runnable);
    }
    
    /**
     * Log system information.
     */
    public static void logSystemInfo() {
        log.info("Java Version: {}", System.getProperty("java.version"));
        log.info("Available Processors: {}", Runtime.getRuntime().availableProcessors());
        log.info("Current Thread Count: {}", threadMBean.getThreadCount());
    }
}
