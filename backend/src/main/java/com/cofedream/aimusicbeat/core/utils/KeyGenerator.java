package com.cofedream.aimusicbeat.core.utils;

import lombok.experimental.UtilityClass;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.time.DateFormatUtils;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.support.atomic.RedisAtomicLong;

import java.io.Serializable;
import java.time.Duration;
import java.util.Date;
import java.util.Objects;

/**
 * Unique ID generator
 * @date 2023-01-07
 */
@UtilityClass
public class KeyGenerator {

	private static final String I_KEY_PREFIX = "Key:generator:";
	private static final Duration KEY_TIMEOUT = Duration.ofMinutes(1);

	private StringRedisTemplate redisTemplate() {
		return SpringUtils.getBean(StringRedisTemplate.class);
	}

	public static String generate(String prefix, String place, Serializable... keys) {
		if (StringUtils.isBlank(prefix)) {
			return null;
		}
		if (keys == null) {
			return prefix;
		}
		StringBuilder sb = new StringBuilder();
		for (Serializable key : keys) {
			sb.append(Objects.toString(key, place)).append(",");
		}
		if (StringUtils.isEmpty(sb)) {
			return prefix;
		} else {
			sb.setLength(sb.length() - 1);
			sb.insert(0, "<");
			sb.insert(0, prefix);
			sb.append(">");
			return sb.toString();
		}
	}

	/**
	 * Generate primary key, 13 digits<br/>
	 * 10-digit second-level timestamp + 3-digit sequence
	 */
	public static Long generateLong(Class<?> clazz) {
		String bizKey = clazz.getName();
		long currentSeconds = System.currentTimeMillis() / 1000L;
		RedisAtomicLong aLong = new RedisAtomicLong(I_KEY_PREFIX + bizKey + ":" + currentSeconds, Objects.requireNonNull(redisTemplate().getConnectionFactory()));
		aLong.expire(KEY_TIMEOUT);
		long incr = aLong.incrementAndGet();
		return Long.parseLong(String.format("%d%03d", currentSeconds, incr));
	}

	/**
	 * Generate date order number, 20 digits<br/>
	 * yyyyMMddHHmmssSSS + 3-digit sequence
	 */
	public static String generateDateFormat(String key) {
		String timeStr = DateFormatUtils.format(new Date(), "yyyyMMdd");
		RedisAtomicLong increment = new RedisAtomicLong(I_KEY_PREFIX + key + ":" + timeStr, Objects.requireNonNull(redisTemplate().getConnectionFactory()));
		increment.expire(KEY_TIMEOUT);
		return timeStr + String.format("%012d", increment.incrementAndGet());
	}

	/**
	 * Generate date order number, 20 digits<br/>
	 * yyyyMMddHHmmss + 6-digit sequence
	 */
	public static String generateDateTimeFormat(String key) {
		String timeStr = DateFormatUtils.format(new Date(), "yyyyMMddHHmmss");
		RedisAtomicLong increment = new RedisAtomicLong(I_KEY_PREFIX + key + ":" + timeStr, Objects.requireNonNull(redisTemplate().getConnectionFactory()));
		increment.expire(KEY_TIMEOUT);
		return timeStr + String.format("%06d", increment.incrementAndGet());
	}

	/**
	 * Generate date order number, 20 digits<br/>
	 * yyyyMMddHHmmssSSS + 3-digit sequence
	 */
	public static String generateDateTimeFormat(Class<?> clazz) {
		return generateDateTimeFormat(clazz.getName());
	}
}
