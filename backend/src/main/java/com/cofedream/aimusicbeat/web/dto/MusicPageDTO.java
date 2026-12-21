package com.cofedream.aimusicbeat.web.dto;

import lombok.Data;

import java.util.List;

/**
 * @date : 2025-06-21
 */
@Data
public class MusicPageDTO {
    /**
     * Page number
     */
    private int pageNum;
    /**
     * Page size
     */
    private int pageSize;
    /**
     * Type
     * 1. Publisher name
     * 2. Score name
     */
    private Integer type;
    /**
     * Keyword
     */
    private String keywork;
}
