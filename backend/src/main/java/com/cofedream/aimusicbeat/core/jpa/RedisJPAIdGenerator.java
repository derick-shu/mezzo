package com.cofedream.aimusicbeat.core.jpa;

import com.cofedream.aimusicbeat.core.utils.KeyGenerator;
import org.hibernate.engine.spi.SharedSessionContractImplementor;
import org.hibernate.id.IdentifierGenerator;

import java.io.Serial;

/**
 * Generate JPA ID using Redis
 * @date 2024-09-03
 */
public class RedisJPAIdGenerator implements IdentifierGenerator {
    @Serial
    private static final long serialVersionUID = 7564151210423888457L;

    @Override
	public Object generate(SharedSessionContractImplementor session, Object object) {
		return KeyGenerator.generateLong(object.getClass());
	}
}
