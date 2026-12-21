package com.cofedream.aimusicbeat.web.controller;

import com.cofedream.aimusicbeat.core.domain.R;
import com.cofedream.aimusicbeat.core.page.TableDataInfo;
import com.cofedream.aimusicbeat.web.domain.UserMusic;
import com.cofedream.aimusicbeat.web.service.AdminConsoleService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminConsoleController {
    private final AdminConsoleService service;

    @GetMapping("/users")
    public TableDataInfo<?> users(@RequestParam(defaultValue="1") int page, @RequestParam(defaultValue="20") int size, @RequestParam(defaultValue="") String q) {
        return table(service.users(page,size,q));
    }
    @GetMapping("/works")
    public TableDataInfo<?> works(@RequestParam(defaultValue="1") int page, @RequestParam(defaultValue="20") int size,
          @RequestParam(required=false) Integer status, @RequestParam(required=false) Long userId, @RequestParam(defaultValue="") String q,
          @RequestParam(defaultValue="false") boolean deleted) { return table(service.worksView(page,size,status,userId,q,deleted)); }
    @GetMapping("/works/{id}") public R<Map<String,Object>> detail(@PathVariable long id) { return R.ok(service.detail(id)); }
    @PostMapping(value="/works", consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
    public R<Long> upload(@RequestParam long userId, @RequestParam String name, @RequestParam(defaultValue="1") int type,
       @RequestParam(defaultValue="2") int accessType, @RequestParam(required=false) List<MultipartFile> images,
       @RequestPart(required=false) MultipartFile pdf) throws Exception { return R.ok(service.upload(userId,name,type,accessType,images,pdf)); }
    @PostMapping("/works/{id}/retry") public R<Void> retry(@PathVariable long id) { service.retry(id); return R.ok(); }
    @DeleteMapping("/works/{id}") public R<Void> delete(@PathVariable long id) { service.softDelete(id); return R.ok(); }
    @PostMapping("/works/{id}/restore") public R<Void> restore(@PathVariable long id) { service.restore(id); return R.ok(); }
    private <T> TableDataInfo<T> table(Page<T> page) { return new TableDataInfo<>(page); }
}
