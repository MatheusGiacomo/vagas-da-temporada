package br.edu.ifsp.vagastemporada.exception;

import br.edu.ifsp.vagastemporada.model.Perfil;

/** E-mail e senha certos, mas a pessoa escolheu a opcao errada no login. Vira 403. */
public class PerfilIncorretoException extends RuntimeException {

    public PerfilIncorretoException(Perfil perfilDaConta) {
        super(perfilDaConta == Perfil.EMPRESA
                ? "Esta é uma conta de empresa. Escolha a opção \"Sou empresa\" para entrar."
                : "Esta é uma conta de candidato. Escolha a opção \"Procuro vaga\" para entrar.");
    }
}
