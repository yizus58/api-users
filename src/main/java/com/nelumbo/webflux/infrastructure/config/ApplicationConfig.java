package com.nelumbo.webflux.infrastructure.config;

import com.nelumbo.webflux.application.port.in.LoginUseCase;
import com.nelumbo.webflux.application.port.in.ManageMallCentersUseCase;
import com.nelumbo.webflux.application.port.in.ManageUsersUseCase;
import com.nelumbo.webflux.application.port.out.MallCenterRepositoryPort;
import com.nelumbo.webflux.application.port.out.PasswordHasherPort;
import com.nelumbo.webflux.application.port.out.TokenProviderPort;
import com.nelumbo.webflux.application.port.out.UserRepositoryPort;
import com.nelumbo.webflux.application.service.AuthenticationService;
import com.nelumbo.webflux.application.service.MallCenterManagementService;
import com.nelumbo.webflux.application.service.UserManagementService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Wires the framework-free application services to their adapters. */
@Configuration
public class ApplicationConfig {

    @Bean
    public LoginUseCase loginUseCase(UserRepositoryPort users, PasswordHasherPort hasher, TokenProviderPort tokens) {
        return new AuthenticationService(users, hasher, tokens);
    }

    @Bean
    public ManageUsersUseCase manageUsersUseCase(UserRepositoryPort users, MallCenterRepositoryPort mallCenters,
                                                 PasswordHasherPort hasher) {
        return new UserManagementService(users, mallCenters, hasher);
    }

    @Bean
    public ManageMallCentersUseCase manageMallCentersUseCase(MallCenterRepositoryPort mallCenters,
                                                             UserRepositoryPort users) {
        return new MallCenterManagementService(mallCenters, users);
    }
}
