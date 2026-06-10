package br.modelo.lanchonete.demo.model;

import jakarta.persistence.*;

@Entity
@Table(name = "estoque")
public class Estoque {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nome;

    @Column(nullable = false)
    private Double qtdAtual;

    @Column(nullable = false)
    private Double qtdMinima;

    @Column(nullable = false)
    private String unidade;

    public Estoque() {}

    public Estoque(String nome, Double qtdAtual, Double qtdMinima, String unidade) {
        this.nome = nome;
        this.qtdAtual = qtdAtual;
        this.qtdMinima = qtdMinima;
        this.unidade = unidade;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }

    public Double getQtdAtual() { return qtdAtual; }
    public void setQtdAtual(Double qtdAtual) { this.qtdAtual = qtdAtual; }

    public Double getQtdMinima() { return qtdMinima; }
    public void setQtdMinima(Double qtdMinima) { this.qtdMinima = qtdMinima; }

    public String getUnidade() { return unidade; }
    public void setUnidade(String unidade) { this.unidade = unidade; }
}