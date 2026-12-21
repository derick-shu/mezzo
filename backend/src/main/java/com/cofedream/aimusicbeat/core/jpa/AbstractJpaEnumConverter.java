package com.cofedream.aimusicbeat.core.jpa;

import jakarta.persistence.AttributeConverter;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

public abstract class AbstractJpaEnumConverter<T extends Enum<T>, E> implements AttributeConverter<T, E> {
    private final T[] enums;
    private final Function<T, E> codeToEnum;

    public AbstractJpaEnumConverter(T[] enums, Function<T, E> codeToEnum) {
        this.enums = enums;
        this.codeToEnum = codeToEnum;
    }

    @Override
    public E convertToDatabaseColumn(T attribute) {
        return Optional.ofNullable(attribute)
                .map(codeToEnum)
                .orElse(null);
    }

    @Override
    public T convertToEntityAttribute(E dbData) {
		if (dbData==null){
			return null;
		}
        for (T e : enums) {
            if (Objects.equals(codeToEnum.apply(e), dbData)) {
                return e;
            }
        }
        throw new UnsupportedOperationException();
    }
}
