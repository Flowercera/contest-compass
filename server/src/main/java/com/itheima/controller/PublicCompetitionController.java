package com.itheima.controller;

import com.itheima.pojo.Competition;
import com.itheima.pojo.PageResult;
import com.itheima.pojo.Result;
import com.itheima.service.CompetitionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/public/competitions")
public class PublicCompetitionController {

    @Autowired
    private CompetitionService competitionService;

    @GetMapping
    public Result<PageResult<Competition>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "12") int pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer level,
            @RequestParam(required = false) Integer category,
            @RequestParam(required = false) String sortByDeadline) {

        PageResult<Competition> result = competitionService.getPublicPage(
                page, pageSize, keyword, level, category, sortByDeadline);
        return Result.success(result);
    }

    @GetMapping("/{id}")
    public Result<Competition> getById(@PathVariable Long id) {
        Competition competition = competitionService.getById(id);
        if (competition.getStatus() == null
                || (competition.getStatus() != 1 && competition.getStatus() != 2)) {
            return Result.error("赛事不存在");
        }
        return Result.success(competition);
    }

    @GetMapping("/timeline")
    public Result<List<Competition>> timeline() {
        return Result.success(competitionService.timeline());
    }
}
