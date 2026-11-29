package com.sugarpop.loyalty.service;

import com.sugarpop.loyalty.dto.PushSubscriptionDTO;
import com.sugarpop.loyalty.model.Cliente;
import com.sugarpop.loyalty.model.PushSubscription;
import com.sugarpop.loyalty.repository.ClienteRepository;
import com.sugarpop.loyalty.repository.PushSubscriptionRepository;
import jakarta.annotation.PostConstruct;
import nl.martijndwars.webpush.Notification;
import nl.martijndwars.webpush.PushService;
import org.apache.http.HttpResponse;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.Security;
import java.util.List;

@Service
public class WebPushService {

    private final PushSubscriptionRepository subscriptionRepository;
    private final ClienteRepository clienteRepository;

    @Value("${vapid.public.key:BODrZKkwL9CmLZLAvkNtzl7s7jRVUSTTLPmpFuE_j3DQnQjc0mE4sh6mwEEewnBPTAYZBmHypYzfGM95WPz3RAU}")
    private String publicKey;

    @Value("${vapid.private.key:WDRCC7EaJ9XIr6SZsmDBfjiCW4zkIUtkz8qAeJ-x6rQ}")
    private String privateKey;

    @Value("${vapid.subject:mailto:sugarpopcakes14@gmail.com}")
    private String subject;

    private PushService pushService;

    public WebPushService(
            PushSubscriptionRepository subscriptionRepository,
            ClienteRepository clienteRepository) {
        this.subscriptionRepository = subscriptionRepository;
        this.clienteRepository = clienteRepository;
    }

    // Se ejecuta automáticamente al iniciar Spring Boot para activar la encriptación
    @PostConstruct
    public void init() {
        try {
            if (Security.getProvider(BouncyCastleProvider.PROVIDER_NAME) == null) {
                Security.addProvider(new BouncyCastleProvider());
            }
            this.pushService = new PushService(publicKey, privateKey, subject);
            System.out.println("🔔 [WebPushService] Motor de notificaciones Push inicializado correctamente.");
        } catch (Exception e) {
            System.err.println("⚠️ Error al inicializar WebPushService: " + e.getMessage());
        }
    }

    public String getPublicKey() {
        return publicKey;
    }

    // Guarda o actualiza el celular/navegador del cliente en la base de datos
    @Transactional
    public void guardarSuscripcion(PushSubscriptionDTO dto) {
        Cliente cliente = clienteRepository.findByTelefono(dto.getTelefono())
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se encontró cliente con el teléfono: " + dto.getTelefono()));

        // Si el dispositivo (endpoint) ya existía, lo reutilizamos; si no, creamos uno nuevo
        PushSubscription sub = subscriptionRepository.findByEndpoint(dto.getEndpoint())
                .orElse(new PushSubscription());

        sub.setCliente(cliente);
        sub.setEndpoint(dto.getEndpoint());
        sub.setP256dh(dto.getP256dh());
        sub.setAuth(dto.getAuth());

        subscriptionRepository.save(sub);
        System.out.println("✅ Suscripción Push guardada para el cliente: " + cliente.getNombre());
    }

    @Transactional
    public void eliminarSuscripcion(String endpoint) {
        subscriptionRepository.deleteByEndpoint(endpoint);
    }

    // Envía una notificación Push en segundo plano a todos los dispositivos del cliente
    @Async
    public void enviarNotificacionCliente(String telefono, String titulo, String mensaje, String urlDestino) {
        if (pushService == null) {
            return;
        }

        List<PushSubscription> suscripciones = subscriptionRepository.findByCliente_Telefono(telefono);
        if (suscripciones.isEmpty()) {
            return;
        }

        String jsonPayload = "{"
                + "\"title\":\"" + escaparJson(titulo) + "\","
                + "\"body\":\"" + escaparJson(mensaje) + "\","
                + "\"icon\":\"/icon-192-v5.png\","
                + "\"badge\":\"/icon-192-v5.png\","
                + "\"url\":\"" + escaparJson(urlDestino != null ? urlDestino : "/") + "\""
                + "}";

        for (PushSubscription sub : suscripciones) {
            try {
                Notification notification = new Notification(
                        sub.getEndpoint(),
                        sub.getP256dh(),
                        sub.getAuth(),
                        jsonPayload.getBytes(StandardCharsets.UTF_8)
                );

                HttpResponse response = pushService.send(notification);
                int statusCode = response.getStatusLine().getStatusCode();

                // 404 o 410 significa que el cliente desinstaló la PWA o revocó el permiso
                if (statusCode == 404 || statusCode == 410) {
                    subscriptionRepository.delete(sub);
                    System.out.println("🧹 Suscripción Push expirada eliminada para: " + telefono);
                } else if (statusCode >= 200 && statusCode < 300) {
                    System.out.println("📲 Notificación Push enviada a " + telefono + " (" + statusCode + ")");
                } else {
                    System.err.println("⚠️ Respuesta Push inesperada (" + statusCode + ") para " + telefono);
                }
            } catch (Exception e) {
                System.err.println("⚠️ Error enviando notificación Push a " + telefono + ": " + e.getMessage());
            }
        }
    }

        // Envía una notificación Push personalizada desde el POS a TODOS los clientes suscritos
    @Async
    public void enviarNotificacionATodos(String titulo, String mensaje, String urlDestino) {
        if (pushService == null) {
            return;
        }

        List<PushSubscription> todasLasSuscripciones = subscriptionRepository.findAll();
        if (todasLasSuscripciones.isEmpty()) {
            return;
        }

        String jsonPayload = "{"
                + "\"title\":\"" + escaparJson(titulo) + "\","
                + "\"body\":\"" + escaparJson(mensaje) + "\","
                + "\"icon\":\"/icon-192-v5.png\","
                + "\"badge\":\"/icon-192-v5.png\","
                + "\"url\":\"" + escaparJson(urlDestino != null ? urlDestino : "/") + "\""
                + "}";

        for (PushSubscription sub : todasLasSuscripciones) {
            try {
                Notification notification = new Notification(
                        sub.getEndpoint(),
                        sub.getP256dh(),
                        sub.getAuth(),
                        jsonPayload.getBytes(StandardCharsets.UTF_8)
                );

                HttpResponse response = pushService.send(notification);
                int statusCode = response.getStatusLine().getStatusCode();

                if (statusCode == 404 || statusCode == 410) {
                    subscriptionRepository.delete(sub);
                }
            } catch (Exception e) {
                System.err.println("⚠️ Error enviando Push masivo: " + e.getMessage());
            }
        }
        System.out.println("📢 Notificación masiva enviada a " + todasLasSuscripciones.size() + " dispositivo(s).");
    }
    
    private String escaparJson(String texto) {
        if (texto == null) {
            return "";
        }
        return texto
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "");
    }
}