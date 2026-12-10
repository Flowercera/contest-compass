package com.itheima.controller;

import com.itheima.pojo.Competition;
import com.itheima.pojo.PageResult;
import com.itheima.pojo.Result;
import com.itheima.service.CompetitionService;
import com.itheima.utils.JwtUtils;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/public/competitions")
public class PublicCompetitionController {

    @Autowired
    private CompetitionService competitionService;

    @Autowired
    private JwtUtils jwtUtils;

    @GetMapping
    public Result<PageResult<Competition>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "12") int pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer level,
            @RequestParam(required = false) Integer category,
            @RequestParam(required = false) String sortBy) {

        PageResult<Competition> result = competitionService.getPublicPage(
                page, pageSize, keyword, level, category, sortBy);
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

    @PostMapping("/{id}/view")
    public Result<Boolean> recordView(@PathVariable Long id, HttpServletRequest request) {
        boolean firstView = competitionService.recordView(id, resolveStudentId(request),
                resolveClientIp(request));
        return Result.success(firstView);
    }

    @GetMapping("/timeline")
    public Result<List<Competition>> timeline() {
        return Result.success(competitionService.timeline());
    }

    // 公开接口可选携带学生 token：有效则按用户去重，否则退回 IP 去重
    private Long resolveStudentId(HttpServletRequest request) {
        String authHeader = request.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return null;
        }
        try {
            var claims = jwtUtils.parseStudentToken(authHeader.substring(7));
            if (!"student".equals(claims.get("tokenType", String.class))) {
                return null;
            }
            return claims.get("userId", Long.class);
        } catch (Exception e) {
            return null;
        }
    }

    private String resolveClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (StringUtils.hasText(forwarded)) {
            int comma = forwarded.indexOf(',');
            return (comma > 0 ? forwarded.substring(0, comma) : forwarded).trim();
        }
        String realIp = request.getHeader("X-Real-IP");
        if (StringUtils.hasText(realIp)) {
            return realIp.trim();
        }
        return request.getRemoteAddr();
    }
}
