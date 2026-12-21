package com.cofedream.aimusicbeat.core.module;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.databind.module.SimpleModule;
import org.apache.commons.lang3.StringUtils;

import java.io.IOException;
import java.io.Serial;

/**
 * Trim leading and trailing whitespace from String
 *
 * @date 2024-07-19
 */
public class StringTrimModule extends SimpleModule {
	@Serial
	private static final long serialVersionUID = -3366919528008806248L;

	public StringTrimModule() {
		addSerializer(String.class, new JsonSerializer<>() {
			@Override
			public void serialize(String value, JsonGenerator gen, SerializerProvider serializers) throws IOException {
				gen.writeString(StringUtils.trim(value));
			}
		});
		addDeserializer(String.class, new JsonDeserializer<>() {
			@Override
			public String deserialize(JsonParser p, DeserializationContext ctxt) throws IOException {
				return StringUtils.trim(p.getValueAsString());
			}
		});
	}
}
