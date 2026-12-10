package com.itheima.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.itheima.dto.CompetitionSaveDTO;
import com.itheima.exception.BusinessException;
import com.itheima.mapper.CompetitionMapper;
import com.itheima.pojo.Competition;
import com.itheima.pojo.PageResult;
import com.itheima.pojo.RedisData;
import com.itheima.service.CompetitionService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@Slf4j
@Service
public class CompetitionServiceImpl implements CompetitionService {

    private static final String CACHE_PREFIX = "competitionList:";
    private static final String LOCK_PREFIX = "lock:competitionList:";
    private static final long CACHE_LOGICAL_TTL_MINUTES = 30;
    private static final long CACHE_PHYSICAL_TTL_HOURS = 24;
    private static final long LOCK_TTL_SECONDS = 10;

    @Autowired
    private CompetitionMapper competitionMapper;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @Lazy
    @Autowired
    private CompetitionServiceImpl self;

    private static final String VIEW_DEDUP_PREFIX = "view:dedup:";
    private static final long VIEW_DEDUP_TTL_SECONDS = 3600;

    private static final List<String> ALLOWED_SORT = List.of("ASC", "DESC");
    private static final List<String> ALLOWED_PUBLIC_SORT = List.of("hot", "deadline_asc", "deadline_desc");

    private String validateSort(String sortByDeadline) {
        if (sortByDeadline == null || sortByDeadline.isEmpty()) {
            return null;
        }
        String upper = sortByDeadline.toUpperCase();
        if (!ALLOWED_SORT.contains(upper)) {
            return null;
        }
        return upper;
    }

    private String validatePublicSort(String sortBy) {
        if (sortBy == null || sortBy.isEmpty()) {
            return null;
        }
        String lower = sortBy.toLowerCase();
        return ALLOWED_PUBLIC_SORT.contains(lower) ? lower : null;
    }

    @Override
    public IPage<Competition> pageQuery(int page, int pageSize, String keyword, Integer level,
                                         Integer category, Integer status, String sortByDeadline) {
        Page<Competition> p = new Page<>(page, pageSize);
        return competitionMapper.selectPageWithFilters(p, keyword, level, category, status,
                validateSort(sortByDeadline));
    }

    @Override
    public Competition getById(Long id) {
        Competition competition = competitionMapper.selectById(id);
        if (competition == null) {
            throw new BusinessException("赛事不存在");
        }
        return competition;
    }

    @Override
    public Competition create(CompetitionSaveDTO dto, Long adminId) {
        Competition competition = new Competition();
        copyFromDTO(dto, competition);
        competition.setAdminId(adminId);
        competition.setStatus(0);
        competition.setViewCount(0L);
        competitionMapper.insert(competition);
        rebuildListCacheAfterWrite();
        return competition;
    }

    @Override
    public Competition update(Long id, CompetitionSaveDTO dto) {
        Competition competition = getById(id);
        if (competition.getStatus() != 0) {
            throw new BusinessException("已发布或已截止的赛事需先改回草稿再编辑");
        }
        copyFromDTO(dto, competition);
        competitionMapper.updateById(competition);
        rebuildListCacheAfterWrite();
        return competition;
    }

    @Override
    public void updateStatus(Long id, Integer status) {
        Competition competition = getById(id);
        if (status == null || (status != 0 && status != 1)) {
            throw new BusinessException("仅支持发布或改回草稿，截止状态由系统按截止日期自动处理");
        }
        int current = competition.getStatus();
        boolean publish = status == 1 && current == 0;
        boolean revertToDraft = status == 0 && (current == 1 || current == 2);
        if (!publish && !revertToDraft) {
            throw new BusinessException("不允许的状态流转");
        }
        competition.setStatus(status);
        if (publish && competition.getPublishTime() == null) {
            competition.setPublishTime(LocalDateTime.now());
        }
        competitionMapper.updateById(competition);
        rebuildListCacheAfterWrite();
    }

    @Override
    public void delete(Long id) {
        getById(id);
        competitionMapper.deleteById(id);
        rebuildListCacheAfterWrite();
    }

