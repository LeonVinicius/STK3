package br.modelo.lanchonete.mscaptcha.dto;

public class ValidarCaptchaResponse {
    private boolean valido;

    public ValidarCaptchaResponse() {}
    public ValidarCaptchaResponse(boolean valido) { this.valido = valido; }

    public boolean isValido() { return valido; }
    public void setValido(boolean valido) { this.valido = valido; }
}
