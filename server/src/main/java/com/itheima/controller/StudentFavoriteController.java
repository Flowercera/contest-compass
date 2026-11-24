package com.itheima.controller;

import com.itheima.pojo.Result;
import com.itheima.service.StudentToolService;
import com.itheima.vo.FavoriteVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/student/favorites")
public class StudentFavoriteController {

    @Autowired
    private StudentToolService studentToolService;

    @GetMapping
    public Result<List<FavoriteVO>> list(@RequestAttribute("studentId") Long studentId) {
        return Result.success(studentToolService.listFavorites(studentId));
    }

    @GetMapping("/{competitionId}")
    public Result<Map<String, Boolean>> exists(@RequestAttribute("studentId") Long studentId,
                                               @PathVariable Long competitionId) {
        return Result.success(Map.of("favorited", studentToolService.isFavorited(studentId, competitionId)));
    }

    @PostMapping("/{competitionId}")
    public Result<Void> add(@RequestAttribute("studentId") Long studentId,
                            @PathVariable Long competitionId) {
        studentToolService.addFavorite(studentId, competitionId);
        return Result.success();
    }

    @DeleteMapping("/{competitionId}")
    public Result<Void> remove(@RequestAttribute("studentId") Long studentId,
                               @PathVariable Long competitionId) {
        studentToolService.removeFavorite(studentId, competitionId);
        return Result.success();
    }
}
