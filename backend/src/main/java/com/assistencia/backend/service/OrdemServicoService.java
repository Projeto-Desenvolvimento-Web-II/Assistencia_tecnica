package com.assistencia.backend.service;

import com.assistencia.backend.dto.OrdemRequest;
import com.assistencia.backend.dto.OrdemResponse;
import com.assistencia.backend.dto.OrdemUpdateRequest;
import com.assistencia.backend.exception.BusinessException;
import com.assistencia.backend.exception.ResourceNotFindException;
import com.assistencia.backend.messaging.event.OrdemSituacaoAlteradaEvent;
import com.assistencia.backend.messaging.producer.OrdemAlteradaEventProducer;
import com.assistencia.backend.model.*;
import com.assistencia.backend.repository.AparelhoRepository;
import com.assistencia.backend.repository.ItemOrdemRepository;
import com.assistencia.backend.repository.OrdemServicoRepository;
import com.assistencia.backend.repository.TecnicoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class OrdemServicoService {
    private final OrdemServicoRepository ordemRepository;
    private final AparelhoRepository aparelhoRepository;
    private final TecnicoRepository tecnicoRepository;
    private final ItemOrdemRepository itemRepository;
    private final OrdemAlteradaEventProducer producer;

    @CacheEvict(cacheNames = "ordens-lista", allEntries = true)
    @Transactional
    public OrdemServico abrir(OrdemRequest dados) {
        Aparelho aparelho = aparelhoRepository.findById(dados.getAparelhoId()).orElseThrow(() -> new ResourceNotFindException("Aparelho não encontrado"));
        Tecnico tecnico = buscarTecnicoAtivo(dados.getTecnicoId());
        List<OrdemServico> ordensAparelho = ordemRepository.findByAparelhoId(aparelho.getId());
        for (int i = 0; i < ordensAparelho.size(); i++) {
            OrdemServico existente = ordensAparelho.get(i);
            if (!encerrada(existente.getSituacao())) {
                throw new BusinessException("Este aparelho já possui uma ordem em andamento");
            }
        }

        OrdemServico ordem = new OrdemServico();
        ordem.setAparelho(aparelho);
        ordem.setTecnico(tecnico);
        ordem.setDefeitoRelatado(dados.getDefeitoRelatado());
        ordem.setDiagnostico(dados.getDiagnostico());
        ordem.setSituacao(SituacaoOrdem.Aberta);
        ordem.setDataAbertura(LocalDateTime.now());
        ordem= ordemRepository.save(ordem);
        publicarEventoSituacao(ordem, null);
        return ordem;
    }

    @Transactional(readOnly = true)
    public OrdemServico buscarPorId(Long id) {
        return ordemRepository.findById(id).orElseThrow(() -> new ResourceNotFindException("Ordem de serviço não encontrada"));
    }

    @Transactional(readOnly = true)
    public List<OrdemServico> buscar(SituacaoOrdem situacao, Long tecnicoId, String cliente) {
        return ordemRepository.buscar(situacao, tecnicoId, cliente == null ? "" : cliente.trim());
    }

    @Caching(evict = { @CacheEvict(cacheNames = "ordem", key = "#id"),
            @CacheEvict(cacheNames = "ordens-lista", allEntries = true)
    })
    @Transactional
    public OrdemServico atualizar(Long id, OrdemUpdateRequest dados) {
        OrdemServico ordem = buscarPorId(id);
        if (encerrada(ordem.getSituacao())) {
            throw new BusinessException("Não é possível editar uma ordem encerrada");
        }
        if (!ordem.getTecnico().getId().equals(dados.getTecnicoId())) {
            ordem.setTecnico(buscarTecnicoAtivo(dados.getTecnicoId()));
        }
        ordem.setDefeitoRelatado(dados.getDefeitoRelatado());
        ordem.setDiagnostico(dados.getDiagnostico());
        if (dados.getSituacao() != null) {
            ordem.setSituacao(dados.getSituacao());
        }
        return ordem;
    }

    @Caching(evict = {
            @CacheEvict(cacheNames = "ordem", key = "#id"),
            @CacheEvict(cacheNames = "ordens-lista", allEntries = true)
    })
    @Transactional
    public OrdemServico alterarSituacao(Long id, SituacaoOrdem destino) {
        OrdemServico ordem = buscarPorId(id);
        SituacaoOrdem atual = ordem.getSituacao();
        if (!irPara(atual,destino)) {
            throw new BusinessException("Transição inválida: de " + atual + " para " + destino);
        }

        ordem.setSituacao(destino);
        if (destino == SituacaoOrdem.Concluida) {
            ordem.setDataConclusao(LocalDateTime.now());
        }
        publicarEventoSituacao(ordem, atual);
        return ordem;
    }

    @Caching(evict = {
            @CacheEvict(cacheNames = "ordem", key = "#id"),
            @CacheEvict(cacheNames = "ordens-lista", allEntries = true)
    })
    @Transactional
    public void excluir(Long id) {
        OrdemServico ordem = buscarPorId(id);
        if (ordem.getSituacao() != SituacaoOrdem.Aberta) {
            throw new BusinessException("Não é possível excluir esta ordem pois o status não está em Aberto");
        }
        if (itemRepository.existsByOrdemId(id)) {
            throw new BusinessException("Não é possível excluir uma ordem que possui itens");
        }
        ordemRepository.delete(ordem);
    }

    @Transactional(readOnly = true)
    public BigDecimal calcularTotal(Long ordemId) {
        BigDecimal total = itemRepository.somarTotal(ordemId);
        return total == null ? BigDecimal.ZERO : total;
    }

    private Tecnico buscarTecnicoAtivo(Long tecnicoId) {
        Tecnico tecnico = tecnicoRepository.findById(tecnicoId).orElseThrow(() -> new ResourceNotFindException("Técnico não encontrado"));
        if (!tecnico.isAtivo()) {
            throw new BusinessException("O técnico está inativo");
        }
        return tecnico;
    }

    private boolean irPara(SituacaoOrdem atual, SituacaoOrdem destino) {
        if (atual == SituacaoOrdem.Aberta) {
            return destino == SituacaoOrdem.Em_execucao ||
                    destino == SituacaoOrdem.Cancelada;
        } else if (atual == SituacaoOrdem.Em_execucao) {
            return destino == SituacaoOrdem.Concluida ||
                    destino == SituacaoOrdem.Cancelada;
        } else {
            return false;
        }
    }

    private boolean encerrada(SituacaoOrdem situacao) {
        return situacao == SituacaoOrdem.Concluida || situacao == SituacaoOrdem.Cancelada;
    }

    private void publicarEventoSituacao(OrdemServico ordem, SituacaoOrdem anterior) {
        Cliente cliente = ordem.getAparelho().getCliente();
        OrdemSituacaoAlteradaEvent evento = new OrdemSituacaoAlteradaEvent(
                ordem.getId(),
                cliente.getNome(),
                cliente.getEmail(),
                ordem.getAparelho().getTipo(),
                anterior,
                ordem.getSituacao(),
                LocalDateTime.now()
        );
        producer.publicarAlteracao(evento);
    }

    @Cacheable(cacheNames = "ordem", key = "#id")
    @Transactional(readOnly = true)
    public OrdemResponse buscarResponsePorId(Long id) {
        OrdemServico ordem = buscarPorId(id);
        return new OrdemResponse(ordem, calcularTotal(id));
    }

    @Cacheable(cacheNames = "ordens-lista", key = "'todas'",
            condition = "#situacao == null and #tecnicoId == null and (#cliente == null or #cliente.isBlank())")
    @Transactional(readOnly = true)
    public List<OrdemResponse> listarResponse(SituacaoOrdem situacao, Long tecnicoId, String cliente) {
        List<OrdemServico> ordens = buscar(situacao, tecnicoId, cliente);
        List<OrdemResponse> resposta = new ArrayList<>();

        for (OrdemServico ordem : ordens) {
            resposta.add(new OrdemResponse(ordem, calcularTotal(ordem.getId())));
        }

        return resposta;
    }


}
