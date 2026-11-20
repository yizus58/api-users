package com.nelumbo.webflux.infrastructure.adapter.out.persistence.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

/** Row of {@code mall_centers}. */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Table("mall_centers")
public class MallCenterEntity {
    @Id
    private String id;
    private String name;
    private String address;
    private Long capacityLocals;
    private String userId;
}
