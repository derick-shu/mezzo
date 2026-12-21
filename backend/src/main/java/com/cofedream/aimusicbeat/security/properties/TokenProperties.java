package com.cofedream.aimusicbeat.security.properties;

import lombok.Getter;
import lombok.Setter;
import org.apache.commons.codec.digest.HmacAlgorithms;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

/**
 * Token properties
 * @date 2024-08-29
 */
@Getter
@Setter
@ConfigurationProperties(prefix = "token")
public class TokenProperties {
	/**
	 * Whether enabled
	 */
	private boolean enable;
	/**
	 * Token header
	 */
	private String header = "Authorization";
	/**
	 * Token secret
	 */
	private SecretKey secret;
	/**
	 * Token validity period (default 30 minutes)
	 */
	private int expireTime = 30;

	public void setSecret(String secret) {
		HmacAlgorithms hmacSha512 = HmacAlgorithms.HMAC_SHA_512;
		this.secret = new SecretKeySpec(secret.getBytes(), hmacSha512.getName());
	}
}
