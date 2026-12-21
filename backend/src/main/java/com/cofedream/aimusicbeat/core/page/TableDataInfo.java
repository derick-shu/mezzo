package com.cofedream.aimusicbeat.core.page;

import lombok.Getter;
import lombok.Setter;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * Table pagination data object
 */
@Setter
@Getter
public class TableDataInfo<T> implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * Total record count
     */
    private long total;

    /**
     * List data
     */
    private List<T> rows;

    /**
     * Message status code
     */
    private int code;

    /**
     * Message content
     */
    private String msg;

    /**
     * Table data object
     */
    public TableDataInfo() {
    }

    /**
     * Pagination
     *
     * @param list  List data
     * @param total Total record count
     */
    public TableDataInfo(List<T> list, int total) {
        this.rows = list;
        this.total = total;
        this.code = HttpStatus.OK.value();
        this.msg = "Query successful";
    }

    /**
     * Pagination
     *
     * @param page Pagination data
     */
    public TableDataInfo(Page<T> page) {
        this.rows = page.getContent();
        this.total = page.getTotalElements();
        this.code = HttpStatus.OK.value();
        this.msg = "Query successful";
    }

}
