package com.cofedream.aimusicbeat.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.util.List;

/**
 * @date : 2025-06-21
 */
@Data
public class MusicBeatPageDTO {
    /**
     * Page number
     */
    @Positive(message = "Invalid Page No")
    private int page;
    /**
     * Beat list
     */
    @Valid
    @NotEmpty(message = "Missing Beat List")
    private List<MusicBeatDTO> beatList;
}
