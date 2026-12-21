package com.cofedream.aimusicbeat.web.utils;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FileNamesTest {

    @Test
    void onlyImageExtensionsAreAccepted() {
        assertEquals("jpg", FileNames.imageExtension("JPG"));
        assertEquals("png", FileNames.imageExtension("png"));
        assertNull(FileNames.imageExtension("html"));
        assertNull(FileNames.imageExtension("svg"));
        assertNull(FileNames.imageExtension(""));
        assertNull(FileNames.imageExtension(null));
    }

    @Test
    void pagePathsMustLookLikeUploads() {
        assertTrue(FileNames.isPagePath("/jpg/1766170000001_a1b2c3d4e5_page_1.jpg"));
        assertTrue(FileNames.isPagePath("/png/1766170000001_page_2.png"));
        assertFalse(FileNames.isPagePath("/jpg/../../etc/passwd"));
        assertFalse(FileNames.isPagePath("/html/1_page_1.html"));
        assertFalse(FileNames.isPagePath("jpg/1_page_1.jpg"));
        assertFalse(FileNames.isPagePath(null));
    }
}
