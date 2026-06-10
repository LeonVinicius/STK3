package br.modelo.lanchonete.demo.pagina;

import br.modelo.lanchonete.demo.model.Estoque;
import br.modelo.lanchonete.demo.repository.EstoqueRepository;
import br.modelo.lanchonete.demo.service.UsuarioService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Controller
public class EstoqueController {

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private EstoqueRepository estoqueRepository;

    private boolean isUserLogged() {
        return usuarioService.isUserLogged();
    }

    private void setupModel(Model model, String page) {
        model.addAttribute("nomeUsuario", usuarioService.getUsuarioLogado().getUsuario());
        model.addAttribute("emailUsuario", usuarioService.getUsuarioLogado().getEmail());
        model.addAttribute("activePage", page);
    }

    @GetMapping("/consultar")
    public String consultarEstoque(Model model,
                                   @RequestParam(required = false) String busca,
                                   @RequestParam(required = false) String categoria,
                                   @RequestParam(required = false) String ordenar) {
        if (!isUserLogged()) return "redirect:/login";
        setupModel(model, "estoque");
        
        model.addAttribute("buscaAtual", busca);
        model.addAttribute("categoriaAtual", categoria);
        model.addAttribute("ordenacaoAtual", ordenar);
        
        return "estoque";
    }

    @GetMapping("/api/estoque")
    @ResponseBody
    public ResponseEntity<List<Estoque>> listarTodosInsumos() {
        if (!isUserLogged()) return ResponseEntity.status(403).build();
        return ResponseEntity.ok(estoqueRepository.findAll());
    }

    @PostMapping("/api/estoque/salvar")
    @ResponseBody
    public ResponseEntity<?> salvarInsumo(@RequestBody Estoque insumo) {
        if (!isUserLogged()) return ResponseEntity.status(403).body("Usuário não logado");

        try {
            if (insumo.getNome() == null || insumo.getNome().trim().isEmpty()) {
                return ResponseEntity.badRequest().body("O nome do insumo é obrigatório.");
            }
            if (insumo.getQtdAtual()  != null && insumo.getQtdAtual()  < 0) {
                return ResponseEntity.badRequest().body("A quantidade atual não pode ser negativa.");
            }
            if (insumo.getQtdMinima() != null && insumo.getQtdMinima() < 0) {
                return ResponseEntity.badRequest().body("A quantidade mínima não pode ser negativa.");
            }

            Estoque salvo = estoqueRepository.save(insumo);

            // 🟢 CORRIGIDO: Modificado de int para double para aceitar gramaturas fracionadas
            double atual  = salvo.getQtdAtual()  != null ? salvo.getQtdAtual()  : 0.0;
            double minima = salvo.getQtdMinima() != null ? salvo.getQtdMinima() : 0.0;
            if (atual > minima) {
                resetarFlagMensageria(salvo.getNome());
            }

            return ResponseEntity.ok(salvo);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Erro ao salvar insumo: " + e.getMessage());
        }
    }

    private void resetarFlagMensageria(String nomeProduto) {
        try {
            org.springframework.web.client.RestTemplate rt = new org.springframework.web.client.RestTemplate();
            org.springframework.http.HttpHeaders headers = new org.springframework.http.HttpHeaders();
            headers.set("X-Internal-Key", "ranger-vermelho-internal-2026");
            org.springframework.http.HttpEntity<Void> req = new org.springframework.http.HttpEntity<>(headers);
            rt.exchange(
                "http://localhost:8092/api/email/alerta-estoque/" + java.net.URLEncoder.encode(nomeProduto, "UTF-8"),
                org.springframework.http.HttpMethod.DELETE,
                req,
                String.class
            );
        } catch (Exception e) {
            System.err.println("[EstoqueController] Não foi possível resetar flag mensageria: " + e.getMessage());
        }
    }

    @PostMapping("/api/estoque/garantir-insumo")
    @ResponseBody
    public ResponseEntity<?> garantizarInsumo(@RequestBody java.util.Map<String, String> body) {
        if (!isUserLogged()) return ResponseEntity.status(403).body("Usuário não logado");
        try {
            String nome = body.getOrDefault("nome", "").trim();
            String unidade = body.getOrDefault("unidade", "un").trim();
            if (nome.isEmpty()) return ResponseEntity.badRequest().body("Nome obrigatório.");

            boolean jaExiste = estoqueRepository.findAll().stream()
                    .anyMatch(e -> e.getNome().equalsIgnoreCase(nome));

            if (jaExiste) {
                return ResponseEntity.ok("Insumo já existe no estoque.");
            }

            // 🟢 CORRIGIDO: O construtor agora passa 0.0 em Double para a inicialização automática do insumo simples
            Estoque novo = new Estoque(nome, 0.0, 0.0, unidade.isEmpty() ? "un" : unidade);
            estoqueRepository.save(novo);
            return ResponseEntity.ok("Insumo criado automaticamente no estoque.");
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Erro: " + e.getMessage());
        }
    }

    @DeleteMapping("/api/estoque/{id}")
    @ResponseBody
    public ResponseEntity<?> excluirInsumo(@PathVariable Long id) {
        if (!isUserLogged()) return ResponseEntity.status(403).body("Usuário não logado");
        
        try {
            if (!estoqueRepository.existsById(id)) {
                return ResponseEntity.badRequest().body("Insumo não encontrado.");
            }
            estoqueRepository.deleteById(id);
            return ResponseEntity.ok("Insumo excluído com sucesso!");
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Erro ao excluir insumo: " + e.getMessage());
        }
    }
}