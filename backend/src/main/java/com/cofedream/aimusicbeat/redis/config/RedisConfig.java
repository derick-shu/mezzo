package com.cofedream.aimusicbeat.redis.config;

import com.cofedream.aimusicbeat.core.utils.JsonUtils;
import com.cofedream.aimusicbeat.redis.RedisCache;
import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.fasterxml.jackson.annotation.PropertyAccessor;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;

/**
 * Redis configuration
 *
 * @author ruoyi
 */
@Configuration
public class RedisConfig {

    @Resource
    private RedisTemplate<Object, Object> redisTemplate;

    /**
     * Reconfigure RedisTemplate
     */
    @PostConstruct
    public void redisTemplateReset() {
        StringRedisSerializer keySerializer = new StringRedisSerializer();
        ObjectMapper objectMapper = JsonUtils.MAPPER.copy();
        objectMapper.setVisibility(PropertyAccessor.ALL, JsonAutoDetect.Visibility.ANY);
        objectMapper.activateDefaultTyping(objectMapper.getPolymorphicTypeValidator(), ObjectMapper.DefaultTyping.NON_FINAL, JsonTypeInfo.As.PROPERTY);
        GenericJackson2JsonRedisSerializer valueSerializer = new GenericJackson2JsonRedisSerializer(objectMapper);
        // Use StringRedisSerializer to serialize and deserialize Redis key values
        redisTemplate.setKeySerializer(keySerializer);
        redisTemplate.setValueSerializer(valueSerializer);

        // Hash keys also use StringRedisSerializer
        redisTemplate.setHashKeySerializer(keySerializer);
        redisTemplate.setHashValueSerializer(valueSerializer);

        redisTemplate.afterPropertiesSet();
    }

    @Bean
    public RedisCache redisCache() {
        return new RedisCache();
    }

}
