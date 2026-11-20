package com.nelumbo.webflux.infrastructure.adapter.in.web.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MallCenterResponse {
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String id;
    private String name;
    private String address;
    private Long capacityLocals;
    private String userId;
}
