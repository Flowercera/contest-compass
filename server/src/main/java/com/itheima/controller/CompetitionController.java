package com.itheima.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.itheima.dto.CompetitionSaveDTO;
import com.itheima.dto.CompetitionStatusDTO;
import com.itheima.pojo.Competition;
import com.itheima.pojo.PageResult;
import com.itheima.pojo.Result;
import com.itheima.service.CompetitionService;
import com.itheima.exception.BusinessException;
import java.util.Set;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/competitions")
public class CompetitionController {

    @Autowired
    private CompetitionService competitionService;

    private static final Set<Integer> EDITABLE_STATUS = Set.of(0);

    @GetMapping
    public Result<PageResult<Competition>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "12") int pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer level,
            @RequestParam(required = false) Integer category,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String sortByDeadline) {

        IPage<Competition> result = competitionService.pageQuery(
                page, pageSize, keyword, level, category, status, sortByDeadline);
        return Result.success(PageResult.of(result.getTotal(), result.getRecords()));
    }

    @GetMapping("/{id}")
    public Result<Competition> getById(@PathVariable Long id) {
        return Result.success(competitionService.getById(id));
    }

    @PostMapping
    public Result<Competition> create(@Valid @RequestBody CompetitionSaveDTO dto,
                                       HttpServletRequest request) {
        Long adminId = (Long) request.getAttribute("adminId");
        Competition competition = competitionService.create(dto, adminId);
        return Result.success(competition);
    }

    @PutMapping("/{id}")
    public Result<Competition> update(@PathVariable Long id,
                                       @Valid @RequestBody CompetitionSaveDTO dto) {
        Competition existing = competitionService.getById(id);
        if (!EDITABLE_STATUS.contains(existing.getStatus())) {
            throw new BusinessException("该赛事当前状态不允许编辑");
        }
        return Result.success(competitionService.update(id, dto));
    }

    @PutMapping("/{id}/status")
    public Result<?> updateStatus(@PathVariable Long id,
                                   @Valid @RequestBody CompetitionStatusDTO dto) {
        competitionService.updateStatus(id, dto.getStatus());
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<?> delete(@PathVariable Long id) {
        competitionService.delete(id);
        return Result.success();
    }
}
