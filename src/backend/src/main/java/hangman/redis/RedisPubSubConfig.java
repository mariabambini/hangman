/*
 * Configurações do Pub/Sub do Redis
 * Criado em: 10/12/2026
 */

package hangman.redis;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.SimpleAsyncTaskExecutor;
import org.springframework.core.task.TaskExecutor;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.listener.PatternTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

@Configuration
public class RedisPubSubConfig {

    @Bean
    public ThreadPoolTaskExecutor redisEventDispatchExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(1);
        executor.setMaxPoolSize(1);
        executor.setThreadNamePrefix("redis-pubsub-dispatch-");
        executor.initialize();

        return executor;
    }

    @Bean
    public TaskExecutor redisSubscriptionExecutor() {
        SimpleAsyncTaskExecutor executor = new SimpleAsyncTaskExecutor("redis-pubsub-sub-");
        executor.setVirtualThreads(false);

        return executor;
    }

    @Bean
    public RedisMessageListenerContainer redisMessageListenerContainer(
            RedisConnectionFactory connectionFactory,
            RoomEventSubscriber subscriber,
            @Qualifier("redisEventDispatchExecutor") TaskExecutor dispatchExecutor,
            @Qualifier("redisSubscriptionExecutor") TaskExecutor subscriptionExecutor) {

        RedisMessageListenerContainer container = new RedisMessageListenerContainer();
        container.setConnectionFactory(connectionFactory);
        container.setTaskExecutor(dispatchExecutor);
        container.setSubscriptionExecutor(subscriptionExecutor);
        container.addMessageListener(subscriber, new PatternTopic(RedisKeys.EVENTS_PATTERN));

        return container;
    }
}
