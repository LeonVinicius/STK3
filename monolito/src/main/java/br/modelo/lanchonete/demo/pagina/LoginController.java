package br.modelo.lanchonete.demo.pagina;

import br.modelo.lanchonete.demo.model.Usuario;
import br.modelo.lanchonete.demo.service.UsuarioService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.HashMap;
import java.util.Map;

@Controller
public class LoginController {

    @Autowired
    private UsuarioService usuarioService;

    @GetMapping({"/", "/login"})
    public String login(Model model,
                        @RequestParam(required = false) String cadastrado,
                        @RequestParam(required = false) String erro) {

        // Se já estiver logado, vai direto para o PDV
        if (usuarioService.isUserLogged()) {
            return "redirect:/pdv";
        }

        if ("true".equals(cadastrado)) {
            model.addAttribute("mensagemSucesso", "Usuário cadastrado com sucesso!");
        }

        if ("true".equals(erro)) {
            model.addAttribute("mensagemErro", "Credenciais inválidas.");
        }

        model.addAttribute("usuario", new Usuario());

        return "login";
    }

    @PostMapping("/login")
    public String processarLogin(@RequestParam String email,
                                 @RequestParam String senha,
                                 @RequestParam(required = false) String captchaId,
                                 @RequestParam(required = false) String captchaTentativa,
                                 RedirectAttributes ra) {

        // Valida captcha apenas se os campos vieram preenchidos (exibido após 3 erros)
        if (captchaId != null && !captchaId.isBlank()
                && captchaTentativa != null && !captchaTentativa.isBlank()) {
            try {
                org.springframework.web.client.RestTemplate rt = new org.springframework.web.client.RestTemplate();
                java.util.Map<String, String> body = new java.util.HashMap<>();
                body.put("id", captchaId);
                body.put("tentativa", captchaTentativa);
                java.util.Map<?, ?> resp = rt.postForObject(
                        "http://localhost:8091/api/captcha/validar", body, java.util.Map.class);
                if (resp == null || !Boolean.TRUE.equals(resp.get("valido"))) {
                    ra.addAttribute("erro", "true");
                    return "redirect:/login";
                }
            } catch (Exception e) {
                // ms-captcha fora do ar: permite o login (degradação graciosa)
                System.err.println("[LoginController] ms-captcha indisponível: " + e.getMessage());
            }
        }

        if (usuarioService.autenticar(email, senha)) {
            return "redirect:/pdv";
        } else {
            ra.addAttribute("erro", "true");
            return "redirect:/login";
        }
    }

    @GetMapping("/logout")
    public String logout() {
        usuarioService.logout();
        return "redirect:/login";
    }

    @GetMapping("/cadastro")
    public String cadastro(Model model) {
        // Se já estiver logado, vai direto para o PDV
        if (usuarioService.isUserLogged()) {
            return "redirect:/pdv";
        }

        model.addAttribute("usuario", new Usuario());
        return "cadastro";
    }

    @PostMapping("/cadastro")
    public String processarCadastro(@RequestParam String usuario,
                                    @RequestParam String email,
                                    @RequestParam String senha,
                                    @RequestParam String confirm_password,
                                    @RequestParam String captchaId,         // 🤖 CAPTURA ID DO CAPTCHA
                                    @RequestParam String captchaTentativa,  // 🤖 CAPTURA DIGITAÇÃO DO USER
                                    RedirectAttributes ra) {

        if (!senha.equals(confirm_password)) {
            ra.addFlashAttribute("mensagemErro", "As senhas não coincidem!");
            return "redirect:/cadastro";
        }

        String regexSenhaForte = "^(?=.*\\d)(?=.*[a-z])(?=.*[A-Z]).{9,20}$";

        if (!senha.matches(regexSenhaForte)) {
            ra.addFlashAttribute(
                "mensagemErro",
                "A senha deve ter entre 9-20 caracteres, contendo números, letras maiúsculas e minúsculas."
            );
            return "redirect:/cadastro";
        }

        // 🤖 CONSUMO DA API DO SEU AMIGO PARA VALIDAR CAPTCHA
        try {
            RestTemplate restTemplate = new RestTemplate();
            String urlValidaCaptcha = "http://localhost:8091/api/captcha/validar";

            // Montagem do payload idêntico ao esperado pelo DTO do microsserviço
            Map<String, String> requestBody = new HashMap<>();
            requestBody.put("id", captchaId);
            requestBody.put("tentativa", captchaTentativa);

            // Chamada POST enviando o JSON estruturado
            Map<String, Object> response = restTemplate.postForObject(urlValidaCaptcha, requestBody, Map.class);

            // Interpretação da resposta (ValidarCaptchaResponse possui a chave 'valido')
            if (response == null || !Boolean.TRUE.equals(response.get("valido"))) {
                ra.addFlashAttribute("mensagemErro", "Verificação anti-bot inválida ou expirada. Tente novamente!");
                return "redirect:/cadastro";
            }

        } catch (Exception e) {
            // Caso o microsserviço deles não esteja rodando em background
            ra.addFlashAttribute("mensagemErro", "Falha de comunicação: o sistema de segurança anti-bot está fora do ar.");
            return "redirect:/cadastro";
        }

        // Fluxo original de cadastro mantido se o captcha validar perfeitamente!
        try {
            usuarioService.cadastrar(new Usuario(usuario, email, senha));
        } catch (IllegalArgumentException ex) {
            // E-mail já cadastrado
            ra.addFlashAttribute("mensagemErro", ex.getMessage());
            return "redirect:/cadastro";
        }
        ra.addAttribute("cadastrado", "true");

        return "redirect:/login";
    }

    /**
     * Endpoint AJAX para verificar disponibilidade de e-mail no cadastro (frontend).
     */
    @GetMapping("/api/usuarios/email-disponivel")
    @ResponseBody
    public ResponseEntity<Map<String, Boolean>> emailDisponivel(@RequestParam String email) {
        boolean disponivel = usuarioService.emailDisponivel(email);
        return ResponseEntity.ok(Map.of("disponivel", disponivel));
    }
}