    @Override
    public IPage<Competition> publicPageQuery(int page, int pageSize, String keyword, Integer level,
                                               Integer category, String sortBy) {
        Page<Competition> p = new Page<>(page, pageSize);
        return competitionMapper.selectPublicPageWithFilters(p, keyword, level, category,
                validatePublicSort(sortBy));
    }

    @Override
    public PageResult<Competition> getPublicPage(int page, int pageSize, String keyword, Integer level,
                                                  Integer category, String sortBy) {
        String key = buildCacheKey(page, pageSize, keyword, level, category, sortBy);
        RedisData redisData = null;
        try {
            redisData = (RedisData) redisTemplate.opsForValue().get(key);
        } catch (Exception e) {
            log.warn("读取 Redis 缓存失败，降级为直接查询数据库: {}", e.getMessage());
        }

        if (redisData == null) {
            PageResult<Competition> result = queryPublicPage(page, pageSize, keyword, level, category, sortBy);
            saveListCache(key, result);
            return result;
        }

        if (redisData.getExpireTime().isAfter(LocalDateTime.now())) {
            return (PageResult<Competition>) redisData.getData();
        }

        String lockKey = LOCK_PREFIX + key;
        if (tryLock(lockKey)) {
            self.asyncRebuildCache(key, page, pageSize, keyword, level, category, sortBy);
        }
        return (PageResult<Competition>) redisData.getData();
    }

    @Override
    public boolean recordView(Long competitionId, Long userId, String clientIp) {
        String viewer = userId != null ? "u" + userId : "ip" + clientIp;
        String dedupKey = VIEW_DEDUP_PREFIX + competitionId + ":" + viewer;
        boolean firstView;
        try {
            firstView = Boolean.TRUE.equals(redisTemplate.opsForValue()
                    .setIfAbsent(dedupKey, "1", Duration.ofSeconds(VIEW_DEDUP_TTL_SECONDS)));
        } catch (Exception e) {
            log.warn("浏览去重失败，降级为直接计数: {}", e.getMessage());
            firstView = true;
        }
        if (firstView) {
            self.incrementViewCount(competitionId);
        }
        return firstView;
    }

    @Async("viewCountExecutor")
    public void incrementViewCount(Long competitionId) {
        try {
            competitionMapper.incrementViewCount(competitionId);
        } catch (Exception e) {
            log.warn("浏览量落库失败: {}", e.getMessage());
        }
    }

    @Async("cacheRebuildExecutor")
    public void asyncRebuildCache(String key, int page, int pageSize, String keyword,
                                  Integer level, Integer category, String sortBy) {
        try {
            PageResult<Competition> result = queryPublicPage(page, pageSize, keyword, level, category, sortBy);
            saveListCache(key, result);
        } catch (Exception e) {
            log.error("异步重建缓存失败", e);
        } finally {
            unlock(LOCK_PREFIX + key);
        }
    }

    @Override
    public List<Competition> timeline() {
        return competitionMapper.selectTimeline(List.of(1, 2));
    }

    @Scheduled(cron = "0 */5 * * * *")
    public void autoCloseExpired() {
        List<Competition> published = competitionMapper.selectList(
                new LambdaQueryWrapper<Competition>()
                        .eq(Competition::getStatus, 1)
                        .lt(Competition::getDeadline, LocalDate.now())
        );
        for (Competition c : published) {
            c.setStatus(2);
            competitionMapper.updateById(c);
        }
        if (!published.isEmpty()) {
            rebuildListCacheAfterWrite();
        }
    }

    private PageResult<Competition> queryPublicPage(int page, int pageSize, String keyword, Integer level,
                                                     Integer category, String sortBy) {
        IPage<Competition> result = publicPageQuery(page, pageSize, keyword, level, category, sortBy);
        return PageResult.of(result.getTotal(), result.getRecords());
    }

