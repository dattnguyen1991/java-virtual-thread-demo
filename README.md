# Java Virtual Thread Demonstration Project

A comprehensive project demonstrating Java Virtual Thread capabilities, common problems, and practical solutions.

## 🎯 Project Overview

This project demonstrates two critical Virtual Thread challenges:
- **Thread Pinning** - When Virtual Threads can't unmount from carrier threads
- **Cooperative Scheduling** - CPU monopolization without proper yielding

## 🔧 Quick Start

```bash
# Build and run demonstrations
./gradlew build
./gradlew runJava21          # Thread pinning demo (Java 21)
./gradlew runCooperative     # Cooperative scheduling demo
./gradlew runBenchmark       # Performance comparison
```

---

## ⚠️ Common Problems & Solutions

### Problem 1: Thread Pinning

**Issue**: Virtual Threads get "pinned" to carrier threads during blocking operations inside `synchronized` blocks.

```java
// ❌ CAUSES PINNING
synchronized (lock) {
    Thread.sleep(100);  // Pins carrier thread!
}
```

**Impact**: 10-100x performance degradation, defeats Virtual Thread benefits.

**Solution**: Replace synchronized with ReentrantLock

```java
// ✅ NO PINNING
ReentrantLock lock = new ReentrantLock();
lock.lock();
try {
    Thread.sleep(100);  // Unmounts properly
} finally {
    lock.unlock();
}
```

**Detection**: Use `-Djdk.tracePinnedThreads=full` JVM flag.

---

### Problem 2: CPU Monopolization

**Issue**: Virtual Threads use cooperative scheduling - they only yield at specific points. CPU-intensive loops monopolize carrier threads.

```java
// ❌ MONOPOLIZES CARRIER THREAD
for (long i = 0; i < 50_000_000; i++) {
    result += i * i;  // Never yields!
}
```

**Impact**: Other Virtual Threads starve, system becomes unresponsive.

**Solution 1**: Manual Yielding

```java
// ✅ PERIODIC YIELDING
for (long i = 0; i < 50_000_000; i++) {
    result += i * i;
    if (i % 10_000 == 0) {
        Thread.yield();  // Cooperate periodically
    }
}
```

**Solution 2**: Work Chunking

```java
// ✅ STRUCTURED CHUNKING
int chunkSize = 1000;
for (int chunk = 0; chunk < totalChunks; chunk++) {
    processChunk(chunk);  // Process entire chunk
    Thread.yield();       // Yield between chunks
}
```

**Solution 3**: Hybrid Threading

```java
// ✅ USE APPROPRIATE THREAD TYPES
var platformExecutor = Executors.newFixedThreadPool(cpuCount);
var virtualExecutor = Executors.newVirtualThreadPerTaskExecutor();

platformExecutor.submit(() -> cpuIntensiveWork());  // CPU work
virtualExecutor.submit(() -> ioBoundWork());         // I/O work
```

---

### Problem 3: Inappropriate Virtual Thread Usage

**Issue**: Using Virtual Threads for CPU-bound work provides no benefit.

```java
// ❌ INEFFICIENT
try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
    executor.submit(() -> calculatePrimes(1_000_000));  // Pure CPU
}
```

**Solution**: Match thread type to workload

```java
// ✅ OPTIMAL
var platformExecutor = Executors.newFixedThreadPool(cpuCount);
platformExecutor.submit(() -> calculatePrimes(1_000_000));  // CPU work

var virtualExecutor = Executors.newVirtualThreadPerTaskExecutor();
virtualExecutor.submit(() -> databaseQuery());  // I/O work
```

---

## ✅ Best Practices

### DO Use Virtual Threads For:
- I/O-bound operations (database, network, files)
- High-concurrency scenarios (thousands of tasks)
- Applications with frequent blocking operations

### DON'T Use Virtual Threads For:
- CPU-intensive computations (image processing, crypto)
- Code with synchronized blocks + blocking operations
- Legacy applications without refactoring

### Essential Code Patterns

```java
// ✅ PERFECT FOR VIRTUAL THREADS
try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
    List<Future<Result>> futures = queries.stream()
        .map(query -> executor.submit(() -> database.execute(query)))
        .collect(Collectors.toList());
}

// ✅ AVOID PINNING
private final ReentrantLock lock = new ReentrantLock();

public void performWork() {
    lock.lock();
    try {
        // Blocking operations here are safe
        Thread.sleep(100);
    } finally {
        lock.unlock();
    }
}

// ✅ CPU WORK ON PLATFORM THREADS
ExecutorService cpuExecutor = Executors.newFixedThreadPool(
    Runtime.getRuntime().availableProcessors()
);
cpuExecutor.submit(() -> heavyComputation());
```

---

## 🛠️ Development Tools

### Monitor Pinning
```bash
java -Djdk.tracePinnedThreads=full YourApplication
```

### Generate Reports
```bash
./gradlew generatePinningReport      # Thread pinning analysis
./gradlew generateCooperativeReport  # Scheduling analysis
```

### Performance Profiling
```bash
java -XX:+FlightRecorder \
     -XX:StartFlightRecording=duration=30s,filename=vt.jfr \
     YourApplication
```

---

## 📁 Project Structure

```
src/main/java/com/demo/virtualthread/
├── benchmark/     # Performance comparison tools
├── pinning/        # Thread pinning demonstrations
└── cooperative/   # Cooperative scheduling examples
```

---

## 🎓 Key Takeaways

1. **Virtual Threads excel at I/O-bound work** - 10-100x performance improvement
2. **Avoid synchronized blocks** - Use ReentrantLock to prevent pinning
3. **Add explicit yields in CPU loops** - Prevent carrier thread monopolization
4. **Match thread type to workload** - Virtual for I/O, Platform for CPU
5. **Monitor for pinning in development** - Use JVM flags for detection

---

## 🚀 Running Demonstrations

```bash
# Thread Pinning Demo (shows problems and solutions)
./gradlew runJava21    # Java 21 (shows pinning)
./gradlew runJava25    # Java 25 (shows improvements)

# Cooperative Scheduling Demo (CPU vs I/O work)
./gradlew runCooperative

# Performance Benchmark
./gradlew runBenchmark
```
