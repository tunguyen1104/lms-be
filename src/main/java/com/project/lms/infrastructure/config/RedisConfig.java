package com.project.lms.infrastructure.config;

import com.project.lms.modules.communication.application.RedisNotificationSubscriber;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.listener.PatternTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.springframework.data.redis.listener.adapter.MessageListenerAdapter;
import org.springframework.data.redis.repository.configuration.EnableRedisRepositories;
import org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;

@EnableRedisRepositories
@Configuration
@RequiredArgsConstructor
@Log4j2
public class RedisConfig {

    public static final String NOTIFICATION_TOPIC = "notification-topic";

    @Bean
    public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory redisConnectionFactory) {
        RedisTemplate<String, Object> template = new RedisTemplate<>();

        // Set the connection factory, this ensures that RedisTemplate can connect to the redis server
        template.setConnectionFactory(redisConnectionFactory);

        // Redis stores data as binary, so serialization is required
        // StringRedisSerializer ensures that keys are stored as readable UTF-8 strings instead of raw bytes
        template.setKeySerializer(new StringRedisSerializer());
        // Tell redis to store values in JSON format
        // It convert Java object to JSON when persist and back to Java object when retrieve
        template.setValueSerializer(new Jackson2JsonRedisSerializer<>(Object.class));

        // Config when storing hash structure in Redis
        template.setHashKeySerializer(new StringRedisSerializer());
        template.setHashValueSerializer(new Jackson2JsonRedisSerializer<>(Object.class));

        //Ensure the configuration is all set
        template.afterPropertiesSet();
        return template;
    }

    @Bean
    RedisMessageListenerContainer container(RedisConnectionFactory redisConnectionFactory, MessageListenerAdapter listenerAdapter) {
        RedisMessageListenerContainer container = new RedisMessageListenerContainer();
        container.setConnectionFactory(redisConnectionFactory);

        container.addMessageListener(listenerAdapter, new PatternTopic(NOTIFICATION_TOPIC));
        return container;
    }

    @Bean
    MessageListenerAdapter listenerAdapter(RedisNotificationSubscriber subscriber) {
        // Tells Spring: "When a message comes in, call the 'onMessage' method in subscriber"
        return new MessageListenerAdapter(subscriber, "onMessage");
    }

    @Bean
    StringRedisTemplate template(RedisConnectionFactory connectionFactory) {
        return new StringRedisTemplate(connectionFactory);
    }
}