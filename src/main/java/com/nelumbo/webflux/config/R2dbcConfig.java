package com.nelumbo.webflux.config;

import com.nelumbo.webflux.entity.User;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.r2dbc.mapping.event.AfterConvertCallback;
import reactor.core.publisher.Mono;

@Configuration
public class R2dbcConfig {
    
    @Bean
    public AfterConvertCallback<User> userAfterConvertCallback() {
        return (user, table) -> {
            user.setAsNotNew();
            return Mono.just(user);
        };
    }
}
