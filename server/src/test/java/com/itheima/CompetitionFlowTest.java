package com.itheima;

import com.itheima.exception.BusinessException;
import com.itheima.mapper.CompetitionMapper;
import com.itheima.pojo.Competition;
import com.itheima.pojo.PageResult;
import com.itheima.service.CompetitionService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class CompetitionFlowTest {

    @Autowired
    private CompetitionService competitionService;

    @Autowired
    private CompetitionMapper competitionMapper;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    private Competition insertCompetition(int status, String title) {
        Competition c = new Competition();
        c.setTitle(title);
        c.setOrganizer("测试主办方");
        c.setOrganizerType(2);
        c.setLevel(2);
        c.setCategory(1);
        c.setSubjects(List.of("计算机"));
        c.setTags(List.of());
        c.setStatus(status);
        c.setAdminId(1L);
        c.setViewCount(0L);
        c.setDeadline(LocalDate.now().plusDays(30));
        competitionMapper.insert(c);
        return c;
    }

    @Test
    void publish_then_revert_to_draft() {
        Competition c = insertCompetition(0, "流程测试-" + UUID.randomUUID());

        competitionService.updateStatus(c.getId(), 1);
        Competition published = competitionMapper.selectById(c.getId());
        assertEquals(1, published.getStatus());
        assertNotNull(published.getPublishTime());

        assertThrows(BusinessException.class, () -> competitionService.updateStatus(c.getId(), 1));
        assertThrows(BusinessException.class, () -> competitionService.updateStatus(c.getId(), 2));

        competitionService.updateStatus(c.getId(), 0);
        assertEquals(0, competitionMapper.selectById(c.getId()).getStatus());
    }

    @Test
    void closed_competition_can_only_revert_to_draft() {
        Competition c = insertCompetition(2, "已截止-" + UUID.randomUUID());

        assertThrows(BusinessException.class, () -> competitionService.updateStatus(c.getId(), 1));

        competitionService.updateStatus(c.getId(), 0);
        assertEquals(0, competitionMapper.selectById(c.getId()).getStatus());
    }

    @Test
    void public_list_returns_only_published_and_closed() {
        String keyword = "可见性" + UUID.randomUUID();
        insertCompetition(0, keyword + "-草稿");
        insertCompetition(1, keyword + "-已发布");
        insertCompetition(2, keyword + "-已截止");

        PageResult<Competition> page = competitionService.getPublicPage(1, 50, keyword, null, null, null);

        assertEquals(2, page.getTotal());
        assertTrue(page.getRows().stream().allMatch(c -> c.getStatus() == 1 || c.getStatus() == 2));
    }

    @AfterEach
    void clearListCache() {
        Set<String> keys = redisTemplate.keys("competitionList:*");
        if (keys != null && !keys.isEmpty()) {
            redisTemplate.delete(keys);
        }
    }
}
