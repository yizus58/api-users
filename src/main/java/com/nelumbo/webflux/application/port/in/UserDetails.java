package com.nelumbo.webflux.application.port.in;

import com.nelumbo.webflux.domain.model.MallCenter;
import com.nelumbo.webflux.domain.model.User;

import java.util.List;

/** A user together with the mall centers it owns. */
public record UserDetails(User user, List<MallCenter> mallCenters) {
}
