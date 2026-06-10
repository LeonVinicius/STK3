package br.modelo.lanchonete.demo.service;

import br.modelo.lanchonete.demo.dto.request.ItemVendaRequestDTO;
import br.modelo.lanchonete.demo.dto.response.InsumoFaltandoDTO;
import br.modelo.lanchonete.demo.dto.response.VerificacaoEstoqueResponseDTO;
import br.modelo.lanchonete.demo.model.Estoque;
import br.modelo.lanchonete.demo.model.FichaTecnica;
import br.modelo.lanchonete.demo.model.Produto;
import br.modelo.lanchonete.demo.repository.EstoqueRepository;
import br.modelo.lanchonete.demo.repository.ProdutoRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.util.*;

@Service
public class EstoqueService {

    @Autowired
    private ProdutoRepository produtoRepository;

    @Autowired
    private EstoqueRepository estoqueRepository;

    @Autowired
    private HistoricoService historicoService;

    @Autowired
    private UsuarioService usuarioService; 

    private static final String INTERNAL_KEY       = "ranger-vermelho-internal-2026";
    private static final String URL_ALERTA_ESTOQUE = "http://localhost:8092/api/email/alerta-estoque";

    private void dispararAlertaEstoque(Estoque insumo, String emailUsuario) {
        try {
            RestTemplate restTemplate = new RestTemplate();

            Map<String, Object> body = new HashMap<>();
            body.put("produto",           insumo.getNome());
            body.put("quantidadeAtual",   insumo.getQtdAtual()  != null ? insumo.getQtdAtual()  : 0.0);
            body.put("quantidadeMinima",  insumo.getQtdMinima() != null ? insumo.getQtdMinima() : 0.0);
            body.put("unidade",           insumo.getUnidade()   != null ? insumo.getUnidade()   : "un");
            body.put("emailDestinatario", emailUsuario);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("X-Internal-Key", INTERNAL_KEY);

            HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);
            restTemplate.postForObject(URL_ALERTA_ESTOQUE, request, String.class);

        } catch (Exception e) {
            System.err.println("[EstoqueService] ms-mensageria indisponível: " + e.getMessage());
        }
    }

 // 🟢 SUBSTITUA APENAS ESTE MÉTODO DENTRO DO SEU ESTOQUE_SERVICE:
    @Transactional
    public void debitarEstoque(List<ItemVendaRequestDTO> itensVenda, String usuarioLogado) {
        String emailUsuarioAtivo = null;
        try {
            if (usuarioService.getUsuarioLogado() != null) {
                emailUsuarioAtivo = usuarioService.getUsuarioLogado().getEmail();
            }
        } catch (Exception e) {
            System.err.println("[EstoqueService] Não foi possível mapear e-mail da sessão: " + e.getMessage());
        }

        for (ItemVendaRequestDTO item : itensVenda) {
            Produto produto = produtoRepository.findById(item.getProdutoId())
                    .orElseThrow(() -> new RuntimeException("Produto não localizado: " + item.getProdutoId()));

            // Captura o preço de venda real do produto cadastrado
            Double precoCobrado = produto.getPrecoVenda() != null ? produto.getPrecoVenda() : 0.0;

            if (produto.isUsaControleEstoque()
                    && produto.getFichaTecnica() != null
                    && !produto.getFichaTecnica().isEmpty()) {

                for (FichaTecnica vinculo : produto.getFichaTecnica()) {
                    Estoque insumo = vinculo.getInsumo();
                    if (insumo != null) {
                        double totalAtual = insumo.getQtdAtual() != null ? insumo.getQtdAtual() : 0.0;
                        double qtdUsada = vinculo.getQuantidade() * item.getQuantidade();
                        double novaQtd = Math.max(0.0, totalAtual - qtdUsada);

                        insumo.setQtdAtual(novaQtd);
                        estoqueRepository.save(insumo);

                        // 🟢 ATUALIZADO: Registra o log passando o valor real da venda do produto
                        historicoService.registrar(
                                "Saída",
                                produto.getNome() + " - " + insumo.getNome(),
                                (int) qtdUsada,
                                precoCobrado,
                                usuarioLogado
                        );

                        double qtdMinima = insumo.getQtdMinima() != null ? insumo.getQtdMinima() : 0.0;
                        if (novaQtd <= qtdMinima) {
                            dispararAlertaEstoque(insumo, emailUsuarioAtivo);
                        }
                    }
                }

            } else {
                int qtdAtual = produto.getQuantidade() != null ? produto.getQuantidade() : 0;
                int novaQtd  = Math.max(0, qtdAtual - item.getQuantidade());
                produto.setQuantidade(novaQtd);
                produtoRepository.save(produto);

                // 🟢 ATUALIZADO: Registra o log do produto simples passando o preço real de venda
                historicoService.registrar(
                        "Saída",
                        produto.getNome(),
                        item.getQuantidade(),
                        precoCobrado,
                        usuarioLogado
                );
            }
        }
    }

    public VerificacaoEstoqueResponseDTO verificarDisponibilidade(List<ItemVendaRequestDTO> itensVenda) {
        VerificacaoEstoqueResponseDTO resultado = new VerificacaoEstoqueResponseDTO();
        resultado.setOk(true);
        resultado.setFaltando(new ArrayList<>());

        Map<Long, Double> necessarioPorInsumo = new HashMap<>();

        for (ItemVendaRequestDTO item : itensVenda) {
            Produto produto = produtoRepository.findById(item.getProdutoId()).orElse(null);
            if (produto == null) continue;

            if (produto.isUsaControleEstoque()
                    && produto.getFichaTecnica() != null
                    && !produto.getFichaTecnica().isEmpty()) {

                for (FichaTecnica vinculo : produto.getFichaTecnica()) {
                    Estoque insumo = vinculo.getInsumo();
                    if (insumo != null) {
                        double qtdNecessaria = vinculo.getQuantidade() * item.getQuantidade();
                        necessarioPorInsumo.merge(insumo.getId(), qtdNecessaria, Double::sum);
                    }
                }

            } else {
                // 🟢 CORRIGIDO: Modificado o Integer disponível do InsumoFaltandoDTO interno
                int disponivel = produto.getQuantidade() != null ? produto.getQuantidade() : 0;
                if (disponivel < item.getQuantidade()) {
                    resultado.setOk(false);
                    InsumoFaltandoDTO falta = new InsumoFaltandoDTO();
                    falta.setInsumoNome(produto.getNome());
                    falta.setDisponivel(disponivel);
                    falta.setNecessario(item.getQuantidade().doubleValue());
                    falta.setFalta((double) (item.getQuantidade() - disponivel));
                    falta.setUnidade(produto.getUnidadeMedida() != null ? produto.getUnidadeMedida() : "un");
                    resultado.addFaltando(falta);
                }
            }
        }

     // 🟢 SUBSTITUA APENAS O ÚLTIMO BLOCO "FOR" DO SEU ESTOQUE SERVICE POR ESTE:
        for (Map.Entry<Long, Double> entry : necessarioPorInsumo.entrySet()) {
            Estoque insumo = estoqueRepository.findById(entry.getKey()).orElse(null);
            if (insumo != null) {
                // Modificado de int para double para ler corretamente do banco
                double disponivel = insumo.getQtdAtual() != null ? insumo.getQtdAtual() : 0.0;
                if (disponivel < entry.getValue()) {
                    resultado.setOk(false);
                    InsumoFaltandoDTO falta = new InsumoFaltandoDTO();
                    falta.setInsumoNome(insumo.getNome());
                    
                    // Faz o cast seguro para Integer apenas para preencher o DTO que vai para a tela
                    falta.setDisponivel((int) disponivel); 
                    
                    // 🟢 CORRIGIDO: Removida a linha errada e mantido o setter oficial do seu DTO
                    falta.setNecessario(entry.getValue());
                    falta.setFalta(entry.getValue() - disponivel);
                    falta.setUnidade(insumo.getUnidade());
                    resultado.addFaltando(falta);
                }
            }
        }

        return resultado;
    }
}