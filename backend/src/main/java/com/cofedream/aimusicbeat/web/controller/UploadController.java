package com.cofedream.aimusicbeat.web.controller;

import com.cofedream.aimusicbeat.web.utils.FileNames;
import com.cofedream.aimusicbeat.core.domain.R;
import com.cofedream.aimusicbeat.web.properties.ProjectProperties;
import com.cofedream.aimusicbeat.web.vo.FileUploadVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.FileUtils;
import org.apache.commons.io.FilenameUtils;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * File upload
 *
 * @date : 2025-06-20
 */
@Slf4j
@RequiredArgsConstructor
@RestController
@RequestMapping("/upload")
public class UploadController {

    private final ProjectProperties projectProperties;

    /**
     * Batch image upload
     */
    @PostMapping("/image/files")
    public R<List<FileUploadVO>> imageFiles(List<MultipartFile> files) {
        try {
            // Upload file path
            String filePath = projectProperties.getUploadPath();
            List<FileUploadVO> voList = new ArrayList<>();
            for (int i = 0; i < files.size(); i++) {
                MultipartFile file = files.get(i);
                String extension = FileNames.imageExtension(FilenameUtils.getExtension(file.getOriginalFilename()));
                if (extension == null) {
                    return R.fail("Only JPG, PNG or WEBP images can be uploaded");
                }
                File newFile = new File(filePath + "/" + extension, genId() + "_page_" + (i + 1) + "." + extension);
                FileUtils.copyToFile(file.getInputStream(), newFile);
                // Upload and return the new file name
                String fileName = newFile.getName();
                String url = "/" + extension + "/" + fileName;
                FileUploadVO vo = new FileUploadVO();
                vo.setFileUrl(url);
                vo.setFilePath(fileName);
                vo.setNewFileName(fileName);
                vo.setOriginalFilename(file.getOriginalFilename());
                voList.add(vo);
            }
            return R.ok(voList);
        } catch (Exception e) {
            return R.fail(e.getMessage());
        }
    }

    /**
     * PDF file upload
     */
    @PostMapping("/pdf/file")
    public R<List<FileUploadVO>> pdfFile(MultipartFile file) {
        File tempFile = null;
        List<FileUploadVO> voList = new ArrayList<>();
        try {
            // Upload file path
            String filePath = projectProperties.getUploadPath();
            tempFile = File.createTempFile("temp", ".pdf");
            FileUtils.copyToFile(file.getInputStream(), tempFile);
            try (PDDocument doc = Loader.loadPDF(tempFile)) {
                PDFRenderer renderer = new PDFRenderer(doc);
                int numberOfPages = doc.getNumberOfPages();
                for (int i = 0; i < numberOfPages; i++) {
                    BufferedImage image = renderer.renderImageWithDPI(i, 150); // DPI is adjustable
                    File newFile = new File(filePath + "/jpg", genId() + String.format("_page_%d.jpg", i + 1));
                    newFile.mkdirs();
                    log.info("Generated image file: {}", newFile.getAbsolutePath());
                    ImageIO.write(image, "jpg", newFile);
                    // Upload and return the new file name
                    String fileName = newFile.getName();
                    String url = "/jpg/" + fileName;
                    FileUploadVO vo = new FileUploadVO();
                    vo.setFileUrl(url);
                    vo.setFilePath(fileName);
                    vo.setNewFileName(fileName);
                    vo.setOriginalFilename(file.getOriginalFilename());
                    voList.add(vo);
                }
            }
        } catch (IOException e) {
            log.error("Failed to upload PDF file", e);
            throw new RuntimeException("Failed to upload PDF file", e);
        } finally {
            if (tempFile != null) {
                // Delete temporary file
                tempFile.delete();
            }
        }
        return R.ok(voList);
    }

    private static String genId() {
        return FileNames.newId();
    }

}
