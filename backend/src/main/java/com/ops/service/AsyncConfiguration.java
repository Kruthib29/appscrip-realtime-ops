package com.ops.service;
import org.springframework.context.annotation.*;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import java.util.concurrent.Executor;
@Configuration
public class AsyncConfiguration {
    @Bean("applicationExecutor")
    public Executor applicationExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(4); executor.setMaxPoolSize(8);
        executor.setQueueCapacity(1000); executor.setThreadNamePrefix("evaluation-");
        executor.initialize(); return executor;
    }
    @Bean("streamExecutor")
    public Executor streamExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(1); executor.setMaxPoolSize(1);
        executor.setThreadNamePrefix("stream-");
        executor.initialize(); return executor;
    }
}
