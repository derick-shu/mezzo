package com.cofedream.aimusicbeat.core.module;

import com.fasterxml.jackson.core.JacksonException;
import com.fasterxml.jackson.core.JsonParseException;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.module.SimpleModule;

import java.io.IOException;
import java.io.Serial;

/**
 * Convert numeric values to boolean
 *
 * @date 2024-07-19
 */
public class NumericBooleanModule extends SimpleModule {
	@Serial
	private static final long serialVersionUID = 896322443111591934L;

	public NumericBooleanModule() {
		addDeserializer(Boolean.class, new JsonDeserializer<Boolean>() {
			@Override
			public Boolean deserialize(JsonParser p, DeserializationContext ctxt) throws IOException, JacksonException {
				try {
					int valueAsInt = p.getValueAsInt();
					return valueAsInt != 0;
				} catch (Exception ignored) {
				}
				throw new JsonParseException(p, "Can not parse boolean value");
			}
		});
	}
}
