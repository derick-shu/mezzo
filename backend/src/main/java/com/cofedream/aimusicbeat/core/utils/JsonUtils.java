package com.cofedream.aimusicbeat.core.utils;

import com.cofedream.aimusicbeat.core.module.NumericBooleanModule;
import com.cofedream.aimusicbeat.core.module.StringTrimModule;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import lombok.experimental.UtilityClass;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ArrayUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.boot.autoconfigure.jackson.JacksonProperties;

import java.io.IOException;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * JSON utility class
 * @date 2021-07-02
 */
@Slf4j
@UtilityClass
public class JsonUtils {

	public static final ObjectMapper MAPPER;

    static {
        JsonMapper.Builder builder = JsonMapper.builder();
        try {
            JacksonProperties properties = SpringUtils.getBean(JacksonProperties.class);
            if (properties.getDateFormat() != null) {
                builder.defaultDateFormat(new SimpleDateFormat(properties.getDateFormat()));
            }
            if (properties.getTimeZone() != null) {
                builder.defaultTimeZone(properties.getTimeZone());
            }
            configureDeserializationFeature(builder, properties.getDeserialization());
            configureSerializationFeature(builder, properties.getSerialization());
        } catch (Exception ignore) {
        }
        MAPPER = builder
            .addModule(new JavaTimeModule())
            .addModule(new StringTrimModule())
            .addModule(new NumericBooleanModule())
            .build();
    }

    private static void configureDeserializationFeature(JsonMapper.Builder builder, Map<DeserializationFeature, Boolean> features) {
        features.forEach((feature, value) -> {
            if (value != null) {
                builder.configure(feature, value);
            }
        });
    }

    private static void configureSerializationFeature(JsonMapper.Builder builder, Map<SerializationFeature, Boolean> features) {
        features.forEach((feature, value) -> {
            if (value != null) {
                builder.configure(feature, value);
            }
        });
    }

	public static String toJson(Object obj) {
		if (obj == null) {
			return "";
		}
		try {
			return MAPPER.writeValueAsString(obj);
		} catch (JsonProcessingException e) {
			log.error("ObjectToJson exception", e);
			return "";
		}
	}

	/**
	 * Convert JSON object to specified type
	 */
	public static <T> T toObject(String json, Class<T> clazz) {
		if (StringUtils.isBlank(json) || clazz == null) {
			return null;
		}
		try {
			return MAPPER.readValue(json, clazz);
		} catch (IOException e) {
			log.error("JsonToObject exception, json:{}", json, e);
			return null;
		}
	}

	/**
	 * Convert JSON object to specified type
	 */
	public static <T> T toObject(byte[] json, Class<T> clazz) {
		if (ArrayUtils.isEmpty(json) || clazz == null) {
			return null;
		}
		try {
			return MAPPER.readValue(json, clazz);
		} catch (IOException e) {
			log.error("toObject exception, json:`{}`", json, e);
			return null;
		}
	}

	/**
	 * Convert JSON object to specified type
	 */
	public static <T> T toObject(String json, TypeReference<T> type) {
		if (StringUtils.isBlank(json) || type == null) {
			return null;
		}
		try {
			return MAPPER.readValue(json, type);
		} catch (IOException e) {
			log.error("JsonToObject exception, json:{}", json, e);
			return null;
		}
	}

	/**
	 * Convert JSON data to list
	 */
	public static <T> List<T> toList(String json, TypeReference<List<T>> type) {
		if (StringUtils.isBlank(json) || type == null) {
			return new ArrayList<>(0);
		}
		try {
			return MAPPER.readValue(json, type);
		} catch (IOException e) {
			log.error("JsonToList parse/convert exception, json:{}", json, e);
			return new ArrayList<>(0);
		}
	}

	/**
	 * Convert JSON data to list
	 */
	public static <T> List<T> toList(String json, final Class<T> clazz) {
		return toList(json, new TypeReference<List<T>>() {
			@Override
			public Type getType() {
				return new ParameterizedType() {
					@Override
					public Type[] getActualTypeArguments() {
						return new Type[]{clazz};
					}

					@Override
					public Type getRawType() {
						return List.class;
					}

					@Override
					public Type getOwnerType() {
						return null;
					}
				};
			}
		});
	}

}
