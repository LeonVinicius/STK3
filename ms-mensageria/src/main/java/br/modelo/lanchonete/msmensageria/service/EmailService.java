package br.modelo.lanchonete.msmensageria.service;

import br.modelo.lanchonete.msmensageria.dto.AlertaEstoqueRequest;
import br.modelo.lanchonete.msmensageria.dto.AlertaResponse;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class EmailService {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    private final JavaMailSender mailSender;
    private final Set<String> jaAlertados = ConcurrentHashMap.newKeySet();

    @Value("${mensageria.modo:both}")
    private String modo;

    @Value("${mensageria.email-padrao:}")
    private String emailPadrao;

    @Value("${mensageria.nome-remetente:Sistema StockLanches}")
    private String nomeRemetente;

    @Value("${spring.mail.username:}")
    private String remetente;

    public EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    @PostConstruct
    private void info() {
        System.out.println("[ms-mensageria] EmailService iniciado. Modo=" + modo + ", remetente=" + remetente);
    }

    public AlertaResponse enviarAlertaEstoque(AlertaEstoqueRequest req) {
        if (req.getProduto() == null || req.getProduto().isBlank()) {
            return new AlertaResponse(false, "Produto nao informado", false);
        }

        String chave = req.getProduto().toLowerCase();
        if (jaAlertados.contains(chave)) {
            return new AlertaResponse(false,
                    "Alerta ja enviado anteriormente para este produto (anti-spam ativo)", false);
        }

        String destinatario = req.getEmailDestinatario();
        if (destinatario == null || destinatario.isBlank()) {
            destinatario = emailPadrao;
        }

        if (destinatario == null || destinatario.isBlank()) {
            return new AlertaResponse(false, "Falha: Nenhum e-mail de destinatário foi fornecido pela requisição ou pelo sistema.", false);
        }

        String assunto = "[StockLanches] Estoque baixo: " + req.getProduto();
        String corpo = montarCorpo(req);

        boolean modoConsole = "console".equalsIgnoreCase(modo) || "both".equalsIgnoreCase(modo);
        boolean modoSmtp    = "smtp".equalsIgnoreCase(modo)    || "both".equalsIgnoreCase(modo);

        if (modoConsole) {
            System.out.println("=====================================================");
            System.out.println("[ms-mensageria] EMAIL DE ALERTA ENVIADO DINAMICAMENTE");
            System.out.println("Para:     " + destinatario);
            System.out.println("Assunto:  " + assunto);
            System.out.println("Corpo:\n" + corpo);
            System.out.println("=====================================================");
        }

        boolean smtpFalhou = false;
        if (modoSmtp) {
            try {
                SimpleMailMessage msg = new SimpleMailMessage();
                msg.setFrom(remetente);
                msg.setTo(destinatario);
                msg.setSubject(assunto);
                msg.setText(corpo);
                mailSender.send(msg);
                System.out.println("[ms-mensageria] SMTP enviado com sucesso para " + destinatario);
            } catch (Exception e) {
                smtpFalhou = true;
                System.err.println("[ms-mensageria] FALHA SMTP: " + e.getMessage());
                if ("smtp".equalsIgnoreCase(modo)) {
                    return new AlertaResponse(false,
                            "Falha ao enviar via SMTP: " + e.getMessage(), true);
                }
            }
        }

        jaAlertados.add(chave);

        String mensagem = smtpFalhou
                ? "Alerta registrado no console (SMTP falhou, sem internet ou credenciais invalidas)"
                : (modoConsole && !modoSmtp
                    ? "Alerta registrado no console (modo console)"
                    : "Alerta enviado com sucesso");

        // 🟢 CORRIGIDO: Agora usa o nome correto da variável local: 'mensagem'
        return new AlertaResponse(true, mensagem, smtpFalhou);
    }

    public java.util.Set<String> listarAlertasAtivos() {
        return java.util.Collections.unmodifiableSet(jaAlertados);
    }

    public boolean resetarFlag(String produto) {
        if (produto == null) return false;
        return jaAlertados.remove(produto.toLowerCase());
    }

    private String montarCorpo(AlertaEstoqueRequest req) {
        StringBuilder sb = new StringBuilder();
        sb.append("Ola!\n\n");
        sb.append("O produto abaixo esta com estoque BAIXO no sistema StockLanches:\n\n");
        sb.append("  Produto:            ").append(req.getProduto()).append("\n");
        sb.append("  Quantidade atual:   ").append(req.getQuantidadeAtual());
        if (req.getUnidade() != null) sb.append(" ").append(req.getUnidade());
        sb.append("\n");
        sb.append("  Quantidade minima: ").append(req.getQuantidadeMinima());
        if (req.getUnidade() != null) sb.append(" ").append(req.getUnidade());
        sb.append("\n\n");
        sb.append("Por favor, providencie a reposicao o quanto antes para evitar\n");
        sb.append("interrupcoes nas vendas.\n\n");
        sb.append("Data do alerta: ").append(LocalDateTime.now().format(FMT)).append("\n");
        sb.append("\n--\n").append(nomeRemetente).append("\n");
        sb.append("Este email foi enviado automaticamente. Nao responda.\n");
        return sb.toString();
    }
}