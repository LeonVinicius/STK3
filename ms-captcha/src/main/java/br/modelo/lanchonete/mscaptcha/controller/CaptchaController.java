package br.modelo.lanchonete.mscaptcha.controller;

import br.modelo.lanchonete.mscaptcha.dto.ValidarCaptchaRequest;
import br.modelo.lanchonete.mscaptcha.dto.ValidarCaptchaResponse;
import br.modelo.lanchonete.mscaptcha.service.CaptchaService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/captcha")
public class CaptchaController {

    private final CaptchaService captchaService;
    private final String chaveInterna;

    public CaptchaController(CaptchaService captchaService,
                             @Value("${seguranca.internal-key}") String chaveInterna) {
        this.captchaService = captchaService;
        this.chaveInterna = chaveInterna;
    }

    /**
     * Gera um novo captcha.
     * Aberto (sem chave): o front da tela de cadastro chama direto.
     */
    @GetMapping("/novo")
    public ResponseEntity<CaptchaService.CaptchaGerado> novo() {
        return ResponseEntity.ok(captchaService.gerar());
    }

    /**
     * Valida o captcha. Aberto tambem (a validacao acontece quando o
     * usuario submete o cadastro). Consome o captcha em qualquer caso.
     */
    @PostMapping("/validar")
    public ResponseEntity<ValidarCaptchaResponse> validar(@RequestBody ValidarCaptchaRequest req) {
        boolean ok = captchaService.validar(req.getId(), req.getTentativa());
        return ResponseEntity.ok(new ValidarCaptchaResponse(ok));
    }

    /**
     * Endpoint de healthcheck simples - util para o monolito verificar.
     */
    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("OK");
    }
}
