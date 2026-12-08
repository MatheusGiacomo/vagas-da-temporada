package br.edu.ifsp.vagastemporada.dto;

import br.edu.ifsp.vagastemporada.model.Empresa;
import br.edu.ifsp.vagastemporada.model.Segmento;

/** Dados completos da empresa, so para a propria empresa. */
public record EmpresaResponse(
        Long id,
        String nome,
        String cnpj,
        Segmento segmento,
        String bairro,
        String telefone,
        String email,
        Long fotoId
) {
    public static EmpresaResponse de(Empresa empresa) {
        return new EmpresaResponse(
                empresa.getId(),
                empresa.getNome(),
                empresa.getCnpj(),
                empresa.getSegmento(),
                empresa.getBairro(),
                empresa.getTelefone(),
                empresa.getUsuario().getEmail(),
                empresa.getUsuario().getFotoId()
        );
    }
}
