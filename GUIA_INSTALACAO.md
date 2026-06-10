# 🚀 Guia de Instalação — Ranger Vermelho (StockLanches + Microsserviços)

Este guia te leva do zip baixado até o sistema rodando, com **todos os 4 processos no ar** (monolito + 3 microsserviços).

---

## 📋 O que você precisa instalado

| Item | Versão | Como verificar |
|---|---|---|
| **Java 17** (Temurin recomendado no Mac) | 17.x | `java --version` deve mostrar `17.x.x` |
| **MySQL 8** | 8.x | `mysql --version` |
| **Eclipse IDE for Enterprise Java** | 2024-06+ | menu Help → About |
| **Maven** | vem com o Eclipse | — |

> ⚠️ **Atenção Mac (encoding UTF-8):** se o Eclipse reclamar de "unmappable character" ao importar, vá em **Preferences → General → Workspace → Text file encoding** e marque **UTF-8**.

---

## 1️⃣ Banco de dados

Abra o terminal e rode:

```bash
mysql -u root -p
```

Dentro do MySQL:

```sql
CREATE DATABASE stocklanches DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
EXIT;
```

> Hibernate vai criar todas as tabelas automaticamente na primeira execução (`ddl-auto=update`).

---

## 2️⃣ Senha do MySQL no projeto

Abra o arquivo:

```
monolito/src/main/resources/application.properties
```

Procure a linha:

```properties
spring.datasource.password=${DB_PASSWORD:SUA-SENHA-AQUI}
```

Troque `SUA-SENHA-AQUI` pela senha real do seu MySQL. Exemplo:

```properties
spring.datasource.password=${DB_PASSWORD:root1234}
```

> 💡 Se cada um da equipe usa senha diferente, ao invés de mexer no arquivo cada um define a variável de ambiente `DB_PASSWORD` no Eclipse (Run Configurations → Environment).

---

## 3️⃣ Importar os 4 projetos no Eclipse

1. Extraia o zip em uma pasta (ex: `~/projetos/ranger-vermelho/`)
2. No Eclipse: **File → Import → Maven → Existing Maven Projects**
3. Em **Root Directory**, aponte para `~/projetos/ranger-vermelho/`
4. Marque os **4 projetos** (`monolito`, `ms-captcha`, `ms-mensageria`, `ms-pdf`)
5. Clique em **Finish**

O Eclipse vai baixar as dependências Maven (pode demorar 1–3 minutos da primeira vez). Espere até a barra de progresso terminar.

---

## 4️⃣ Configurar email (opcional — alertas funcionam sem isso)

O `ms-mensageria` tem **3 modos**, controlados pelo arquivo:

```
ms-mensageria/src/main/resources/application.properties
```

| `mensageria.modo` | O que faz |
|---|---|
| `console` | Só loga "EMAIL ENVIADO PARA ..." no terminal. **Funciona offline.** Útil pra banca sem internet. |
| `smtp` | Envia email real via Gmail. Se falhar, dá erro. |
| `both` *(padrão)* | Loga no terminal **e** tenta enviar real. Se internet/SMTP falhar, mantém o console e não trava. |

### Pra enviar email de verdade (modo `smtp` ou `both`)

1. Ative **verificação em 2 etapas** na conta Gmail
2. Gere uma **senha de app de 16 caracteres** em https://myaccount.google.com/apppasswords
3. No `application.properties` do `ms-mensageria`, troque:

```properties
spring.mail.username=${EMAIL_USER:seu-email@gmail.com}
spring.mail.password=${EMAIL_APP_PASSWORD:senha-app-16-chars}
```

> ⚠️ Use a senha de app de 16 chars, **não** a senha normal do Gmail. A senha normal não funciona via SMTP.

### Pra apresentação na banca sem depender de internet

Mude `mensageria.modo=console`. Tudo funciona, e você mostra a mensagem aparecendo no console do `ms-mensageria` durante a demo. **Recomendado**.

---

## 5️⃣ Ordem de subida dos serviços

⚠️ **A ordem importa.** Suba nessa sequência (espere cada um terminar de iniciar — procure pela linha `Started ... in N seconds` no console):

1. **MySQL** já estar rodando
2. **`ms-captcha`** (porta 8091) — clique direito em `MsCaptchaApplication.java` → Run As → Java Application
3. **`ms-mensageria`** (porta 8092) — Run As → Java Application em `MsMensageriaApplication.java`
4. **`ms-pdf`** (porta 8093) — Run As → Java Application em `MsPdfApplication.java`
5. **`monolito`** (porta 8080) — Run As → Java Application em `DemoApplication.java`

> 💡 Pra rodar os 4 ao mesmo tempo, o Eclipse usa abas separadas de console. No canto superior direito do painel **Console**, clique no ícone de monitores empilhados pra alternar entre eles.

Quando todos estiverem no ar, você verá:

```
8080  monolito        (StockLanches)
8091  ms-captcha
8092  ms-mensageria
8093  ms-pdf
```

---

## 6️⃣ Acessar o sistema

Abra o navegador: **http://localhost:8080/login**

