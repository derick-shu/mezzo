package com.cofedream.aimusicbeat.web.service;

import com.cofedream.aimusicbeat.core.utils.KeyGenerator;
import com.cofedream.aimusicbeat.task.constants.ChannelName;
import com.cofedream.aimusicbeat.web.domain.AppUser;
import com.cofedream.aimusicbeat.web.domain.UserMusic;
import com.cofedream.aimusicbeat.web.domain.UserMusicBeat;
import com.cofedream.aimusicbeat.web.enums.MusicAccessType;
import com.cofedream.aimusicbeat.web.enums.MusicType;
import com.cofedream.aimusicbeat.web.enums.UserMusicStatus;
import com.cofedream.aimusicbeat.web.properties.ProjectProperties;
import com.cofedream.aimusicbeat.web.repository.AppUserRepository;
import com.cofedream.aimusicbeat.web.repository.UserMusicBeatRepository;
import com.cofedream.aimusicbeat.web.repository.UserMusicRepository;
import com.cofedream.aimusicbeat.web.vo.FileUploadVO;
import lombok.RequiredArgsConstructor;
import org.apache.commons.io.FilenameUtils;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Service
@RequiredArgsConstructor
public class AdminConsoleService {
    private final AppUserRepository users;
    private final UserMusicRepository works;
    private final UserMusicBeatRepository beats;
    private final StringRedisTemplate redis;
    private final ProjectProperties properties;

    public Page<?> users(int page, int size, String q) {
        Page<AppUser> result = users.findByNicknameContainingIgnoreCase(q == null ? "" : q, request(page, size));
        return result.map(u -> Map.of("id", u.getId(), "nickname", u.getNickname() == null ? "" : u.getNickname(),
            "createTime", u.getCreateTime() == null ? "" : u.getCreateTime(), "workCount", works.countByUserIdAndSourceIdIsNull(u.getId())));
    }

    public Page<UserMusic> works(int page, int size, Integer status, Long userId, String q, boolean deleted) {
        PageRequest pageable = request(page, size);
        UserMusicStatus selected = status == null ? null : java.util.Arrays.stream(UserMusicStatus.values()).filter(s -> s.getCode().equals(status)).findFirst().orElseThrow(() -> new IllegalArgumentException("Unknown status"));
        if (userId != null && selected != null && q != null && !q.isBlank()) return works.findByDeletedAndUserIdAndStatusAndNameContainingIgnoreCase(deleted,userId,selected,q,pageable);
        if (userId != null && selected != null) return works.findByDeletedAndUserIdAndStatus(deleted,userId,selected,pageable);
        if (userId != null && q != null && !q.isBlank()) return works.findByDeletedAndUserIdAndNameContainingIgnoreCase(deleted,userId,q,pageable);
        if (userId != null) return works.findByDeletedAndUserId(deleted, userId, pageable);
        if (selected != null && q != null && !q.isBlank()) return works.findByDeletedAndStatusAndNameContainingIgnoreCase(deleted, selected, q, pageable);
        if (selected != null) return works.findByDeletedAndStatus(deleted, selected, pageable);
        if (q != null && !q.isBlank() && !deleted) return works.findByDeletedAndNameContainingIgnoreCase(false, q, pageable);
        return works.findByDeleted(deleted, pageable);
    }

    public Map<String, Object> detail(long id) {
        UserMusic work = works.findById(id).orElseThrow(() -> new IllegalArgumentException("Work not found"));
        AppUser owner = users.findById(work.getUserId()).orElse(null);
        Map<Integer, List<UserMusicBeat>> grouped = new TreeMap<>();
        beats.findByMusicId(id).forEach(b -> grouped.computeIfAbsent(b.getPage(), k -> new ArrayList<>()).add(b));
        return Map.of("work", work, "owner", owner == null ? Map.of() : Map.of("id", owner.getId(), "nickname", owner.getNickname()), "beats", grouped);
    }

    @Transactional(readOnly = true)
    public Page<?> worksView(int page, int size, Integer status, Long userId, String q, boolean deleted) {
        return works(page,size,status,userId,q,deleted).map(w -> {
            AppUser owner = users.findById(w.getUserId()).orElse(null);
            return Map.of("id", w.getId(), "userId", w.getUserId(), "userName", owner == null ? "Unknown" : owner.getNickname(),
                "name", w.getName() == null ? "" : w.getName(), "status", w.getStatus(), "type", w.getType(),
                "accessType", w.getAccessType(), "pageCount", w.getPagePath() == null ? 0 : w.getPagePath().size(),
                "createTime", w.getCreateTime() == null ? "" : w.getCreateTime(), "deleted", Boolean.TRUE.equals(w.getDeleted()));
        });
    }

