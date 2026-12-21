package com.cofedream.aimusicbeat.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * @date : 2025-06-21
 */
@Data
public class MusicEditDTO implements Serializable {
    @Serial
    private static final long serialVersionUID = -8919552913607138905L;
    /**
     * Primary key
     */
    @Positive(message = "Invalid id")
    private long id;

    /**
     * Name
     */
    @NotBlank(message = "Missing name")
    private String name;

    /**
     * Beat page
     */
    @Valid
    @NotEmpty(message = "Missing beat page")
    private List<MusicBeatPageDTO> beatPage;

}
