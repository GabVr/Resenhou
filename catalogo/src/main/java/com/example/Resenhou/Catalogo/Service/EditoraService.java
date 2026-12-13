package com.example.Resenhou.Catalogo.Service;


import com.example.Resenhou.Catalogo.Model.Editora;
import com.example.Resenhou.Catalogo.Repository.EditoraRepository;
import com.example.Resenhou.Exception.ResourceNotFound;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;

import java.util.List;


@Service
public class EditoraService {

    @Autowired
    private EditoraRepository editoraRepository;

    @Caching(
            put = {
                    @CachePut(
                            value = "editoraPorId",
                            key = "#result.idEditora",
                            condition = "#result != null && #result.idEditora != null"
                    )
            },
            evict = {
                    @CacheEvict(value = "editoraPorNome", allEntries = true)
            }
    )
    public Editora salvarEditora(Editora editora){
        return editoraRepository.save(editora);
    }

    public List<Editora> encontrarTodasEditoras(){
        return editoraRepository.findAll();
    }

    @Cacheable(value = "editoraPorId", key="#idEditora")
    public Editora encontrarEditoraPorId(Integer idEditora){
        return  editoraRepository.findById(idEditora).orElseThrow(() -> new ResourceNotFound("Não foi possível encontrar a editora por ID"));
    }

    @Cacheable(value = "editoraPorNome", key="#nomeEditora.trim().toLowerCase()")
    public List<Editora> encontrarEditoraPorNome(String nomeEditora){
        return editoraRepository.findByNomeContainingIgnoreCase(nomeEditora.trim());
    }

    @Caching(
            put={@CachePut(value = "editoraPorId", key="#result.idEditora")
            },
            evict = { @CacheEvict(value = "editoraPorNome", allEntries=true)}
    )
    public Editora atualizarEditoraPorId(Integer idEditora,Editora dadosEditora){
        Editora editoraAtualizada =  encontrarEditoraPorId(idEditora);
        editoraAtualizada.setNome(dadosEditora.getNome());
        editoraAtualizada.setPais(dadosEditora.getPais());
        editoraAtualizada.setSite(dadosEditora.getSite());
        editoraAtualizada.setLivros(dadosEditora.getLivros());
        editoraAtualizada.setFotoId(dadosEditora.getFotoId());
        return salvarEditora(editoraAtualizada);
    }

    @Caching(
            evict={
                    @CacheEvict(value = "editoraPorId", key="#idEditora"),
                    @CacheEvict(value = "editoraPorNome", allEntries=true)
            }
    )
    public void deletarEditoraPorId(int idEditora){
        encontrarEditoraPorId(idEditora);
        editoraRepository.deleteById(idEditora);
    }
}
