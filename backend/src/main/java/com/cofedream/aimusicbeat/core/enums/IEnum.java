package com.cofedream.aimusicbeat.core.enums;

import com.fasterxml.jackson.annotation.JsonValue;

import java.io.Serializable;
import java.util.Objects;

/**
 * Enum operations
 *
 * @date : 2023-12-01
 */
public interface IEnum {
	@JsonValue
	default Serializable getCode() {
		return this.toString();
	}

	default boolean eq(Serializable code) {
		return Objects.equals(this, code) || getCode() == code || getCode().equals(code);
	}

	@SuppressWarnings("unchecked")
	static <T extends IEnum> T of(IEnum[] enums, Serializable code) {
		for (IEnum i : enums) {
			if (i.eq(code)) {
				return (T) i;
			}
			if (i instanceof Enum<?> e) {
				if (e.name().equals(code.toString())) {
					return (T) e;
				}
			}
		}
		return null;
	}

}
