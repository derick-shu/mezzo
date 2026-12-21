package com.cofedream.aimusicbeat.core.jpa.type;

import com.cofedream.aimusicbeat.core.enums.IEnum;
import org.hibernate.HibernateException;
import org.hibernate.engine.spi.SharedSessionContractImplementor;
import org.hibernate.usertype.DynamicParameterizedType;
import org.hibernate.usertype.UserType;

import java.io.Serializable;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Objects;
import java.util.Properties;

/**
 * @date : 2024-08-27
 */
public abstract class IEnumType implements UserType<IEnum>, DynamicParameterizedType {

    private Class<IEnum> enumClass;

    @SuppressWarnings("unchecked")
    @Override
    public void setParameterValues(Properties parameters) {
        final ParameterType reader = (ParameterType) parameters.get(PARAMETER_TYPE);
        if (reader != null) {
            enumClass = (Class<IEnum>) reader.getReturnedClass().asSubclass(IEnum.class);
        }
    }

    @Override
    public Class<IEnum> returnedClass() {
        return enumClass;
    }

    //Whether equal; inequality triggers JPA update
    @Override
    public boolean equals(IEnum x, IEnum y) throws HibernateException {
        if (x == null && y == null) {
            return true;
        }
        if (x == null || y == null) {
            return false;
        }
        return x.equals(y) || Objects.equals(x.getCode(), y.getCode());
    }

    @Override
    public int hashCode(IEnum x) throws HibernateException {
        return x == null ? 0 : x.hashCode();
    }

    //Return enum
    @Override
    public IEnum nullSafeGet(ResultSet rs, int position, SharedSessionContractImplementor session, Object owner) throws SQLException {
        Serializable value = getValue(rs, position);
        // Object value = rs.getObject(position);
        // if (!(value instanceof Enum<?>)) {
        //     return null;
        // }
        for (IEnum object : enumClass.getEnumConstants()) {
            if (object.eq(value)) {
                return object;
            }
        }
        throw new RuntimeException(String.format("Unknown name value [%s] for enum class [%s]", value, enumClass.getName()));
    }

    //Persist enum value
    @Override
    public void nullSafeSet(PreparedStatement st, IEnum value, int index, SharedSessionContractImplementor session) throws SQLException {
        if (value == null) {
            st.setNull(index, getSqlType());
        } else {
            st.setObject(index, value.getCode());
        }
    }

    @Override
    public IEnum deepCopy(IEnum value) throws HibernateException {
        return value;
    }

    @Override
    public boolean isMutable() {
        return false;
    }

    @Override
    public Serializable disassemble(IEnum value) throws HibernateException {
        return (Serializable) value;
    }

    @Override
    public IEnum assemble(Serializable cached, Object owner) {
        return ((IEnum) cached);
    }

    @Override
    public IEnum replace(IEnum detached, IEnum managed, Object owner) {
        return detached;
    }

    //

    protected abstract Serializable getValue(ResultSet rs, int position) throws SQLException;

}
