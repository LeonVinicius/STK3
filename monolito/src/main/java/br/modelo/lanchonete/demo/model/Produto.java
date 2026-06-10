package br.modelo.lanchonete.demo.model;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "produtos")
public class Produto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String nome;
    
    // Blindado para evitar nulos que travam a exclusão de categorias
    @Column(name = "categoria", nullable = false)
    private String categoria = "Geral";
    
    private Integer quantidade = 0;
    private Double precoCusto = 0.0;
    private Double precoVenda = 0.0;
    
    @Column(columnDefinition = "TEXT")
    private String descricao;
    
    private Integer estoqueMinimo = 0;
    private String fornecedor;
    private String status = "Normal";
    
    @Column(name = "usa_controle_estoque")
    private boolean usaControleEstoque = false; // Toggle para ativar/desativar a ficha

    @Lob
    @Column(columnDefinition = "LONGTEXT")
    private String imagemBase64;

    // Relacionamento com a Ficha Técnica
    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @JoinColumn(name = "produto_id")
    private List<FichaTecnica> fichaTecnica = new ArrayList<>();
    
    @Column(name = "unidade_medida")
    private String unidademedida = "un";

    // Construtores
    public Produto() {
        this.atualizarStatus();
    }

    // Getters e Setters manuais
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }

    public String getCategoria() { 
        // Tratamento defensivo: se estiver nulo por algum motivo, retorna "Geral"
        return categoria != null ? categoria : "Geral"; 
    }
    public void setCategoria(String categoria) { 
        // Impede que strings vazias quebrem as buscas da CategoriaService
        if (categoria == null || categoria.trim().isEmpty()) {
            this.categoria = "Geral";
        } else {
            this.categoria = categoria.trim();
        }
    }

    public Integer getQuantidade() { return quantidade; }
    public void setQuantidade(Integer quantidade) { 
        this.quantidade = quantidade != null ? quantidade : 0; 
        this.atualizarStatus(); 
    }

    public Double getPrecoCusto() { return precoCusto; }
    public void setPrecoCusto(Double precoCusto) { this.precoCusto = precoCusto != null ? precoCusto : 0.0; }

    public Double getPrecoVenda() { return precoVenda; }
    public void setPrecoVenda(Double precoVenda) { this.precoVenda = precoVenda != null ? precoVenda : 0.0; }

    public String getDescricao() { return descricao; }
    public void setDescricao(String descricao) { this.descricao = descricao; }

    public Integer getEstoqueMinimo() { return estoqueMinimo; }
    public void setEstoqueMinimo(Integer estoqueMinimo) { 
        this.estoqueMinimo = estoqueMinimo != null ? estoqueMinimo : 0; 
        this.atualizarStatus(); 
    }

    public String getFornecedor() { return fornecedor; }
    public void setFornecedor(String fornecedor) { this.fornecedor = fornecedor; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getImagemBase64() { return imagemBase64; }
    public void setImagemBase64(String imagemBase64) { this.imagemBase64 = imagemBase64; }
    
    public boolean isUsaControleEstoque() { return usaControleEstoque; }
    public void setUsaControleEstoque(boolean usaControleEstoque) { this.usaControleEstoque = usaControleEstoque; }

    public List<FichaTecnica> getFichaTecnica() { return fichaTecnica; }
    public void setFichaTecnica(List<FichaTecnica> fichaTecnica) { this.fichaTecnica = fichaTecnica; }

    public String getUnidadeMedida() { return unidademedida; }
    public void setUnidadeMedida(String unidadeMedida) { this.unidademedida = unidadeMedida; }

    // Lógica de Status manual
    public void atualizarStatus() {
        if (this.quantidade == null || this.quantidade <= 0) {
            this.status = "Esgotado";
        } else if (this.estoqueMinimo != null && this.quantidade <= this.estoqueMinimo) {
            this.status = "Baixo";
        } else {
            this.status = "Normal";
        }
    }
}