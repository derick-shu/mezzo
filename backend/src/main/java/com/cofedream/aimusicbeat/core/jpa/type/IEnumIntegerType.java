package com.cofedream.aimusicbeat.core.jpa.type;

import java.io.Serializable;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;

/**
 * @date : 2024-08-27
 */
public class IEnumIntegerType extends IEnumType {

    @Override
    public int getSqlType() {
        return Types.INTEGER;
    }

    @Override
    protected Serializable getValue(ResultSet rs, int position) throws SQLException {
        return rs.getInt(position);
    }

}
