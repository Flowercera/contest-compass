package com.itheima;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.itheima.mapper.ErrorLogMapper;
import com.itheima.pojo.ErrorLog;
import com.itheima.pojo.PageResult;
import com.itheima.service.ErrorLogService;
import com.itheima.vo.ErrorLogVO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ErrorLogServiceTest {

    @Autowired
    private ErrorLogService errorLogService;

    @Autowired
    private ErrorLogMapper errorLogMapper;

    @Test
    void same_fingerprint_aggregates_and_resets_unread() {
        String msg = "agg-" + UUID.randomUUID();
        IllegalStateException failure = new IllegalStateException(msg);

        errorLogService.record(failure, "GET", "/api/test/agg", 500);
        ErrorLog first = findByMessage(msg);
        assertNotNull(first);
        assertEquals(1, first.getOccurrenceCount());
        assertFalse(first.getIsRead());

        errorLogService.markRead(first.getId());
        assertTrue(findByMessage(msg).getIsRead());

        errorLogService.record(failure, "GET", "/api/test/agg", 500);
        ErrorLog again = findByMessage(msg);
        assertEquals(2, again.getOccurrenceCount());
        assertFalse(again.getIsRead());
        assertEquals(first.getId(), again.getId());
    }

    @Test
    void list_omits_stack_while_detail_contains_it() {
        String msg = "detail-" + UUID.randomUUID();
        errorLogService.record(new IllegalStateException(msg), "POST", "/api/test/detail", 500);

        PageResult<ErrorLogVO> page = errorLogService.pageQuery(1, 10, null, msg, null, null, null);
        assertEquals(1, page.getTotal());
        ErrorLogVO row = page.getRows().get(0);
        assertNull(row.getStackTrace());

        ErrorLogVO detail = errorLogService.getDetail(row.getId());
        assertNotNull(detail.getStackTrace());
        assertTrue(detail.getStackTrace().contains("IllegalStateException"));
    }

    @Test
    void overlong_request_path_is_truncated_and_recorded() {
        String msg = "longpath-" + UUID.randomUUID();
        String path = "/api/" + "a".repeat(600);

        errorLogService.record(new IllegalStateException(msg), "GET", path, 500);

        ErrorLog saved = findByMessage(msg);
        assertNotNull(saved);
        assertEquals(500, saved.getRequestPath().length());
    }

    private ErrorLog findByMessage(String message) {
        return errorLogMapper.selectOne(new LambdaQueryWrapper<ErrorLog>()
                .eq(ErrorLog::getMessage, message));
    }
}
