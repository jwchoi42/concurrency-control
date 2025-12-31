package edu.concurrency.lock;

import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;

@Component
public class LocalDistributedLock {

    // < Key = Lock's name, Value = Thread ID >
    private final ConcurrentHashMap<String, Long> activeLocks = new ConcurrentHashMap<>();

    public boolean tryLock(String lockName) {

        long currentThreadId = Thread.currentThread().getId();

        if (Long.valueOf(currentThreadId).equals(activeLocks.get(lockName))) {
            return true;
        }

        return activeLocks.putIfAbsent(lockName, currentThreadId) == null;

    }

    // Spin-Lock
    public void lock(String lockName) {
        while (!tryLock(lockName)) {
            try {
                Thread.sleep(10);
            } catch (InterruptedException interruptedException) {
                Thread.currentThread().interrupt();
                throw new RuntimeException(interruptedException);
            }
        }
    }

    public void unlock(String lockName) {

        long currentThreadId = Thread.currentThread().getId();

        activeLocks.remove(lockName, currentThreadId);

    }
}
