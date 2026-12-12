package com.itheima.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.itheima.dto.ChangelogSaveDTO;
import com.itheima.exception.BusinessException;
import com.itheima.mapper.ChangelogMapper;
import com.itheima.pojo.Changelog;
import com.itheima.pojo.PageResult;
import com.itheima.service.ChangelogService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ChangelogServiceImpl implements ChangelogService {

    @Autowired
    private ChangelogMapper changelogMapper;

    @Override
    public PageResult<Changelog> pageQuery(int page, int pageSize, String keyword, Integer status) {
        LambdaQueryWrapper<Changelog> wrapper = new LambdaQueryWrapper<Changelog>()
                .orderByDesc(Changelog::getReleaseDate)
                .orderByDesc(Changelog::getId);
        if (keyword != null && !keyword.isBlank()) {
            wrapper.like(Changelog::getTitle, keyword.trim());
        }
        if (status != null) {
            wrapper.eq(Changelog::getStatus, status);
        }
        IPage<Changelog> result = changelogMapper.selectPage(new Page<>(page, pageSize), wrapper);
        return PageResult.of(result.getTotal(), result.getRecords());
    }

    @Override
    public Changelog getByIdForAdmin(Long id) {
        Changelog changelog = changelogMapper.selectById(id);
        if (changelog == null) {
            throw new BusinessException("更新日志不存在");
        }
        return changelog;
    }

    @Override
    @Transactional
    public Changelog create(ChangelogSaveDTO dto) {
        Changelog changelog = new Changelog();
        changelog.setTitle(dto.getTitle().trim());
        changelog.setContent(dto.getContent().trim());
        changelog.setReleaseDate(dto.getReleaseDate());
        changelog.setStatus(0);
        changelogMapper.insert(changelog);
        return changelog;
    }

    @Override
    @Transactional
    public Changelog update(Long id, ChangelogSaveDTO dto) {
        Changelog existing = getByIdForAdmin(id);
        Changelog update = new Changelog();
        update.setId(id);
        update.setTitle(dto.getTitle().trim());
        update.setContent(dto.getContent().trim());
        update.setReleaseDate(dto.getReleaseDate());
        // 表单保存统一回到草稿，发布由列表的「发布」操作单独完成
        update.setStatus(0);
        changelogMapper.updateById(update);
        existing.setTitle(update.getTitle());
        existing.setContent(update.getContent());
        existing.setReleaseDate(update.getReleaseDate());
        existing.setStatus(0);
        return existing;
    }

    @Override
    @Transactional
    public void updateStatus(Long id, Integer status) {
        Changelog existing = getByIdForAdmin(id);
        Changelog update = new Changelog();
        update.setId(id);
        update.setStatus(status);
        if (status == 1 && existing.getPublishTime() == null) {
            update.setPublishTime(LocalDateTime.now());
        }
        changelogMapper.updateById(update);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        getByIdForAdmin(id);
        changelogMapper.deleteById(id);
    }

    @Override
    public List<Changelog> listPublished() {
        return changelogMapper.selectList(new LambdaQueryWrapper<Changelog>()
                .eq(Changelog::getStatus, 1)
                .orderByDesc(Changelog::getReleaseDate)
                .orderByDesc(Changelog::getId));
    }
}
