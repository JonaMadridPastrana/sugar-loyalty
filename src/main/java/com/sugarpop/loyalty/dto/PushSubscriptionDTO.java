package com.sugarpop.loyalty.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class PushSubscriptionDTO {

    @NotBlank(message = "EL telefono es requerido")
    private String telefono;

    @NotBlank(message = "el Endpoint de la suscripción es requerido")
    private String endpoint;

    @NotBlank(message = "La llave P256DH es requerida")
    private String p256dh;

    @NotBlank(message = "La llave Auth es requerida")
    private String auth;

}
