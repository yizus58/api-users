package com.nelumbo.webflux.application.port.out;

import com.nelumbo.webflux.domain.model.User;

public interface TokenProviderPort {
    /** Issues a signed access token for the user. */
    String issueAccessToken(User user);
}
