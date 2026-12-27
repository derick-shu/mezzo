package com.cofedream.aimusicbeat.task.consumer;

import com.cofedream.aimusicbeat.core.utils.JsonUtils;
import com.cofedream.aimusicbeat.web.domain.UserMusic;
import com.cofedream.aimusicbeat.web.domain.UserMusicBeat;
import com.cofedream.aimusicbeat.web.enums.MusicTempo;
import com.cofedream.aimusicbeat.web.enums.MusicType;
import com.cofedream.aimusicbeat.web.enums.UserMusicStatus;
import com.cofedream.aimusicbeat.web.properties.ProjectProperties;
import com.cofedream.aimusicbeat.web.repository.UserMusicBeatRepository;
import com.cofedream.aimusicbeat.web.repository.UserMusicRepository;
import com.cofedream.aimusicbeat.web.utils.FileNames;
import com.cofedream.aimusicbeat.web.utils.ImageUtils;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.annotation.PreDestroy;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.io.File;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;


/**
 * Image recognition consumer
 *
 * @date : 2025-06-24
 */
@Slf4j
@RequiredArgsConstructor
@Component
public class ImageRecognitionConsumer {
    /**
     * Image recognition service URL
     */
    @Value("${imageRec.serverUrl}")
    private String recServerUrl;


    private static final RestTemplate restTemplate = new RestTemplate();

    private final ProjectProperties projectProperties;

    private final UserMusicRepository userMusicRepository;
    private final UserMusicBeatRepository userMusicBeatRepository;

    private ExecutorService threadPool = Executors.newSingleThreadExecutor();

    // private final BlockingQueue<Runnable> taskQueue = new LinkedBlockingQueue<>(100); // Bounded queue to prevent OOM
    // private ExecutorService threadPool;
    // @PostConstruct
    // public void initThreadPool() {
    //     // Custom thread pool params (core=CPU*2, max=core*4)
    //     int corePoolSize = Runtime.getRuntime().availableProcessors() * 2;
    //     int maxPoolSize = corePoolSize * 4;
    //
    //     threadPool = new ThreadPoolExecutor(
    //         corePoolSize,
    //         maxPoolSize,
    //         60L, TimeUnit.SECONDS, // Idle thread keep-alive time
    //         taskQueue,
    //         new ThreadPoolExecutor.CallerRunsPolicy() // Caller runs when queue is full
    //     );
    //     log.info("Thread pool initialized: core={}, max={}", corePoolSize, maxPoolSize);
    // }

    @PreDestroy
    public void shutdown() {
        if (threadPool != null) {
            threadPool.shutdown(); // Stop accepting new tasks
            try {
                // Wait for remaining tasks to finish (30s timeout)
                if (!threadPool.awaitTermination(30, TimeUnit.SECONDS)) {
                    threadPool.shutdownNow(); // Force shutdown
                }
            } catch (InterruptedException e) {
                threadPool.shutdownNow();
                Thread.currentThread().interrupt();
            }
            log.info("Thread pool shutdown completed");
        }
    }

    /**
     * Redis Pub/Sub only delivers to listeners that are connected at that moment, so a score whose
     * message was missed (backend restarted mid-job, Redis hiccup) would stay "parsing" forever.
     * On startup, queue every score that is still parsing.
     */
    @EventListener(ApplicationReadyEvent.class)
    public void requeueUnfinished() {
        List<UserMusic> stuck = userMusicRepository.findByStatusAndDeletedFalse(UserMusicStatus.PARSING);
        if (!stuck.isEmpty()) {
            log.info("Re-queueing {} scores still in PARSING state", stuck.size());
            stuck.forEach(music -> handleMessage(String.valueOf(music.getId())));
        }
    }

    public void handleMessage(String message) {
        // Submit task to thread pool (non-blocking)
        threadPool.submit(() -> processMessage(message));
        log.debug("Task submitted for message: {}", message);
    }

