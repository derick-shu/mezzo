package com.cofedream.aimusicbeat.web.dto;

import com.cofedream.aimusicbeat.web.enums.MusicAccessType;
import com.cofedream.aimusicbeat.web.enums.MusicType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * @date : 2025-06-21
 */
@Data
public class MusicAddDTO implements Serializable {
    @Serial
    private static final long serialVersionUID = -8717602216571142465L;
    /**
     * Name
     */
    @NotBlank(message = "Missing name")
    private String name;
    /**
     * Score type
     */
    private MusicType type = MusicType.SINGLE;
    /**
     * Access type<br>
     * 1: public<br>
     * 2: private<br>
     * Default 1: public
     */
    private MusicAccessType accessType =MusicAccessType.PUBLIC;
    /**
     * Score
     */
    @NotEmpty(message = "Missing page")
    private List<String> pageList;

}
