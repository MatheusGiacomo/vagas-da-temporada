package br.edu.ifsp.vagastemporada.util;

import java.nio.charset.StandardCharsets;

/**
 * Monta um CSV que abre certo no Excel em portugues (e no LibreOffice e Google Planilhas):
 * <ul>
 *   <li>separador ";", porque no Brasil a virgula e o separador decimal;</li>
 *   <li>UTF-8 com BOM no inicio, senao o Excel mostra "Ã§" no lugar de "ç";</li>
 *   <li>fim de linha CRLF e aspas quando o campo tem ";", aspas ou quebra de linha (RFC 4180);</li>
 *   <li>protecao contra injecao de formula: um campo que comeca com =, +, -, @ ou tab
 *       (ex.: uma mensagem "=HYPERLINK(...)" escrita pelo candidato) ganha um apostrofo na frente
 *       e e exibido como texto, em vez de ser executado quando a empresa abre a planilha.</li>
 * </ul>
 */
public final class Planilha {

    private static final char SEPARADOR = ';';
    private static final String FIM_DE_LINHA = "\r\n";

    private final StringBuilder texto = new StringBuilder("﻿");

    public Planilha linha(String... campos) {
        for (int i = 0; i < campos.length; i++) {
            if (i > 0) {
                texto.append(SEPARADOR);
            }
            texto.append(campo(campos[i]));
        }
        texto.append(FIM_DE_LINHA);
        return this;
    }

    public byte[] bytes() {
        return texto.toString().getBytes(StandardCharsets.UTF_8);
    }

    static String campo(String valor) {
        if (valor == null || valor.isEmpty()) {
            return "";
        }
        char primeiro = valor.charAt(0);
        if (primeiro == '=' || primeiro == '+' || primeiro == '-' || primeiro == '@'
                || primeiro == '\t' || primeiro == '\r') {
            valor = "'" + valor;
        }
        boolean precisaAspas = valor.indexOf(SEPARADOR) >= 0 || valor.indexOf('"') >= 0
                || valor.indexOf('\n') >= 0 || valor.indexOf('\r') >= 0;
        return precisaAspas ? '"' + valor.replace("\"", "\"\"") + '"' : valor;
    }
}
