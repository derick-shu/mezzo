package com.cofedream.aimusicbeat.core.p6spy;

import com.p6spy.engine.spy.appender.MessageFormattingStrategy;
import org.apache.commons.lang3.StringUtils;

/**
 * P6Spy log formatting
 */
public class P6SpyLogger implements MessageFormattingStrategy {

    @Override
    public String formatMessage(int connectionId, String now, long elapsed, String category, String prepared, String sql, String url) {
        if (StringUtils.isBlank(sql)) {
            return "[ " + now + " ] --- | took " + elapsed + "ms | " + category;
        }
        return "[ " + now + " ] --- | took " + elapsed + "ms | " + category + " | connection " + connectionId + "\n "
               + sql + ";";
    }
}
