package com.nelumbo.webflux.infrastructure.adapter.in.web.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class MallCenterRequest {

    @NotBlank(message = "El name es obligatorio")
    @Size(max = 50, message = "El nombre no debe exceder 50 caracteres")
    private String name;

    @NotBlank(message = "El address es obligatorio")
    @Size(max = 50, message = "La direccion no debe exceder 50 caracteres")
    private String address;

    @NotBlank(message = "La capacityLocals es obligatorio")
    @Size(max = 50, message = "El capacidad de locales no debe exceder 50 caracteres")
    private String capacityLocals;

    @NotBlank(message = "El userId es obligatorio")
    private String userId;
}
