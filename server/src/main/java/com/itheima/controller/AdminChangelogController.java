package com.itheima.controller;

import com.itheima.dto.ChangelogSaveDTO;
import com.itheima.dto.ChangelogStatusDTO;
import com.itheima.pojo.Changelog;
import com.itheima.pojo.PageResult;
import com.itheima.pojo.Result;
import com.itheima.service.ChangelogService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/changelogs")
public class AdminChangelogController {

    @Autowired
    private ChangelogService changelogService;

    @GetMapping
    public Result<PageResult<Changelog>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status) {
        page = Math.max(page, 1);
        pageSize = Math.min(Math.max(pageSize, 1), 100);
        return Result.success(changelogService.pageQuery(page, pageSize, keyword, status));
    }

    @GetMapping("/{id}")
    public Result<Changelog> detail(@PathVariable Long id) {
        return Result.success(changelogService.getByIdForAdmin(id));
    }

    @PostMapping
    public Result<Changelog> create(@Valid @RequestBody ChangelogSaveDTO dto) {
        return Result.success(changelogService.create(dto));
    }

    @PutMapping("/{id}")
    public Result<Changelog> update(@PathVariable Long id, @Valid @RequestBody ChangelogSaveDTO dto) {
        return Result.success(changelogService.update(id, dto));
    }

    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(@PathVariable Long id, @Valid @RequestBody ChangelogStatusDTO dto) {
        changelogService.updateStatus(id, dto.getStatus());
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        changelogService.delete(id);
        return Result.success();
    }
}
