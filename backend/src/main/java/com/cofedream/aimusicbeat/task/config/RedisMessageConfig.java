package com.cofedream.aimusicbeat.task.config;

import com.cofedream.aimusicbeat.task.constants.ChannelName;
import com.cofedream.aimusicbeat.task.consumer.ImageRecognitionConsumer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.springframework.data.redis.listener.Topic;
import org.springframework.data.redis.listener.adapter.MessageListenerAdapter;

/**
 * Redis message configuration
 * @date : 2025-06-24
 */
@Configuration
public class RedisMessageConfig {
    @Bean
    public RedisMessageListenerContainer container(RedisConnectionFactory connectionFactory,
                                                   MessageListenerAdapter listenerAdapter) {

        RedisMessageListenerContainer container = new RedisMessageListenerContainer();
        container.setConnectionFactory(connectionFactory);
        container.addMessageListener(listenerAdapter, Topic.channel(ChannelName.IMAGE_RECOGNITION));

        return container;
    }

    @Bean
    public MessageListenerAdapter listenerAdapter(ImageRecognitionConsumer receiver) {
        return new MessageListenerAdapter(receiver);
    }

}
