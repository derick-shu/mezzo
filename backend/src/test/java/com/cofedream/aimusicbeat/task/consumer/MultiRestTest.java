package com.cofedream.aimusicbeat.task.consumer;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MultiRestTest {
    @Test
    void aRestCountsAsThePrintedNumberOfMeasures() {
        Map<String, Map<String, Integer>> rests = Map.of("2", Map.of("3", 8));
        assertEquals(8, ImageRecognitionConsumer.measuresAt(rests, 2, 3));
        assertEquals(1, ImageRecognitionConsumer.measuresAt(rests, 2, 4));
        assertEquals(1, ImageRecognitionConsumer.measuresAt(rests, 1, 3));
    }

    @Test
    void missingOrOddValuesCountAsOneMeasure() {
        assertEquals(1, ImageRecognitionConsumer.measuresAt(null, 1, 1));
        assertEquals(1, ImageRecognitionConsumer.measuresAt(Map.of("1", Map.of("1", 0)), 1, 1));
        assertEquals(1, ImageRecognitionConsumer.measuresAt(Map.of("1", Map.of("1", 500)), 1, 1));
    }
}
