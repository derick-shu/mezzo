package com.cofedream.aimusicbeat.web.dto;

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
public class MusicBeatDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 7580624312428037980L;

    /**
     * Sort
     */
    @Positive(message = "Sort must be positive")
    private int sort;

    /**
     * Beats per minute
     */
    @Positive(message = "Bpm must be positive")
    private int bpm;

    /**
     * Beat
     */
    @Positive(message = "Beat must be positive")
    private int beat;

    /**
     * Note
     */
    @Positive(message = "Note must be positive")
    private int note;

    /**
     * Loop count
     */
    @Positive(message = "Loops must be positive")
    private int loops;

    /**
     * Beat accents
     */
    @NotEmpty(message = "Missing beat accents")
    private List<Integer> beatAccents;

}
