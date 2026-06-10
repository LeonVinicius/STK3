package br.modelo.lanchonete.msmensageria.dto;

public class AlertaResponse {
    private boolean enviado;
    private String mensagem;
    private boolean smtpFalhou;

    public AlertaResponse() {}
    public AlertaResponse(boolean enviado, String mensagem, boolean smtpFalhou) {
        this.enviado = enviado;
        this.mensagem = mensagem;
        this.smtpFalhou = smtpFalhou;
    }

    public boolean isEnviado() { return enviado; }
    public void setEnviado(boolean enviado) { this.enviado = enviado; }
    public String getMensagem() { return mensagem; }
    public void setMensagem(String mensagem) { this.mensagem = mensagem; }
    public boolean isSmtpFalhou() { return smtpFalhou; }
    public void setSmtpFalhou(boolean smtpFalhou) { this.smtpFalhou = smtpFalhou; }
}
