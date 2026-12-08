package br.edu.ifsp.vagastemporada.util;

import java.text.Normalizer;

/** Normaliza CNPJ e telefone (no banco ficam so os digitos) e monta nomes de arquivo. */
public final class Documentos {

    /** Aceita (12) 99999-9999, 12 99999 9999, 1234567890... (DDD + 8 ou 9 digitos). */
    public static final String REGEX_TELEFONE = "^\\(?\\d{2}\\)?[\\s-]?9?\\d{4}[\\s-]?\\d{4}$";

    private Documentos() {
    }

    public static String apenasDigitos(String valor) {
        return valor == null ? null : valor.replaceAll("\\D", "");
    }

    /** "12999998888" -> "(12) 99999-8888"; "1236621234" -> "(12) 3662-1234". */
    public static String formatarTelefone(String digitos) {
        if (digitos == null) {
            return "";
        }
        return switch (digitos.length()) {
            case 11 -> "(%s) %s-%s".formatted(digitos.substring(0, 2), digitos.substring(2, 7), digitos.substring(7));
            case 10 -> "(%s) %s-%s".formatted(digitos.substring(0, 2), digitos.substring(2, 6), digitos.substring(6));
            default -> digitos;
        };
    }

    /** "Garçom / Atendente" -> "garcom-atendente" (para nomes de arquivo). Vazio vira o padrao. */
    public static String slug(String texto, String padrao) {
        if (texto == null) {
            return padrao;
        }
        String base = Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase()
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-|-$)", "");
        return base.isEmpty() ? padrao : base;
    }
}
