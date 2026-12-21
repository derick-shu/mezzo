package com.cofedream.aimusicbeat.web.utils;

import lombok.extern.slf4j.Slf4j;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.Base64;

/**
 * Image utilities
 *
 * @date : 2025-06-24
 */
@Slf4j
public class ImageUtils {

    public static String toBase64Image(String filePath) throws IOException {
        String base64Image;
        try (FileInputStream fis = new FileInputStream(filePath);
             ByteArrayOutputStream baos = new ByteArrayOutputStream()) {

            // 1. Read file in chunks (avoid OOM)
            byte[] buffer = new byte[4096]; // 4KB buffer
            int bytesRead;
            while ((bytesRead = fis.read(buffer)) != -1) {
                baos.write(buffer, 0, bytesRead);
            }

            // 2. Convert to Base64
            return Base64.getEncoder().encodeToString(baos.toByteArray());
        } catch (IOException e) {
            throw e;
        }
    }

    public static File fromBase64Image(String base64Image) throws IOException {
        try {
            byte[] imageBytes = Base64.getDecoder().decode(base64Image); // Decode with Base64
            ByteArrayInputStream bis = new ByteArrayInputStream(imageBytes);
            BufferedImage image = ImageIO.read(bis);
            File tempFile = File.createTempFile("music", ".jpg");
            ImageIO.write(image, "jpg", tempFile);
            log.info("tempFile: {}", tempFile.getAbsolutePath());
            return tempFile;
        } catch (IOException e) {
            throw e;
        }
    }

    public static void fromBase64Image(String base64Image, File file) throws IOException {
        try {
            byte[] imageBytes = Base64.getDecoder().decode(base64Image); // Decode with Base64
            ByteArrayInputStream bis = new ByteArrayInputStream(imageBytes);
            BufferedImage image = ImageIO.read(bis);
            ImageIO.write(image, "jpg", file);
        } catch (IOException e) {
            throw e;
        }
    }

}
