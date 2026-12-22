package com.dota2coach.api.service;

import com.dota2coach.core.model.AceiteTermos;
import com.dota2coach.core.repository.AceiteTermosRepository;
import java.time.Clock;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Aceite dos termos de uso. Assinar o Pro é um contrato: só quem tem 18 anos ou mais e aceitou a versão atual dos
 * termos pode pagar. Mudou o texto dos termos, sobe {@link #VERSAO} e todo mundo aceita de novo antes de assinar.
 */
@Service
public class TermosService {

    /** Versão atual dos termos (a mesma da página /termos do site). */
    public static final String VERSAO = "2027-01";

    private final AceiteTermosRepository aceites;
    private final Clock clock;

    public TermosService(AceiteTermosRepository aceites, Clock clock) {
        this.aceites = aceites;
        this.clock = clock;
    }

    public Optional<AceiteTermos> aceite(long accountId) {
        return aceites.findById(accountId);
    }

    /** Se a conta aceitou a versão atual e confirmou a maioridade. */
    public boolean aceitouAtual(long accountId) {
        return aceites.findById(accountId).filter(a -> VERSAO.equals(a.getVersao()) && a.isMaiorIdade()).isPresent();
    }

    /**
     * Guarda o aceite da versão que o jogador leu.
     *
     * @throws CobrancaException se a versão não é a atual ou se ele não confirmou a maioridade
     */
    @Transactional
    public AceiteTermos aceitar(long accountId, String versao, boolean maiorIdade) {
        if (!VERSAO.equals(versao)) {
            throw new CobrancaException(CobrancaException.Reason.TERMS_REQUIRED, "Os termos mudaram. Recarregue a página e leia a versão nova.");
        }
        if (!maiorIdade) {
            throw new CobrancaException(CobrancaException.Reason.TERMS_REQUIRED, "A assinatura é só para quem tem 18 anos ou mais.");
        }
        AceiteTermos a = aceites.findById(accountId)
                .orElseGet(() -> new AceiteTermos(accountId, versao, true, clock.instant()));
        a.aceitar(versao, true, clock.instant());
        return aceites.save(a);
    }
}
