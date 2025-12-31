package edu.concurrency.product;

import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

@Slf4j
@SpringBootTest
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ProductStockConcurrencyTest {

    @Autowired
    private ProductStockFacade productStockFacade;

    @Autowired
    private ProductRepository productRepository;

    private static final int STOCK_QUANTITY = 10;
    private static final int UNIT_QUANTITY = 1;
    private static final int USER_COUNT = 10;

    @AfterEach
    void cleanup() {
        productRepository.deleteAll();
    }

    @FunctionalInterface
    interface BuyingExecutor {
        void buy(Integer userId, Integer productId, int quantity);
    }

    Stream<Arguments> lockType() {
        return Stream.of(
                Arguments.of("1. Synchronized", (BuyingExecutor) productStockFacade::buyWithSynchronized),
                Arguments.of("2. Lock", (BuyingExecutor) productStockFacade::buyWithLock),
                Arguments.of("3. Pessimistic Lock", (BuyingExecutor) productStockFacade::buyWithPessimisticLock),
                Arguments.of("4. Optimistic Lock", (BuyingExecutor) productStockFacade::buyWithOptimisticLock),
                Arguments.of("5. Distributed Lock", (BuyingExecutor) productStockFacade::buyWithDistributedLock)
        );
    }

    @MethodSource("lockType")
    @ParameterizedTest(name = "{0}")
    @DisplayName("Concurrency Control Test")
    void concurrencyControlTest(String lockType, BuyingExecutor buyingExecutor) throws InterruptedException {

        // Given: 제품의 재고가 10개 있을 때,
        Product product = Product.newProduct();
        product.fill(STOCK_QUANTITY);
        product = productRepository.save(product);

        log.info("[{}] Test Start - Product ID: {} / Stock Quantity: {}", lockType, product.getId(), product.getStockQuantity());

        // When: 10명의 사용자가 동시에 제품을 1개씩 구매한다.
        executeConcurrentBuying(product.getId(), buyingExecutor);

        // Then: 재고가 0개여야 한다.
        Product finalProduct = productRepository.findById(product.getId()).orElseThrow();

        log.info("[{}] Test End - Product ID: {} / Stock Quantity: {} (Expected Stock Quantity: 0)", lockType, finalProduct.getId(), finalProduct.getStockQuantity());

        long actualStockQuantity = finalProduct.getStockQuantity();

        assertThat(actualStockQuantity).isEqualTo(0);
    }

    private void executeConcurrentBuying(Integer productId, BuyingExecutor buyStrategy) throws InterruptedException {

        ExecutorService executorService = Executors.newFixedThreadPool(USER_COUNT);

        CountDownLatch startSignal = new CountDownLatch(1);
        CountDownLatch doneSignal = new CountDownLatch(USER_COUNT);

        for (int i = 0; i < USER_COUNT; i++) {

            final Integer userId = i + 1;

            executorService.submit(() -> {
                try {
                    startSignal.await();
                    buyStrategy.buy(userId, productId, UNIT_QUANTITY);
                } catch (InterruptedException e) {
                    log.warn(e.getMessage());
                    Thread.currentThread().interrupt();
                } finally {
                    doneSignal.countDown();
                }
            });
        }

        startSignal.countDown();

        doneSignal.await();

        executorService.shutdown();

    }

}
