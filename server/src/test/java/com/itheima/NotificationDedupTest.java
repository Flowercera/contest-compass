package com.itheima;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.itheima.mapper.CompetitionMapper;
import com.itheima.mapper.NotificationMapper;
import com.itheima.mapper.StudentMapper;
import com.itheima.mapper.UserFavoriteMapper;
import com.itheima.pojo.Competition;
import com.itheima.pojo.Notification;
import com.itheima.pojo.Student;
import com.itheima.service.StudentToolService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class NotificationDedupTest {

    @Autowired
    private StudentToolService studentToolService;

    @Autowired
    private StudentMapper studentMapper;

    @Autowired
    private CompetitionMapper competitionMapper;

    @Autowired
    private UserFavoriteMapper favoriteMapper;

    @Autowired
    private NotificationMapper notificationMapper;

    @Test
    void deadline_reminder_is_idempotent() {
        Student student = new Student();
        student.setEmail("notify_" + UUID.randomUUID().toString().substring(0, 6) + "@example.com");
        student.setMajor("计算机科学与技术");
        student.setGrade("大二");
        student.setPassword(new BCryptPasswordEncoder().encode("password123"));
        student.setNickname("提醒测试");
        studentMapper.insert(student);

        Competition c = new Competition();
        c.setTitle("提醒赛事-" + UUID.randomUUID());
        c.setOrganizer("测试主办方");
        c.setLevel(2);
        c.setCategory(1);
        c.setSubjects(List.of());
        c.setTags(List.of());
        c.setStatus(1);
        c.setAdminId(1L);
        c.setViewCount(0L);
        c.setDeadline(LocalDate.now().plusDays(2));
        competitionMapper.insert(c);

        favoriteMapper.insertFavoriteIgnore(student.getId(), c.getId());

        assertEquals(1, studentToolService.scanDeadlineReminders());
        assertEquals(0, studentToolService.scanDeadlineReminders());

        long count = notificationMapper.selectCount(
                new LambdaQueryWrapper<Notification>().eq(Notification::getUserId, student.getId()));
        assertEquals(1, count);
    }
}
