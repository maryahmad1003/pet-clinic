package com.petclinic.app.jpa.service;

import java.util.List;
import java.util.function.Supplier;
import org.springframework.data.domain.Page;
import org.springframework.transaction.support.TransactionTemplate;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

/** Runs blocking JPA operations away from the WebFlux event loop. */
abstract class ReactiveJpaService {

    private final TransactionTemplate transactionTemplate;

    protected ReactiveJpaService(TransactionTemplate transactionTemplate) {
        this.transactionTemplate = transactionTemplate;
    }

    protected <T> Mono<T> blocking(Supplier<T> operation) {
        return Mono.fromCallable(() -> transactionTemplate.execute(status -> operation.get())).subscribeOn(Schedulers.boundedElastic());
    }

    protected <T> Flux<T> blockingList(Supplier<List<T>> operation) {
        return blocking(operation).flatMapMany(Flux::fromIterable);
    }

    protected <T> List<T> content(Page<T> page) {
        return page.getContent();
    }
}
