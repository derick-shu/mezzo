package com.cofedream.aimusicbeat.utils;

import com.cofedream.aimusicbeat.core.utils.JsonUtils;
import com.cofedream.aimusicbeat.web.utils.ImageUtils;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestTemplate;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * @date : 2025-06-24
 */
@Slf4j
public class ImageRecognitionUtilsTest {

    private static final RestTemplate restTemplate = new RestTemplate();

    @Test
    @Disabled("Manual check: needs a running recognition server and a local score image")
    void test1() throws IOException {
        String fileUrl = "../recognition/samples/grand-staff-piano.png";
        // BufferedImage read = ImageIO.read(new File(fileUrl));
        String base64Image = ImageUtils.toBase64Image(fileUrl);
        String url = "http://127.0.0.1:6000/RunImage";
        Map<String, Object> req = new HashMap<>();
        req.put("page", "3");
        req.put("Image", base64Image);
        // log.info("req: {}", req);
        String s = restTemplate.postForObject(url, req, String.class);
        // log.info("result: {}", s);
        Res object = JsonUtils.toObject(s, Res.class);
        File tempFile = ImageUtils.fromBase64Image(object.getImg());
        object.setImg(null);
        log.info("{}", object);
        tempFile.deleteOnExit();
    }

    @NoArgsConstructor
    @Data
    private static class Res {

        @JsonProperty("Res")
        private ResDTO res;
        @JsonProperty("img")
        private String img;
        @JsonProperty("page")
        private String page;
        @JsonProperty("size")
        private Integer size;

        @NoArgsConstructor
        @Data
        public static class ResDTO {
            @JsonProperty("beat")
            private Map<String, Map<String, String>> beat;
            @JsonProperty("velocity")
            private String velocity;

        }
    }
}
