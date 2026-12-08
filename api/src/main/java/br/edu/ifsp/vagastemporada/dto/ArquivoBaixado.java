package br.edu.ifsp.vagastemporada.dto;

/** Arquivo para baixar: bytes, tipo (Content-Type) e um nome sugerido para salvar. */
public record ArquivoBaixado(byte[] dados, String tipo, String nome) {
}
