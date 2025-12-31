package edu.concurrency.product;


import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Component;
import org.springframework.dao.OptimisticLockingFailureException;

import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

import edu.concurrency.lock.LocalDistributedLock;

@Slf4j
@Component
@RequiredArgsConstructor
public class ProductStockFacade {

    private final ProductService productService;
    private final Lock stockLock = new ReentrantLock();
    private final LocalDistributedLock distributedStockLock = new LocalDistributedLock();

    public synchronized void buyWithSynchronized(Integer userId, Integer productId, int quantity) {

        log.info("User {} acquired Synchronized Lock", userId);

        try {
            productService.buy(userId, productId, quantity);
        } finally {
            log.info("User {} released Synchronized Lock", userId);
        }
    }

    public void buyWithLock(Integer userId, Integer productId, int quantity) {

        log.info("User {} waiting for Lock", userId);

        stockLock.lock();
        log.info("User {} acquired Lock", userId);

        try {
            productService.buy(userId, productId, quantity);
        } finally {
            stockLock.unlock();
            log.info("User {} released Lock", userId);
        }

    }

    public void buyWithPessimisticLock(Integer userId, Integer productId, int quantity) {
        productService.buyWithPessimisticLock(userId, productId, quantity);
    }

    public void buyWithOptimisticLock(Integer userId, Integer productId, int quantity) {

        int retryCount = 0;

        while (true) {

            try {

                productService.buyWithOptimisticLock(userId, productId, quantity);
                log.info("User {} bought {} unit(s) of product (OptimisticLock, {} retries)", userId, quantity, retryCount);
                break;

            } catch (OptimisticLockingFailureException optimisticLockingFailureException) {

                retryCount++;

                log.warn("User {} encountered Optimistic Lock conflict, retrying... (attempt: {})", userId, retryCount);

                try {
                    Thread.sleep(100);
                } catch (InterruptedException interruptedException) {
                    log.error(interruptedException.getMessage());
                }

            }

        }
    }

    public void buyWithDistributedLock(Integer userId, Integer productId, int quantity) {

        String stockLockName = "stock";

        log.info("User {} waiting for Distributed Lock...", userId);

        distributedStockLock.lock(stockLockName);

        log.info("User {} acquired Distributed Lock", userId);

        try {
            productService.buy(userId, productId, quantity);
        } finally {
            distributedStockLock.unlock(stockLockName);
            log.info("User {} released Distributed Lock", userId);
        }

    }
}
