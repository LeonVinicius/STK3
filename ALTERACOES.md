# Alterações Realizadas — STK 2.0

## ✅ 1. Mensageria / Notificações (Sino)

### O que foi feito
- **Novo endpoint backend**: `GET /api/notificacoes/estoque-critico` — retorna todos os insumos com `qtdAtual <= qtdMinima`.
- **Novo arquivo JS**: `monolito/src/main/resources/static/js/notificacoes.js` — injeta automaticamente o sino (🔔) em todas as páginas internas.
- **Topbar adicionada** em: `estoque.html`, `pdv.html`, `historico.html`, `produtos.html` (as que não tinham).
- **Script incluído** em todos os templates internos (estoque, pdv, produtos, historico, configuracoes, estatisticas).
- **Polling automático** a cada 30 segundos para atualizar o badge.
- **Painel dropdown** ao clicar no sino: mostra nome do insumo, quantidade atual/mínima e status (Crítico/Zerado).
- **Badge vermelho** com contador (9+ se mais de 9 alertas).

### Como funciona
O sino aparece no canto superior direito de todas as telas após login. O número vermelho indica quantos insumos estão críticos. Ao clicar, abre um painel com os detalhes.

---

## ✅ 1b. Mensageria — E-mail SMTP

### Para o e-mail funcionar de verdade, configure as variáveis de ambiente:

**Windows (cmd):**
```
set EMAIL_USER=seu-email@gmail.com
set EMAIL_APP_PASSWORD=xxxx-xxxx-xxxx-xxxx
```

**Windows (PowerShell):**
```
$env:EMAIL_USER="seu-email@gmail.com"
$env:EMAIL_APP_PASSWORD="xxxx-xxxx-xxxx-xxxx"
```

**Linux/Mac:**
```
export EMAIL_USER=seu-email@gmail.com
export EMAIL_APP_PASSWORD=xxxx-xxxx-xxxx-xxxx
```

**Onde obter a senha de app:**
1. Acesse sua conta Google → Segurança → Verificação em duas etapas (precisa estar ativa)
2. Depois: Segurança → Senhas de app
3. Crie uma senha para "Outro (nome personalizado)" → use o código de 16 caracteres gerado

**Modo de teste (sem internet/e-mail):**  
No arquivo `ms-mensageria/src/main/resources/application.properties`, mude:
```
mensageria.modo=console
```
Isso mostra o alerta no terminal sem tentar enviar e-mail.

**Reset da flag anti-spam:**  
Se um produto ficou crítico e o alerta foi enviado, o sistema só volta a enviar após o estoque ser reposto (salvar o insumo com quantidade acima do mínimo).

---

## ✅ 2. E-mail Duplicado

### Backend
- `UsuarioService.cadastrar()` lança `IllegalArgumentException` se o e-mail já existir.
- `UsuarioService.emailDisponivel(email)` — método auxiliar.
- `LoginController` trata a exceção e redireciona com mensagem de erro.
- Novo endpoint: `GET /api/usuarios/email-disponivel?email=...` → `{ "disponivel": true/false }`

### Frontend
- `cadastro.html`: validação assíncrona via fetch antes do submit — exibe mensagem de erro inline sem recarregar a página.

---

## ✅ 3. Números Negativos

### Frontend
- **estoque.js**: valida `qtd < 0` e `min < 0` antes de salvar insumo.
- **produtos.html**: valida `preco < 0` e quantidade de ingredientes `< 0`.
- **HTML**: adicionado `min="0"` nos `<input type="number">` relevantes.

### Backend
- **EstoqueController.salvarInsumo()**: retorna HTTP 400 se `qtdAtual < 0` ou `qtdMinima < 0`.

---

## ✅ 4. CAPTCHA

### Login
- O bloco de captcha foi **removido** do formulário padrão de login.
- **Aparece automaticamente após 3 tentativas falhas** (contador em `sessionStorage`).
- O backend valida o captcha **somente** se os campos `captchaId` e `captchaTentativa` vierem preenchidos.
- Se o ms-captcha estiver fora do ar, o login degrada graciosamente (permite autenticar).

### Cadastro
- Mantido como estava (captcha obrigatório).

---

## Arquivos Modificados

| Arquivo | O que mudou |
|---------|-------------|
| `monolito/.../NotificacaoController.java` | **NOVO** — endpoint `/api/notificacoes/estoque-critico` |
| `monolito/.../static/js/notificacoes.js` | **NOVO** — sino, badge, painel dropdown |
| `monolito/.../service/UsuarioService.java` | Validação e-mail duplicado + emailDisponivel() |
| `monolito/.../pagina/LoginController.java` | Captcha condicional + endpoint email-disponivel + trata e-mail duplicado |
| `monolito/.../pagina/EstoqueController.java` | Validação negativo + reset flag mensageria |
| `monolito/.../static/js/estoque.js` | Validação negativo no frontend |
| `monolito/.../static/js/configuracoes.js` | Toggle de preferência de notificações |
| `monolito/.../templates/login.html` | Captcha condicional (3 erros) |
| `monolito/.../templates/cadastro.html` | Validação frontend de e-mail duplicado |
| `monolito/.../templates/produtos.html` | Validação negativo + min=0 |
| `monolito/.../templates/estoque.html` | Topbar + script notificações |
| `monolito/.../templates/pdv.html` | Topbar + script notificações |
| `monolito/.../templates/historico.html` | Topbar + script notificações |
| `monolito/.../templates/configuracoes.html` | 1 toggle funcional + script notificações |
| `monolito/.../templates/estatisticas.html` | Script notificações |
| `ms-mensageria/.../EmailService.java` | listarAlertasAtivos() |
| `ms-mensageria/.../EmailController.java` | Endpoint GET /alertas-ativos |
