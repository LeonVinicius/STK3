package br.modelo.lanchonete.demo.util;

public class ValidadorTamanho {
    // 🛑 O número fica salvo aqui! Se quiser mudar para 20, só altera aqui.
    public static final int LIMITE_MAXIMO = 20; 

    public static void validar(String texto, String nomeCampo) {
        if (texto != null && texto.trim().length() > LIMITE_MAXIMO) {
            throw new IllegalArgumentException("O campo " + nomeCampo + " não pode ter mais de " + LIMITE_MAXIMO + " caracteres!");
        }
    }
}
