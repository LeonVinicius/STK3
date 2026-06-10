package br.modelo.lanchonete.mscaptcha.service;

import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Gera captchas com imagem PNG distorcida via Graphics2D.
 * - TTL configuravel (padrao 120s)
 * - Uso unico: ao validar (acerto OU erro), o captcha eh removido
 * - Limpeza periodica de captchas expirados
 */
@Service
public class CaptchaService {

    private static final String CARACTERES = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private final SecureRandom random = new SecureRandom();

    private final Map<String, CaptchaEntry> ativos = new ConcurrentHashMap<>();

    @Value("${captcha.tamanho-texto:5}")
    private int tamanhoTexto;

    @Value("${captcha.ttl-segundos:120}")
    private int ttlSegundos;

    @Value("${captcha.largura:200}")
    private int largura;

    @Value("${captcha.altura:70}")
    private int altura;

    public CaptchaGerado gerar() {
        String texto = gerarTextoAleatorio(tamanhoTexto);
        String id = UUID.randomUUID().toString();
        Instant expiraEm = Instant.now().plusSeconds(ttlSegundos);

        byte[] imagem = desenharImagem(texto);
        String base64 = "data:image/png;base64," + Base64.getEncoder().encodeToString(imagem);

        ativos.put(id, new CaptchaEntry(texto, expiraEm));

        return new CaptchaGerado(id, base64);
    }

    public boolean validar(String id, String tentativa) {
        if (id == null || tentativa == null) return false;

        CaptchaEntry entry = ativos.remove(id);
        if (entry == null) return false;
        if (Instant.now().isAfter(entry.expiraEm)) return false;

        return entry.texto.equalsIgnoreCase(tentativa.trim());
    }

    @Scheduled(fixedDelay = 60000)
    public void limparExpirados() {
        Instant agora = Instant.now();
        ativos.entrySet().removeIf(e -> agora.isAfter(e.getValue().expiraEm));
    }

    @PostConstruct
    private void info() {
        System.out.println("[ms-captcha] CaptchaService iniciado. TTL=" + ttlSegundos + "s, tamanho=" + tamanhoTexto);
    }

    private String gerarTextoAleatorio(int tamanho) {
        StringBuilder sb = new StringBuilder(tamanho);
        for (int i = 0; i < tamanho; i++) {
            sb.append(CARACTERES.charAt(random.nextInt(CARACTERES.length())));
        }
        return sb.toString();
    }

    private byte[] desenharImagem(String texto) {
        BufferedImage img = new BufferedImage(largura, altura, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();

        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // Fundo
        g.setColor(new Color(245, 245, 245));
        g.fillRect(0, 0, largura, altura);

        // Linhas de ruido
        for (int i = 0; i < 8; i++) {
            g.setColor(new Color(random.nextInt(180) + 50, random.nextInt(180) + 50, random.nextInt(180) + 50));
            g.drawLine(random.nextInt(largura), random.nextInt(altura),
                       random.nextInt(largura), random.nextInt(altura));
        }

        // Pontos de ruido
        for (int i = 0; i < 80; i++) {
            g.setColor(new Color(random.nextInt(255), random.nextInt(255), random.nextInt(255)));
            g.fillOval(random.nextInt(largura), random.nextInt(altura), 2, 2);
        }

        // Texto, letra por letra, com inclinacao aleatoria
        g.setFont(new Font("Arial", Font.BOLD, 40));
        int x = 15;
        for (char c : texto.toCharArray()) {
            g.setColor(new Color(random.nextInt(100), random.nextInt(100), random.nextInt(100)));
            double angulo = (random.nextDouble() - 0.5) * 0.6;
            g.rotate(angulo, x, altura / 2.0);
            g.drawString(String.valueOf(c), x, 50);
            g.rotate(-angulo, x, altura / 2.0);
            x += 35;
        }

        g.dispose();

        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            ImageIO.write(img, "png", baos);
            return baos.toByteArray();
        } catch (IOException e) {
            throw new RuntimeException("Falha ao gerar imagem do captcha", e);
        }
    }

    private static class CaptchaEntry {
        final String texto;
        final Instant expiraEm;
        CaptchaEntry(String texto, Instant expiraEm) {
            this.texto = texto;
            this.expiraEm = expiraEm;
        }
    }

    public static class CaptchaGerado {
        private final String id;
        private final String imagemBase64;
        public CaptchaGerado(String id, String imagemBase64) {
            this.id = id;
            this.imagemBase64 = imagemBase64;
        }
        public String getId() { return id; }
        public String getImagemBase64() { return imagemBase64; }
    }
}
