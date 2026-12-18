package com.example.Resenhou.Leitura.Service;

import com.example.Resenhou.Exception.ResourceNotFound;
import com.example.Resenhou.Leitura.Config.UsuarioAtual;
import com.example.Resenhou.Leitura.Model.Avaliacao;
import com.example.Resenhou.Leitura.Repository.AvaliacaoRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
public class AvaliacaoService {

        @Autowired
        private AvaliacaoRepository avaliacaoRepository;

        @Autowired
        private UsuarioAtual usuarioAtual;

        @Autowired
        private CatalogoClient catalogoClient;

        private void validarAvaliacao(Avaliacao avaliacao) {
                BigDecimal nota = avaliacao.getNota();

                if (nota == null
                                || nota.compareTo(BigDecimal.ZERO) < 0
                                || nota.compareTo(new BigDecimal("5")) > 0
                                || nota.remainder(new BigDecimal("0.5"))
                                                .compareTo(BigDecimal.ZERO) != 0) {
                        throw new ResponseStatusException(
                                        HttpStatus.BAD_REQUEST,
                                        "A nota deve variar de 0 a 5 em intervalos de 0,5");
                }

                String texto = avaliacao.getTexto();

                if (texto == null || texto.isBlank()
                                || texto.length() > 2000) {
                        throw new ResponseStatusException(
                                        HttpStatus.BAD_REQUEST,
                                        "Informe um comentário de até 2.000 caracteres");
                }

                Integer livroId = avaliacao.getLivroId();

                if (livroId == null || livroId <= 0) {
                        throw new ResponseStatusException(
                                        HttpStatus.BAD_REQUEST,
                                        "Informe um livro válido");
                }

                catalogoClient.validarLivro(livroId);

                avaliacao.setTexto(texto.trim());
        }

        private Avaliacao encontrarMinhaAvaliacao(Integer id) {
                return avaliacaoRepository
                                .findByIdAndUsuarioId(id, usuarioAtual.getId())
                                .orElseThrow(() -> new ResourceNotFound("Avaliação não encontrada"));
        }

        @Transactional
        @Caching(put = {
                        @CachePut(value = "avaliacaoPorId", key = "#result.id")
        }, evict = {
                        @CacheEvict(value = "avaliacaoPorUsuario", allEntries = true),
                        @CacheEvict(value = "avaliacaoPorLivro", allEntries = true)
        })
        public Avaliacao salvarAvaliacao(Avaliacao avaliacao) {
                avaliacao.setId(null);
                avaliacao.setUsuarioId(usuarioAtual.getId());
                avaliacao.setData(LocalDate.now());

                validarAvaliacao(avaliacao);

                return avaliacaoRepository.save(avaliacao);
        }

        public List<Avaliacao> encontrarTodasAvaliacoes() {
                return avaliacaoRepository.findAll();
        }

        @Cacheable(value = "avaliacaoPorUsuario", key = "#usuarioId")
        public List<Avaliacao> encontrarAvalicaoPorUsuario(Integer usuarioId) {
                return avaliacaoRepository.findAllByUsuarioId(usuarioId);
        }

        @Cacheable(value = "avaliacaoPorId", key = "#id")
        public Avaliacao encontrarAvaliacaoPorId(Integer id) {
                return avaliacaoRepository.findById(id)
                                .orElseThrow(() -> new ResourceNotFound("Avaliação não encontrada"));
        }

        @Cacheable(value = "avaliacaoPorLivro", key = "#livroId")
        public List<Avaliacao> encontrarAvaliacaoPorLivro(Integer livroId) {
                return avaliacaoRepository.findAllByLivroId(livroId);
        }

        @Transactional
        @Caching(put = {
                        @CachePut(value = "avaliacaoPorId", key = "#result.id")
        }, evict = {
                        @CacheEvict(value = "avaliacaoPorUsuario", allEntries = true),
                        @CacheEvict(value = "avaliacaoPorLivro", allEntries = true)
        })
        public Avaliacao atualizarAvaliacaoPorId(
                        Integer idAvaliacao,
                        Avaliacao dados) {
                Avaliacao avaliacao = encontrarMinhaAvaliacao(idAvaliacao);

                validarAvaliacao(dados);

                avaliacao.setNota(dados.getNota());
                avaliacao.setTexto(dados.getTexto());
                avaliacao.setLivroId(dados.getLivroId());

                return avaliacaoRepository.save(avaliacao);
        }

        @Transactional
        @Caching(evict = {
                        @CacheEvict(value = "avaliacaoPorId", key = "#idAvaliacao"),
                        @CacheEvict(value = "avaliacaoPorUsuario", allEntries = true),
                        @CacheEvict(value = "avaliacaoPorLivro", allEntries = true)
        })
        public void deletarAvaliacaoPorId(int idAvaliacao) {
                Avaliacao avaliacao = encontrarMinhaAvaliacao(idAvaliacao);

                avaliacaoRepository.delete(avaliacao);
        }

        public List<Avaliacao> encontrarMinhasAvaliacoes() {
                return avaliacaoRepository.findAllByUsuarioId(
                                usuarioAtual.getId());
        }
}