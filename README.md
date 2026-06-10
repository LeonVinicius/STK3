# Ranger Vermelho — StockLanches com Microsserviços

Projeto extensionista Senac BSI 4º semestre.
**Comunidade:** Lanchonete da Michelle (Taboão da Serra/SP).
**ODS 8:** Trabalho Decente e Crescimento Econômico.

## 📦 4 processos Java

| Serviço | Porta | Função |
|---|---|---|
| **monolito** | 8080 | Sistema StockLanches (Thymeleaf + MySQL) |
| **ms-captcha** | 8091 | Gera captcha PNG no cadastro |
| **ms-mensageria** | 8092 | Alerta automático de estoque baixo por email |
| **ms-pdf** | 8093 | Gera PDF do histórico de movimentações |

## 🚀 Como rodar

👉 **Leia o `GUIA_INSTALACAO.md`** — tem o passo a passo completo, da instalação ao primeiro alerta de estoque disparando.

## ⚠️ Ordem de subida

1. MySQL
2. ms-captcha, ms-mensageria, ms-pdf (qualquer ordem)
3. monolito por último

## 👥 Equipe

Eduardo Amorim Ramos, Leon Vinícius, Ricardo Frazão.
