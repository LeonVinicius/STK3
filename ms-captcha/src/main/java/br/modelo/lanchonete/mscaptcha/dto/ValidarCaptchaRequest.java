package br.modelo.lanchonete.mscaptcha.dto;

public class ValidarCaptchaRequest {
    private String id;
    private String tentativa;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getTentativa() { return tentativa; }
    public void setTentativa(String tentativa) { this.tentativa = tentativa; }
}
