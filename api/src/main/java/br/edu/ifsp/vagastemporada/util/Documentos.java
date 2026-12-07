package br.edu.ifsp.vagastemporada.util;

/** Normaliza CNPJ e telefone: no banco ficam so os digitos. */
public final class Documentos {

    /** Aceita (12) 99999-9999, 12 99999 9999, 1234567890... (DDD + 8 ou 9 digitos). */
    public static final String REGEX_TELEFONE = "^\\(?\\d{2}\\)?[\\s-]?9?\\d{4}[\\s-]?\\d{4}$";

    private Documentos() {
    }

    public static String apenasDigitos(String valor) {
        return valor == null ? null : valor.replaceAll("\\D", "");
    }
}
