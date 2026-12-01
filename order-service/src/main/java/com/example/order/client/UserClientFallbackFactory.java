package com.example.order.client;

import com.example.order.model.UserDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

/**
 * Feign 降级工厂：相比 fallback，可以拿到触发降级的异常（超时、500、熔断打开等）。
 */
@Component
public class UserClientFallbackFactory implements FallbackFactory<UserClient> {

    private static final Logger log = LoggerFactory.getLogger(UserClientFallbackFactory.class);

    @Override
    public UserClient create(Throwable cause) {
        String reason = cause.getClass().getSimpleName() + ": " + cause.getMessage();
        return new UserClient() {
            @Override
            public UserDTO getUser(Long id) {
                return fallback(id, reason);
            }

            @Override
            public UserDTO getUserSlow(Long id, long millis) {
                return fallback(id, reason);
            }

            @Override
            public UserDTO getUserFail(Long id) {
                return fallback(id, reason);
            }
        };
    }

    private UserDTO fallback(Long id, String reason) {
        log.warn("触发降级 userId={}，原因: {}", id, reason);
        return new UserDTO(id, "默认用户(降级)", "-", "fallback <- " + reason);
    }
}