    @Transactional
    public Long upload(long userId, String name, int type, int accessType, List<MultipartFile> images, MultipartFile pdf) throws IOException {
        if (users.findById(userId).isEmpty()) throw new IllegalArgumentException("Selected App user does not exist");
        if ((pdf == null || pdf.isEmpty()) == (images == null || images.stream().allMatch(MultipartFile::isEmpty)))
            throw new IllegalArgumentException("Upload either one PDF or one or more images");
        Path root = Path.of(properties.getUploadPath()).toAbsolutePath().normalize();
        List<String> pagePaths = new ArrayList<>();
        String pdfPath = null;
        if (pdf != null && !pdf.isEmpty()) {
            Path pdfDir = root.resolve("pdf"); Files.createDirectories(pdfDir);
            Path original = pdfDir.resolve(KeyGenerator.generateLong(FileUploadVO.class) + ".pdf");
            pdf.transferTo(original);
            try (var input = Files.newInputStream(original)) { byte[] signature = input.readNBytes(5); if (!new String(signature, java.nio.charset.StandardCharsets.US_ASCII).equals("%PDF-")) throw new IllegalArgumentException("Invalid PDF file"); }
            pdfPath = "/pdf/" + original.getFileName();
            try (PDDocument doc = Loader.loadPDF(original.toFile())) {
                if (doc.getNumberOfPages() < 1 || doc.getNumberOfPages() > 30) throw new IllegalArgumentException("PDF must contain 1 to 30 pages");
                PDFRenderer renderer = new PDFRenderer(doc);
                Path jpg = root.resolve("jpg"); Files.createDirectories(jpg);
                for (int i=0; i<doc.getNumberOfPages(); i++) {
                    Path image = jpg.resolve(KeyGenerator.generateLong(FileUploadVO.class) + "_page_" + (i+1) + ".jpg");
                    ImageIO.write(renderer.renderImageWithDPI(i, 150), "jpg", image.toFile()); pagePaths.add("/jpg/" + image.getFileName());
                }
            }
        } else {
            if (images.size() > 30) throw new IllegalArgumentException("At most 30 pages are supported");
            for (MultipartFile file : images) {
                if (file.isEmpty()) continue;
                String ext = FilenameUtils.getExtension(file.getOriginalFilename()).toLowerCase();
                if (!List.of("jpg", "jpeg", "png", "webp").contains(ext)) throw new IllegalArgumentException("Only JPG, PNG, and WEBP images are supported");
                String contentType = file.getContentType();
                if (contentType == null || !contentType.toLowerCase().startsWith("image/")) throw new IllegalArgumentException("Invalid image content");
                Path dir = root.resolve(ext); Files.createDirectories(dir);
                Path target = dir.resolve(KeyGenerator.generateLong(FileUploadVO.class) + "_page_" + (pagePaths.size()+1) + "." + ext);
                file.transferTo(target); pagePaths.add("/" + ext + "/" + target.getFileName());
            }
        }
        if (pagePaths.isEmpty()) throw new IllegalArgumentException("No score pages were received");
        UserMusic work = new UserMusic(); work.setUserId(userId); work.setName(name == null || name.isBlank() ? "Web upload" : name.trim());
        work.setType(MusicType.of(type)); work.setAccessType(MusicAccessType.of(accessType)); work.setStatus(UserMusicStatus.PARSING);
        work.setPagePath(pagePaths); work.setOriginalPdfPath(pdfPath); work.setDeleted(false); works.save(work);
        publishAfterCommit(work.getId()); return work.getId();
    }

    @Transactional
    public void retry(long id) {
        UserMusic work = works.findById(id).orElseThrow(() -> new IllegalArgumentException("Work not found"));
        if (!UserMusicStatus.FAILED.equals(work.getStatus())) throw new IllegalArgumentException("Only failed works can be retried");
        work.setStatus(UserMusicStatus.PARSING); work.setParsedPagePath(List.of()); beats.deleteByMusicId(id); works.save(work); publishAfterCommit(id);
    }

    @Transactional public void softDelete(long id) { work(id).setDeleted(true); }
    @Transactional public void restore(long id) { work(id).setDeleted(false); }
    private UserMusic work(long id) { return works.findById(id).orElseThrow(() -> new IllegalArgumentException("Work not found")); }
    private void publishAfterCommit(Long id) { TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() { @Override public void afterCommit() { redis.convertAndSend(ChannelName.IMAGE_RECOGNITION, String.valueOf(id)); } }); }
    private PageRequest request(int page, int size) { return PageRequest.of(Math.max(0,page-1), Math.max(1,Math.min(100,size)), Sort.Direction.DESC,"id"); }
}
