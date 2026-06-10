package br.modelo.lanchonete.demo.service;

import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.modelo.lanchonete.demo.model.Categoria;
import br.modelo.lanchonete.demo.model.Produto;
import br.modelo.lanchonete.demo.repository.CategoriaRepository;
import br.modelo.lanchonete.demo.repository.ProdutoRepository;
import br.modelo.lanchonete.demo.util.ValidadorTamanho; // 🟢 IMPORTADO: Sua classe utilitária

@Service
public class CategoriaService {

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Autowired
    private ProdutoRepository produtoRepository;

    public List<Categoria> listarTodas() {
        return categoriaRepository.findAll();
    }

    @Transactional
    public Categoria salvarCategoria(String nome) {
        System.out.println("[LOG SERVICE] Iniciando validações para o nome: " + nome);
        
        if (nome == null || nome.trim().isEmpty()) {
            throw new RuntimeException("O nome da categoria não pode ser vazio.");
        }
        
        String nomeTrimado = nome.trim();
        
        // 🧙‍♂️ VALIDAÇÃO CENTRALIZADA: Substitui a regra antiga que estava engessada
        ValidadorTamanho.validar(nomeTrimado, "Nome da Categoria");
        
        boolean existe = categoriaRepository.existsByNomeIgnoreCase(nomeTrimado);
        
        if (existe) {
            System.out.println("[LOG SERVICE] AVISO: A categoria '" + nomeTrimado + "' já existe!");
            throw new RuntimeException("Esta categoria já existe!");
        }
        
        System.out.println("[LOG SERVICE] Tudo válido. Enviando comando save() ao Repository...");
        return categoriaRepository.save(new Categoria(nomeTrimado));
    }

    @Transactional
    public void excluirCategoria(Long categoriaId) {
        Optional<Categoria> catOpt = categoriaRepository.findById(categoriaId);
        if (catOpt.isEmpty()) {
            throw new RuntimeException("Categoria não encontrada.");
        }

        Categoria categoriaParaExcluir = catOpt.get();
        String nomeCategoria = categoriaParaExcluir.getNome();

        // 🛡️ Garante que a categoria "Geral" nunca seja apagada para evitar bugs no sistema
        if ("Geral".equalsIgnoreCase(nomeCategoria)) {
            throw new RuntimeException("A categoria padrão 'Geral' não pode ser excluída.");
        }

        // Busca e reatribui produtos dessa categoria para "Geral" de forma segura no banco
        List<Produto> produtosAfetados = produtoRepository.findAll().stream()
                .filter(p -> p.getCategoria() != null && nomeCategoria.equalsIgnoreCase(p.getCategoria()))
                .toList();

        for (Produto prod : produtosAfetados) {
            prod.setCategoria("Geral");
            produtoRepository.save(prod);
        }

        // Força a sincronização do salvamento dos produtos alterados antes de mandar deletar a categoria
        produtoRepository.flush();

        // Deleta a categoria usando a instância gerenciada para evitar falhas de restrição de chave (Foreign Key)
        categoriaRepository.delete(categoriaParaExcluir);
    }
}