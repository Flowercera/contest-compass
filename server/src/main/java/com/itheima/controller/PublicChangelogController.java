package com.itheima.controller;

import com.itheima.pojo.Changelog;
import com.itheima.pojo.Result;
import com.itheima.service.ChangelogService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/public/changelogs")
public class PublicChangelogController {

    @Autowired
    private ChangelogService changelogService;

    @GetMapping
    public Result<List<Changelog>> list() {
        return Result.success(changelogService.listPublished());
    }
}
