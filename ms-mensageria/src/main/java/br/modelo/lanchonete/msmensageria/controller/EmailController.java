package br.modelo.lanchonete.msmensageria.controller;

import br.modelo.lanchonete.msmensageria.dto.AlertaEstoqueRequest;
import br.modelo.lanchonete.msmensageria.dto.AlertaResponse;
import br.modelo.lanchonete.msmensageria.service.EmailService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/email")
public class EmailController {

    private final EmailService emailService;
    private final String chaveInterna;

    public EmailController(EmailService emailService,
                           @Value("${seguranca.internal-key}") String chaveInterna) {
        this.emailService = emailService;
        this.chaveInterna = chaveInterna;
    }

    @PostMapping("/alerta-estoque")
    public ResponseEntity<?> enviarAlerta(@RequestBody AlertaEstoqueRequest req,
                                          @RequestHeader(value = "X-Internal-Key", required = false) String key) {
        if (!chaveInterna.equals(key)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new AlertaResponse(false, "Chave interna invalida", false));
        }
        AlertaResponse resp = emailService.enviarAlertaEstoque(req);
        return ResponseEntity.ok(resp);
    }

    @DeleteMapping("/alerta-estoque/{produto}")
    public ResponseEntity<?> resetarFlag(@PathVariable String produto,
                                         @RequestHeader(value = "X-Internal-Key", required = false) String key) {
        if (!chaveInterna.equals(key)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        boolean removed = emailService.resetarFlag(produto);
        return ResponseEntity.ok(new AlertaResponse(removed,
                removed ? "Flag anti-spam removida" : "Produto nao tinha flag ativa", false));
    }

    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("OK");
    }

    /**
     * Lista os produtos que estão com a flag anti-spam ativa (alerta já enviado).
     * Útil para o monolito saber quais alertas já foram disparados.
     */
    @GetMapping("/alertas-ativos")
    public ResponseEntity<?> alertasAtivos(
            @RequestHeader(value = "X-Internal-Key", required = false) String key) {
        if (!chaveInterna.equals(key)) {
            return ResponseEntity.status(401).build();
        }
        return ResponseEntity.ok(
            java.util.Map.of("alertasAtivos", emailService.listarAlertasAtivos())
        );
    }
}
