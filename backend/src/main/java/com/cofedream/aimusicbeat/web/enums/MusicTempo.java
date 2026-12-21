package com.cofedream.aimusicbeat.web.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Beat tempo
 *
 * @date : 2025-06-25
 */
@Getter
@RequiredArgsConstructor
public enum MusicTempo {
    PRESTISSIMO("prestissimo", 178, 500),
    VIVACISSIMO("vivacissimo", 141, 150),
    ALLEGRISSIMO("allegrissimo", 151, 167),
    PRESTO("presto", 168, 177),
    VIVACE("vivace", 133, 140),
    ALLEGRO("allegro", 110, 132),
    ALLEGRETTO("allegretto", 98, 109),
    MODERATO("moderato", 86, 97),
    ANDANTINO("andantino", 78, 83),
    ANDANTE("andante", 73, 77),
    ADAGIETTO("adagietto", 66, 69),
    ADAGIO("adagio", 56, 65),
    GRAVE("grave", 20, 40),
    LARGHETTO("larghetto", 51, 55),
    LENTO("lento", 41, 45),
    LARGO("largo", 46, 50),
    LARGHISSIMO("larghissimo", 10, 19),
    MARCIA("lmarcia", 84, 85);  // Assume "lmarcia" means march tempo

    // Getter methods
    @JsonValue
    private final String code;       // Lowercase form of the term
    private final int minBpm;        // Minimum BPM
    private final int maxBpm;        // Maximum BPM

    // Find matching tempo term by BPM
    public static MusicTempo fromBpm(int bpm) {
        for (MusicTempo tempo : values()) {
            if (bpm >= tempo.minBpm && bpm <= tempo.maxBpm) {
                return tempo;
            }
        }
        return null;
    }

    @JsonCreator
    public static MusicTempo fromCode(String code) {
        for (MusicTempo tempo : values()) {
            if (tempo.code.equals(code)) {
                return tempo;
            }
        }
        return null;
    }

}
