package com.sugarpop.loyalty.repository;

import com.sugarpop.loyalty.model.PushSubscription;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PushSubscriptionRepository extends JpaRepository<PushSubscription, Long> {

   List<PushSubscription> findByCliente_Telefono(String telefono);

   Optional<PushSubscription> findByEndpoint(String endpoint);

   void deleteByEndpoint(String endpoint);
}
