package com.cofedream.aimusicbeat.web.utils;

import com.cofedream.aimusicbeat.core.utils.KeyGenerator;
import com.cofedream.aimusicbeat.web.vo.FileUploadVO;

import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Names for uploaded and generated page images.
 * <p>
 * Page images are served publicly under /static (the app loads them with plain image requests), so a
 * name must not be guessable: the time-based ID alone could be enumerated, hence the random suffix.
 */
public final class FileNames {

    /** Image types accepted for upload; anything else (e.g. .html) could be abused once served publicly. */
    public static final Set<String> IMAGE_EXTENSIONS = Set.of("jpg", "jpeg", "png", "webp");

    /** A stored page path, as returned by the upload endpoints: "/jpg/1766170000001_a1b2c3d4e5_page_1.jpg". */
    private static final Pattern PAGE_PATH = Pattern.compile("^/(jpg|jpeg|png|webp)/[A-Za-z0-9_]+\\.(jpg|jpeg|png|webp)$");

    private FileNames() {
    }

    public static String newId() {
        return KeyGenerator.generateLong(FileUploadVO.class) + "_" + UUID.randomUUID().toString().replace("-", "").substring(0, 10);
    }

    /** Lower-cased extension if it is an allowed image type, otherwise null. */
    public static String imageExtension(String extension) {
        if (extension == null) {
            return null;
        }
        String ext = extension.toLowerCase(Locale.ROOT);
        return IMAGE_EXTENSIONS.contains(ext) ? ext : null;
    }

    public static boolean isPagePath(String path) {
        return path != null && PAGE_PATH.matcher(path).matches();
    }
}