- Crie um usuário novo em **Cadastro** — ele já vai testar o captcha do `ms-captcha`
- Faça login
- Cadastre um produto com **estoque mínimo** e **quantidade igual ou abaixo do mínimo** → o `ms-mensageria` dispara o alerta (veja no console)
- Vá em **Histórico** → clique em **Baixar Histórico em PDF** → o `ms-pdf` gera o PDF

---

## 🧪 Como testar cada microsserviço isoladamente

### Captcha
Abra http://localhost:8091/api/captcha/novo no navegador. Deve retornar JSON com `id` e `imagemBase64`.

### Mensageria (no terminal)
```bash
curl -X POST http://localhost:8092/api/email/alerta-estoque \
  -H "Content-Type: application/json" \
  -H "X-Internal-Key: ranger-vermelho-internal-2026" \
  -d '{"produto":"X-Burger","quantidadeAtual":3,"quantidadeMinima":10,"emailDestinatario":"teste@teste.com"}'
```
Veja o log do `ms-mensageria` no Eclipse — deve aparecer um bloco `[ms-mensageria] EMAIL DE ALERTA`.

### PDF (no terminal)
```bash
curl -X POST http://localhost:8093/api/pdf/historico \
  -H "Content-Type: application/json" \
  -H "X-Internal-Key: ranger-vermelho-internal-2026" \
  -d '{"logs":[{"dataHora":"26/05/2026 10:00","tipo":"Saida","nomeProduto":"X-Burger","quantidade":2,"usuarioResponsavel":"michelle"}],"geradoPor":"michelle"}' \
  --output teste.pdf
```
Abra `teste.pdf` — deve mostrar o relatório vermelho com tabela.

---

## 🛠️ Solução de problemas

### "Port 8080 already in use"
Outro programa (ou outro Spring Boot) está usando a porta. Mate o processo:

- **Mac/Linux:** `lsof -i :8080` e `kill -9 <pid>`
- **Windows:** `netstat -ano | findstr :8080` e `taskkill /PID <pid> /F`

### "Unmappable character for encoding US-ASCII" no Eclipse
Vá em **Preferences → General → Workspace → Text file encoding → Other → UTF-8**. Salve, faça **Project → Clean** e rode de novo.

### Captcha não aparece na tela de cadastro
Verifique se o `ms-captcha` está rodando (porta 8091). Sem ele, o cadastro **continua funcionando** (sem captcha) — é uma degradação proposital pra não travar o sistema.

### "Microsservico de PDF indisponivel"
O `ms-pdf` não está rodando ou caiu. Suba ele de novo (porta 8093).

### Email não chega
1. Confira se `mensageria.modo` está em `smtp` ou `both`
2. Confira a senha de app de 16 chars do Gmail
3. Veja o log do `ms-mensageria` — se aparecer `FALHA SMTP`, é problema de credencial/internet, mas o alerta foi registrado no console mesmo assim

### Senha do usuário não bate após mudança pra BCrypt
Usuários antigos cadastrados em texto puro **continuam funcionando** — no primeiro login bem-sucedido, a senha é automaticamente convertida pra BCrypt. Se você apagou o banco e recriou, todo mundo precisa cadastrar de novo.

---

## 📁 Estrutura do projeto

```
ranger-vermelho/
├── monolito/              porta 8080 — Thymeleaf + JPA + MySQL (StockLanches base)
├── ms-captcha/            porta 8091 — gera captcha PNG distorcido
├── ms-mensageria/         porta 8092 — alerta de estoque baixo por email
├── ms-pdf/                porta 8093 — gera PDF do histórico
└── GUIA_INSTALACAO.md     este arquivo
```

Cada microsserviço é **independente**: tem seu próprio `pom.xml`, classe `main`, `application.properties` e build. Os 4 compartilham o **mesmo banco MySQL** (`stocklanches`), mas só o monolito tem entidades JPA — os ms são stateless.

---

## 🔐 Chave interna

Todos os 3 microsserviços (mensageria, pdf) protegem suas rotas internas com o header **`X-Internal-Key`**. O valor está em `application.properties` dos 4 projetos:

```
ranger-vermelho-internal-2026
```

Se quiser mudar, troque em **todos os 4** arquivos.

> O `ms-captcha` deixa `/api/captcha/novo` e `/api/captcha/validar` abertos porque o navegador do usuário consome esses endpoints direto durante o cadastro — não dá pra esconder a chave.

---

## 📞 Em caso de pane na banca

1. Verifique os 4 consoles do Eclipse — quem está vermelho?
2. Se um ms cair, o sistema **degrada com graça**:
   - ms-captcha offline → cadastro funciona sem captcha
   - ms-mensageria offline → vendas/cadastros continuam, sem alerta
   - ms-pdf offline → botão de download mostra "Microsservico indisponivel"
   - monolito offline → aí sim quebra tudo
3. Em último caso, mude `mensageria.modo=console` e rode tudo offline. Captcha e PDF funcionam 100% sem internet.

---

**Boa banca! 🔴 — Equipe Ranger Vermelho**
