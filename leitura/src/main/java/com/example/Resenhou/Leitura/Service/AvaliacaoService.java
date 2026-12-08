package com.example.Resenhou.Leitura.Service;


import com.example.Resenhou.Exception.ResourceNotFound;
import com.example.Resenhou.Exception.UserNotFoundException;
import com.example.Resenhou.Leitura.Model.Avaliacao;
import com.example.Resenhou.Leitura.Repository.AvaliacaoRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.zip.DataFormatException;

@Service
public class AvaliacaoService {

    @Autowired
    private AvaliacaoRepository avaliacaoRepository;

    public static void validarDataAvaliacao(LocalDate dataAvaliacao) throws DataFormatException {
        if(dataAvaliacao.isAfter(LocalDate.now())) {
            throw new DataFormatException("Não pode ser posterior a data atual");
        }
    }

    @Caching(
            put = {
                    @CachePut(
                            value = "avaliacaoPorId",
                            key = "#result.id",
                            condition = "#result != null && #result.id != null"
                    )
            },
            evict = {
                    @CacheEvict(value = "avaliacaoPorUsuario", allEntries = true),
                    @CacheEvict(value = "avaliacaoPorLivro", allEntries = true)
            }
    )
    public Avaliacao salvarAvaliacao(Avaliacao avaliacao){
        try {
            validarDataAvaliacao(avaliacao.getData());
        } catch (DataFormatException e) {
            throw new RuntimeException(e);
        }
        return avaliacaoRepository.save(avaliacao);
    }

    public List<Avaliacao> encontrarTodasAvaliacoes(){
        return avaliacaoRepository.findAll();
    }

    @Cacheable(value = "avaliacaoPorUsuario", key="#usuarioId")
    public Avaliacao encontrarAvalicaoPorUsuario(Integer  usuarioId){
        return avaliacaoRepository.findByUsuarioId(usuarioId).orElseThrow(()-> new UserNotFoundException("Não foi possível encontrar o usuário por ID"));
    }

    @Cacheable(value = "avaliacaoPorId", key="#id")
    public Avaliacao encontrarAvaliacaoPorId(Integer id){
        return avaliacaoRepository.findById(id).orElseThrow( () -> new ResourceNotFound("Não foi possível encontrar a avaliação por meio do ID"));
    }

    @Cacheable(value = "avaliacaoPorLivro", key="#livroId")
    public Avaliacao encontrarAvaliacaoPorLivro(Integer livroId) {
        return avaliacaoRepository.findByLivroId(livroId).orElseThrow( () -> new ResourceNotFound("Não foi possível encontrar o livro por meio do ID"));
    }

    @Caching(
            evict = {
                    @CacheEvict(value = "avaliacaoPorId", key="#result.id"),
                    @CacheEvict(value = "avaliacaoPorUsuario", allEntries=true),
                    @CacheEvict(value = "avaliacaoPorLivro", allEntries=true)
            }
    )
    public Avaliacao atualizarAvaliacaoPorId(Integer idAvaliacao, Avaliacao DadosAvalicao){
        Avaliacao avaliacaoAtualizada = encontrarAvaliacaoPorId(idAvaliacao);
        avaliacaoAtualizada.setData(DadosAvalicao.getData());
        avaliacaoAtualizada.setNota(DadosAvalicao.getNota());
        avaliacaoAtualizada.setTexto(DadosAvalicao.getTexto());
        avaliacaoAtualizada.setLivroId(DadosAvalicao.getLivroId());
        avaliacaoAtualizada.setUsuarioId(DadosAvalicao.getUsuarioId());
        return salvarAvaliacao(avaliacaoAtualizada);
    }

    @Caching(
            evict = {
                    @CacheEvict(value = "avaliacaoPorId", key="#idAvaliacao"),
                    @CacheEvict(value = "avaliacaoPorUsuario", allEntries=true),
                    @CacheEvict(value = "avaliacaoPorLivro", allEntries=true)
            }
    )
    public void deletarAvaliacaoPorId(int idAvaliacao){
        encontrarAvaliacaoPorId(idAvaliacao);
        avaliacaoRepository.deleteById(idAvaliacao);
    }
}

