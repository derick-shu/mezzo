package com.cofedream.aimusicbeat.core.jpa.annotations;

import com.cofedream.aimusicbeat.core.jpa.RedisJPAIdGenerator;
import org.hibernate.annotations.IdGeneratorType;

import java.lang.annotation.Retention;
import java.lang.annotation.Target;

import static java.lang.annotation.ElementType.FIELD;
import static java.lang.annotation.ElementType.METHOD;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

/**
 * Redis base ID generator
 * @date 2025-06-20
 */
@IdGeneratorType(RedisJPAIdGenerator.class)
@Retention(RUNTIME)
@Target({METHOD, FIELD})
public @interface RedisBaseIdGenerator {
}
