package edu.concurrency.product;


import lombok.extern.slf4j.Slf4j;
import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;

    @Transactional
    public void buy(Integer userId, Integer productId, int quantity) {

        Product product = productRepository.findById(productId).orElseThrow();

        try {
            Thread.sleep(100);
        } catch (InterruptedException interruptedException) {
            System.out.println(interruptedException.getMessage());
        }

        product.take(quantity);

        productRepository.save(product);

        log.info("User {} bought {} unit(s) of product.", userId, quantity);

    }

    @Transactional
    public void buyWithPessimisticLock(Integer userId, Integer productId, int quantity) {

        log.info("User {} waiting for Pessimistic Lock...", userId);
        Product product = productRepository.findByIdWithPessimisticLock(productId).orElseThrow();
        log.info("User {} acquired Pessimistic Lock", userId);

        try {
            Thread.sleep(100);
        } catch (InterruptedException interruptedException) {
            log.error(interruptedException.getMessage());
        }

        product.take(quantity);

        productRepository.save(product);

        log.info("User {} bought {} unit(s) of product.", userId, quantity);

        log.info("User {} released Pessimistic Lock", userId);

    }

    @Transactional
    public void buyWithOptimisticLock(Integer userId, Integer productId, int quantity) {

        Product product = productRepository.findById(productId).orElseThrow();

        try {
            Thread.sleep(100);
        } catch (InterruptedException interruptedException) {
            log.error(interruptedException.getMessage());
        }

        product.take(quantity);

        productRepository.save(product);

    }
}
