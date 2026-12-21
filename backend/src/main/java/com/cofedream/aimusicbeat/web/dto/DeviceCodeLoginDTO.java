package com.cofedream.aimusicbeat.web.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * @date 2025-06-20
 */
@Data
public class DeviceCodeLoginDTO {
    /**
     * Device name
     */
    @NotBlank(message = "Missing device name")
    private String deviceName;
    /**
     * Device code
     */
    @NotBlank(message = "Missing device code")
    private String code;

}
