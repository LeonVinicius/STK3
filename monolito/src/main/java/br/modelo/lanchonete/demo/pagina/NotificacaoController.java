package br.modelo.lanchonete.demo.pagina;

import br.modelo.lanchonete.demo.model.Estoque;
import br.modelo.lanchonete.demo.repository.EstoqueRepository;
import br.modelo.lanchonete.demo.service.UsuarioService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Endpoint de notificações de estoque crítico para o sino no frontend.
 */
@RestController
@RequestMapping("/api/notificacoes")
public class NotificacaoController {

    @Autowired
    private EstoqueRepository estoqueRepository;

    @Autowired
    private UsuarioService usuarioService;

    @GetMapping("/estoque-critico")
    @ResponseBody
    public ResponseEntity<?> getNotificacoesEstoqueCritico() {
        if (!usuarioService.isUserLogged()) {
            return ResponseEntity.status(403).build();
        }

        List<Estoque> todos = estoqueRepository.findAll();
        List<Map<String, Object>> criticos = todos.stream()
            .filter(e -> {
                // 🟢 CORRIGIDO: Modificado de int para double para suportar frações com ponto flutuante
                double atual  = e.getQtdAtual()  != null ? e.getQtdAtual()  : 0.0;
                double minima = e.getQtdMinima() != null ? e.getQtdMinima() : 0.0;
                return atual <= minima;
            })
            .map(e -> {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("id",          e.getId());
                m.put("nome",        e.getNome());
                m.put("qtdAtual",    e.getQtdAtual());
                m.put("qtdMinima",   e.getQtdMinima());
                m.put("unidade",     e.getUnidade());
                return m;
            })
            .collect(Collectors.toList());

        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("total",    criticos.size());
        resp.put("insumos",  criticos);
        return ResponseEntity.ok(resp);
    }
}