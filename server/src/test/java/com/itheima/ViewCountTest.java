package com.itheima;

import com.itheima.mapper.CompetitionMapper;
import com.itheima.pojo.Competition;
import com.itheima.service.CompetitionService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

// 浏览计数走异步落库，测试不能包在事务里，改为显式创建/清理数据
@SpringBootTest
@ActiveProfiles("test")
class ViewCountTest {

    @Autowired
    private CompetitionService competitionService;

    @Autowired
    private CompetitionMapper competitionMapper;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    private Long competitionId;

    @BeforeEach
    void setUp() {
        Competition c = new Competition();
        c.setTitle("计数测试-" + UUID.randomUUID());
        c.setOrganizer("测试主办方");
        c.setLevel(2);
        c.setCategory(1);
        c.setSubjects(List.of());
        c.setTags(List.of());
        c.setStatus(1);
        c.setAdminId(1L);
        c.setViewCount(0L);
        c.setDeadline(LocalDate.now().plusDays(30));
        competitionMapper.insert(c);
        competitionId = c.getId();
    }

    @AfterEach
    void tearDown() {
        competitionMapper.deleteById(competitionId);
        Set<String> keys = redisTemplate.keys("view:dedup:" + competitionId + ":*");
        if (keys != null && !keys.isEmpty()) {
            redisTemplate.delete(keys);
        }
    }

    @Test
    void same_ip_counts_once() throws InterruptedException {
        competitionService.recordView(competitionId, null, "10.1.1.1");
        competitionService.recordView(competitionId, null, "10.1.1.1");
        awaitViewCount(1);
    }

    @Test
    void same_user_counts_once_across_ips() throws InterruptedException {
        competitionService.recordView(competitionId, 9001L, "1.1.1.1");
        competitionService.recordView(competitionId, 9001L, "2.2.2.2");
        awaitViewCount(1);
    }

    @Test
    void different_ips_count_separately() throws InterruptedException {
        competitionService.recordView(competitionId, null, "3.3.3.3");
        competitionService.recordView(competitionId, null, "4.4.4.4");
        awaitViewCount(2);
    }

    private void awaitViewCount(long expected) throws InterruptedException {
        long deadline = System.currentTimeMillis() + 3000;
        while (System.currentTimeMillis() < deadline) {
            Long actual = competitionMapper.selectById(competitionId).getViewCount();
            if (actual != null && actual == expected) {
                return;
            }
            Thread.sleep(50);
        }
        assertEquals(expected, competitionMapper.selectById(competitionId).getViewCount());
    }
}
