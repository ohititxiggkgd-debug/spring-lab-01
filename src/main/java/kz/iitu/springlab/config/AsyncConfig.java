package kz.iitu.springlab.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Lab 13: @Async runs on the executor configured by spring.task.execution (async-1..async-8),
 * @Scheduled on the scheduler configured by spring.task.scheduling (sched-1).
 */
@Configuration
@EnableAsync
@EnableScheduling
class AsyncConfig {
}
