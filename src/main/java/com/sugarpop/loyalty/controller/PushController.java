package com.sugarpop.loyalty.controller;

import com.sugarpop.loyalty.dto.PushSubscriptionDTO;
import com.sugarpop.loyalty.service.WebPushService; 
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/push")
public class PushController {

    private final WebPushService webPushService;

    public PushController(WebPushService webPushService) {
        this.webPushService = webPushService;
    }

    // 1. La PWA llama aqui para obtener la llave pública VAPID antes de suscribir al celular
         @GetMapping("/public-key")
    public ResponseEntity<Map<String, String>> obtenerPublicKey() {
        return ResponseEntity.ok(Map.of("publicKey", webPushService.getPublicKey()));
    }

     // 2. La PWA envía aquí el endpoint y llaves del celular cuando el cliente acepta notificaciones
    @PostMapping("/subscribe")
    public ResponseEntity<Map<String, String>> suscribirDispositivo(
            @Valid @RequestBody PushSubscriptionDTO dto) {
        webPushService.guardarSuscripcion(dto);
        return ResponseEntity.ok(Map.of("mensaje", "Notificaciones activadas correctamente"));
    }

        // 3. Enviar notificación personalizada desde el POS a UN cliente específico
    @PostMapping("/enviar-cliente")
    public ResponseEntity<Map<String, String>> enviarACliente(@RequestBody Map<String, String> body) {
        String telefono = body.get("telefono");
        String titulo = body.getOrDefault("titulo", "🧁 Sugar Pop Repostería");
        String mensaje = body.getOrDefault("mensaje", "");

        if (telefono == null || telefono.isBlank() || mensaje.isBlank()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("mensaje", "El teléfono y el mensaje son obligatorios."));
        }

        webPushService.enviarNotificacionCliente(telefono.trim(), titulo.trim(), mensaje.trim(), "/");
        return ResponseEntity.ok(Map.of("mensaje", "Notificación enviada al cliente " + telefono));
    }

    // 4. Enviar notificación personalizada desde el POS a TODOS los clientes suscritos
    @PostMapping("/enviar-todos")
    public ResponseEntity<Map<String, String>> enviarATodos(@RequestBody Map<String, String> body) {
        String titulo = body.getOrDefault("titulo", "🧁 Sugar Pop Repostería");
        String mensaje = body.getOrDefault("mensaje", "");

        if (mensaje.isBlank()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("mensaje", "Escribe un mensaje para la notificación."));
        }

        webPushService.enviarNotificacionATodos(titulo.trim(), mensaje.trim(), "/");
        return ResponseEntity.ok(Map.of("mensaje", "¡Notificación enviada a todos los clientes suscritos!"));
    }
}