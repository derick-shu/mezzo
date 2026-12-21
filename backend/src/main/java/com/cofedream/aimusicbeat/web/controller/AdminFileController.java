package com.cofedream.aimusicbeat.web.controller;

import com.cofedream.aimusicbeat.web.properties.ProjectProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.file.Path;

@RestController
@RequestMapping("/admin/files")
@RequiredArgsConstructor
public class AdminFileController {
    private final ProjectProperties properties;
    @org.springframework.web.bind.annotation.GetMapping
    public ResponseEntity<Resource> file(@RequestParam String path) throws Exception {
        String supplied = path;
        String relative = supplied.startsWith("/") ? supplied.substring(1) : supplied;
        Path root = Path.of(properties.getUploadPath()).toRealPath();
        Path target = root.resolve(relative).normalize();
        if (!target.startsWith(root) || !java.nio.file.Files.isRegularFile(target)) return ResponseEntity.notFound().build();
        Resource resource = new UrlResource(target.toUri());
        String mime = java.nio.file.Files.probeContentType(target);
        MediaType type = mime == null ? MediaType.APPLICATION_OCTET_STREAM : MediaType.parseMediaType(mime);
        return ResponseEntity.ok().header(HttpHeaders.CACHE_CONTROL,"private, no-store").contentType(type).body(resource);
    }
}
