package com.nelumbo.webflux.application.port.in;

import com.nelumbo.webflux.domain.model.User;

/** A successful login: the authenticated user and a signed access token. */
public record LoginResult(User user, String accessToken) {
}
