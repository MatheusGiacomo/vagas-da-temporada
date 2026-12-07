package br.edu.ifsp.vagastemporada.dto;

/** Numeros da pagina inicial: vagas abertas, total de postos e empresas contratando. */
public record ResumoResponse(long vagasAbertas, long postos, long empresas) {
}
