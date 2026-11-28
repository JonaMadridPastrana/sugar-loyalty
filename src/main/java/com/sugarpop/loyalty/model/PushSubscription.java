package com.sugarpop.loyalty.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@Table(name = "push_subscription")
@NoArgsConstructor
@Entity
public class PushSubscription {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "Cliente_id", nullable = false)
    private Cliente cliente;

    @Column(name = "endpoint", unique = true, length = 1000, nullable = false)
    private String endpoint;

    @Column(name = "p256dh", nullable = false)
    private String p256dh;

    @Column(name = "auth", nullable = false)
    private String auth;

    @Column(name = "Fecha_Creacion", nullable = false)
    private LocalDate fechaCreacion;

    @PrePersist 
    protected void onCreate() {
        this.fechaCreacion  = LocalDate.now();
    }

}
