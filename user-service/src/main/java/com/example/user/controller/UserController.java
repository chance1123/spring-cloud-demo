package com.example.user.controller;

import com.example.user.model.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@RestController
@RequestMapping("/users")
public class UserController {

    private static final Logger log = LoggerFactory.getLogger(UserController.class);

    private static final Map<Long, String[]> USERS = Map.of(
            1L, new String[]{"张三", "zhangsan@example.com"},
            2L, new String[]{"李四", "lisi@example.com"},
            3L, new String[]{"王五", "wangwu@example.com"}
    );

    @Value("${server.port}")
    private String port;

    /** 正常查询 */
    @GetMapping("/{id}")
    public User getUser(@PathVariable("id") Long id) {
        log.info("[user-service:{}] 查询用户 id={}", port, id);
        String[] u = USERS.get(id);
        if (u == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "用户不存在: " + id);
        }
        return new User(id, u[0], u[1], "user-service:" + port);
    }

    /** 慢接口：模拟超时，用于演示熔断降级 */
    @GetMapping("/slow/{id}")
    public User getUserSlow(@PathVariable("id") Long id,
                            @RequestParam(value = "millis", defaultValue = "5000") long millis)
            throws InterruptedException {
        log.info("[user-service:{}] 慢查询 id={}，将睡眠 {} ms", port, id, millis);
        Thread.sleep(millis);
        return getUser(id);
    }

    /** 异常接口：始终抛出 500，用于演示熔断器打开 */
    @GetMapping("/fail/{id}")
    public User getUserFail(@PathVariable("id") Long id) {
        log.warn("[user-service:{}] 模拟异常 id={}", port, id);
        throw new IllegalStateException("模拟 user-service 内部错误");
    }
}