    private void processMessage(String message) {
        log.info("Processing message: {}", message);
        String filePath = projectProperties.getUploadPath();
        Long musicId = Long.valueOf(message);
        userMusicRepository.findById(musicId).ifPresent(userMusic -> {
            // Parse image
            if (UserMusicStatus.PARSE_COMPLETED.equals(userMusic.getStatus())) {
                log.info("User music {} has been parsing.", musicId);
                return;
            }

            // Default success
            List<String> pasePage = new ArrayList<>();
            userMusic.setStatus(UserMusicStatus.PARSE_COMPLETED);
            userMusic.setParsedPagePath(pasePage);
            List<UserMusicBeat> userMusicBeatList = new ArrayList<>();
            try {
                int beat = 4; // Default to 4
                int note = 4; // Default to 4
                MusicTempo activeTempo = null;
                Integer activeBpm = null;
                if (userMusic.getPagePath() == null || userMusic.getPagePath().isEmpty()) {
                    throw new IllegalStateException("No source pages were uploaded");
                }
                for (int i = 0; i < userMusic.getPagePath().size(); i++) {
                    List<UserMusicBeat> temp = new ArrayList<>();
                    String pagePath = userMusic.getPagePath().get(i);
                    log.info("parse music {} page {}", musicId, pagePath);
                    String fileFullPath = filePath + pagePath;
                    int page = i + 1;
                    File newFile = new File(filePath + "/jpg", FileNames.newId() + "_parsed_page_" + page + ".jpg");
                    try {
                        String base64Image = ImageUtils.toBase64Image(fileFullPath);
                        // Execute parsing. The model is chosen per request: "dual" = grand staff (measures
                        // across the whole system), "single" = one staff per line. A missing type means single,
                        // the database default.
                        Map<String, Object> runImageData = new HashMap<>();
                        runImageData.put("page", page);
                        runImageData.put("Image", base64Image);
                        runImageData.put("Model", MusicType.DUAL.equals(userMusic.getType()) ? "dual" : "single");
                        String s = restTemplate.postForObject(recServerUrl + "/RunImage", runImageData, String.class);
                        // log.info("resp: {}", s);
                        Res object = JsonUtils.toObject(s, Res.class);
                        Res.ResDTO res = object.getRes();
                        if (res == null) {
                            throw new IllegalStateException("Recognition service returned no result");
                        }
                        MusicTempo detectedTempo = res.getVelocity();
                        if (detectedTempo != null) {
                            activeTempo = detectedTempo;
                            activeBpm = detectedTempo.getMinBpm();
                        }
                        Integer recognizedBpm = res.getBpm();
                        if (recognizedBpm != null && recognizedBpm >= 10 && recognizedBpm <= 300) {
                            activeBpm = recognizedBpm;
                        }
                        Map<String, Map<String, String>> beatMap = res.getBeat();
                        log.info("beatMap:{}", JsonUtils.toJson(beatMap));
                        if (beatMap == null || beatMap.isEmpty()) {
                            throw new IllegalStateException("No staff systems detected on page " + page);
                        }
                        int pageBpm = activeBpm != null
                            ? activeBpm
                            : activeTempo != null ? activeTempo.getMinBpm() : 60;
                        if (recognizedBpm == null && activeTempo == null) {
                            log.warn("Music {} page {} has no readable tempo; using 60 BPM practice default", musicId, page);
                        }
                        for (int j = 1; ; j++) {
                            // Row
                            if (!beatMap.containsKey(String.valueOf(j))) {
                                break;
                            }
                            Map<String, String> subBeatMap = beatMap.get(String.valueOf(j));
                            for (int k = 1; ; k++) {
                                // Column
                                if (!subBeatMap.containsKey(String.valueOf(k))) {
                                    break;
                                }
                                String bnStr = subBeatMap.get(String.valueOf(k));
                                if (StringUtils.isNotBlank(bnStr)) {
                                    String[] arr = bnStr.split("-");
                                    beat = Integer.parseInt(arr[0]);
                                    note = Integer.parseInt(arr[1]);
                                }
                                UserMusicBeat musicBeat = new UserMusicBeat();
                                musicBeat.setMusicId(userMusic.getId());
                                musicBeat.setPage(page);
                                // musicBeat.setSort(0L);
                                musicBeat.setBpm(pageBpm);
                                musicBeat.setBeat(beat);
                                musicBeat.setNote(note);
                                musicBeat.setLoops(measuresAt(res.getRests(), j, k));
                                List<Integer> beatAccents = new ArrayList<>(Collections.nCopies(beat, 1));
                                if (beat > 0) {
                                    beatAccents.set(0, 0); // First note is strong accent
                                }
                                musicBeat.setBeatAccents(beatAccents);
                                temp.add(musicBeat);
                            }
                        }
                        ImageUtils.fromBase64Image(object.getImg(), newFile);
                        if (!newFile.isFile()) {
                            throw new IllegalStateException("Recognition preview image was not written");
                        }
                        pasePage.add("/jpg/" + newFile.getName());
                    } catch (Exception e) {
                        log.error("Failed to parse image: {}", pagePath, e);
                        userMusic.setStatus(UserMusicStatus.FAILED);
                        break;
                    }
                    List<UserMusicBeat> userMusicBeatPage = new ArrayList<>();
                    UserMusicBeat pre = null;
                    for (UserMusicBeat musicBeat : temp) {
                        if (pre == null) {
                            pre = musicBeat;
                            userMusicBeatPage.add(pre);
                        } else {
                            if (pre.getBpm() == musicBeat.getBpm()
                                && pre.getBeat() == musicBeat.getBeat()
                                && pre.getNote() == musicBeat.getNote()) {
                                // Consecutive notes
                                pre.setLoops(pre.getLoops() + musicBeat.getLoops());
                            } else {
                                pre = musicBeat;
                                userMusicBeatPage.add(pre);
                            }
                        }
                    }
                    log.info("userMusicBeatPage:{}", JsonUtils.toJson(userMusicBeatPage));
                    userMusicBeatList.addAll(userMusicBeatPage);
                }
                for (int sort = 0; sort < userMusicBeatList.size(); sort++) {
                    userMusicBeatList.get(sort).setSort(sort + 1);
                }
            } catch (Exception e) {
                log.error("Failed to parse music: {}", musicId, e);
                userMusic.setStatus(UserMusicStatus.FAILED);
            }
            if (UserMusicStatus.FAILED.equals(userMusic.getStatus())) {
                userMusicBeatRepository.deleteByMusicId(userMusic.getId());
            } else {
                userMusicBeatRepository.deleteByMusicId(userMusic.getId());
                userMusicBeatRepository.saveAll(userMusicBeatList);
            }
            userMusic.setParsedPagePath(pasePage);
            userMusicRepository.save(userMusic);
        });
    }

    /**
     * How many measures one detected measure stands for: the number printed above a multi-measure rest,
     * or 1 for an ordinary measure.
     */
    static int measuresAt(Map<String, Map<String, Integer>> rests, int line, int measure) {
        Map<String, Integer> row = rests == null ? null : rests.get(String.valueOf(line));
        Integer count = row == null ? null : row.get(String.valueOf(measure));
        return count == null || count < 1 || count > 99 ? 1 : count;
    }

    @NoArgsConstructor
    @Data
    private static class Res {

        @JsonProperty("Res")
        private ResDTO res;
        @JsonProperty("img")
        private String img;
        @JsonProperty("page")
        private Integer page;
        @JsonProperty("size")
        private Integer size;

        @NoArgsConstructor
        @Data
        public static class ResDTO {
            @JsonProperty("beat")
            private Map<String, Map<String, String>> beat;
            /** Multi-measure rests: line -> measure -> how many measures it stands for. */
            @JsonProperty("rests")
            private Map<String, Map<String, Integer>> rests;
            @JsonProperty("velocity")
            private MusicTempo velocity;
            @JsonProperty("bpm")
            private Integer bpm;

        }
    }
}