    private void saveListCache(String key, PageResult<Competition> data) {
        try {
            RedisData redisData = new RedisData();
            redisData.setData(data);
            redisData.setExpireTime(LocalDateTime.now().plusMinutes(CACHE_LOGICAL_TTL_MINUTES));// 逻辑过期时间 = 当前时间 + 30 分钟
            redisTemplate.opsForValue().set(key, redisData, Duration.ofHours(CACHE_PHYSICAL_TTL_HOURS));// 物理过期时间（TTL） = 当前时间 + 24 小时
        } catch (Exception e) {
            log.warn("写入 Redis 缓存失败: {}", e.getMessage());
        }
    }

    private String buildCacheKey(int page, int pageSize, String keyword, Integer level,
                                 Integer category, String sortBy) {
        return CACHE_PREFIX + page + ":" + pageSize + ":" + keyword + ":" + level + ":"
                + category + ":" + sortBy;
    }

    private boolean tryLock(String key) {
        try {
            Boolean ok = redisTemplate.opsForValue().setIfAbsent(key, "1", Duration.ofSeconds(LOCK_TTL_SECONDS));
            return Boolean.TRUE.equals(ok);
        } catch (Exception e) {
            log.warn("获取 Redis 互斥锁失败: {}", e.getMessage());
            return false;
        }
    }

    private void unlock(String key) {
        try {
            redisTemplate.delete(key);
        } catch (Exception e) {
            log.warn("释放 Redis 互斥锁失败: {}", e.getMessage());
        }
    }

    private void clearListCache() {
        try {
            Set<String> keys = redisTemplate.keys(CACHE_PREFIX + "*");
            if (keys != null && !keys.isEmpty()) {
                redisTemplate.delete(keys);
            }
        } catch (Exception e) {
            log.warn("清空 Redis 列表缓存失败: {}", e.getMessage());
        }
    }

    private void rebuildListCacheAfterWrite() {
        try {
            clearListCache();
            savePublicPageCache(1, 12, null, null, null, null);
        } catch (Exception e) {
            log.warn("写操作后重建缓存失败，将在下次查询时重建: {}", e.getMessage());
        }
    }

    private void savePublicPageCache(int page, int pageSize, String keyword, Integer level,
                                     Integer category, String sortBy) {
        String key = buildCacheKey(page, pageSize, keyword, level, category, sortBy);
        PageResult<Competition> result = queryPublicPage(page, pageSize, keyword, level, category, sortBy);
        saveListCache(key, result);
    }

    private void copyFromDTO(CompetitionSaveDTO dto, Competition competition) {
        competition.setTitle(dto.getTitle());
        competition.setOrganizer(dto.getOrganizer());
        competition.setOrganizerType(dto.getOrganizerType());
        competition.setLevel(dto.getLevel());
        competition.setCategory(dto.getCategory());
        competition.setSubjects(dto.getSubjects());
        competition.setAudience(dto.getAudience());
        competition.setGradeLimit(dto.getGradeLimit());
        competition.setMajorLimit(dto.getMajorLimit());
        competition.setTeamSize(dto.getTeamSize());
        competition.setFee(dto.getFee());
        competition.setRequirements(dto.getRequirements());
        competition.setDescription(dto.getDescription());
        competition.setSignupMethod(dto.getSignupMethod());
        competition.setSignupStart(dto.getSignupStart());
        competition.setDeadline(dto.getDeadline());
        competition.setContestStart(dto.getContestStart());
        competition.setContestEnd(dto.getContestEnd());
        competition.setSourceUrl(dto.getSourceUrl());
        competition.setOfficialUrl(validateUrl(dto.getOfficialUrl(), "官网地址"));
        competition.setSignupUrl(validateUrl(dto.getSignupUrl(), "报名地址"));
        competition.setKnowledgeFile(
                StringUtils.hasText(dto.getKnowledgeFile()) ? dto.getKnowledgeFile().trim() : null);
        competition.setTags(dto.getTags());
    }

    private String validateUrl(String url, String fieldName) {
        if (url == null || url.isBlank()) {
            return url;
        }
        String trimmed = url.trim();
        String lower = trimmed.toLowerCase();
        if (!lower.startsWith("http://") && !lower.startsWith("https://")) {
            throw new BusinessException(fieldName + "仅允许以 http:// 或 https:// 开头");
        }
        return trimmed;
    }
}
