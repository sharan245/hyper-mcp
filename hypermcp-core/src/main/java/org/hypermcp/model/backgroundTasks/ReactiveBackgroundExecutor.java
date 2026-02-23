package org.hypermcp.model.backgroundTasks;

import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

/**
 * Created by: Sharan MH
 * on: 23/02/26
 */

@Slf4j
public class ReactiveBackgroundExecutor {

    private ReactiveBackgroundExecutor(){

    }

    /**
     * Execute blocking or delayed work in boundedElastic scheduler.
     */
    public static void submit(Runnable task) {

        Mono.fromRunnable(() -> {
                    try {
                        task.run();
                    } catch (Exception e) {
                        log.error("Background task failed", e);
                    }
                })
                .subscribeOn(Schedulers.single())
                .subscribe();
    }
}