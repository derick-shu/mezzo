package com.cofedream.aimusicbeat.web.vo;

import lombok.Getter;
import lombok.Setter;

/**
 * @date : 2024-10-19
 */
@Getter
@Setter
public class FileUploadVO {
    /**
     * File access URL
     */
    private String fileUrl;
    /**
     * File relative path
     */
    private String filePath;
    /**
     * New file name
     */
    private String newFileName;
    /**
     * Original file name
     */
    private String originalFilename;
}
