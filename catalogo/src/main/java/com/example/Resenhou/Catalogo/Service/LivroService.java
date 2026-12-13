package com.example.Resenhou.Catalogo.Service;

import com.example.Resenhou.Catalogo.Model.Autor;
import com.example.Resenhou.Catalogo.Model.Editora;
import com.example.Resenhou.Catalogo.Model.Livro;
import com.example.Resenhou.Catalogo.Repository.LivroRepository;
import com.example.Resenhou.Catalogo.Model.Genero;
import com.example.Resenhou.Catalogo.Repository.GeneroRepository;
import com.example.Resenhou.Exception.ResourceNotFound;
import org.springframework.beans.factory.annotation.Autowired;
import com.example.Resenhou.Catalogo.Repository.EditoraRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;
import com.example.Resenhou.Catalogo.Repository.AutorRepository;
import java.util.HashSet;
import java.util.Set;
import java.time.LocalDate;
import java.util.List;
import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;


@Service
public class LivroService {

    @Autowired
    private LivroRepository livroRepository;

    @Autowired
    private EditoraRepository editoraRepository;

    @Autowired
    private AutorRepository autorRepository;

    @Autowired
    private GeneroRepository generoRepository;

    @Autowired
    private ImagemService imagemService;

    public static void validarDataPublicacao(LocalDate dataPublicacao) {
        if (dataPublicacao == null || dataPublicacao.isAfter(LocalDate.now())) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.BAD_REQUEST,
                    "Informe uma data de publicação válida, até a data atual"
            );
        }
    }

    @Caching(
            put = {
                    @CachePut(
                            value = "livroPorId",
                            key = "#result.id",
                            condition = "#result != null && #result.id != null"
                    )
            },
            evict = {
                    @CacheEvict(value = "livroPorTitulo", allEntries = true),
                    @CacheEvict(value = "livroPorAutor", allEntries = true),
                    @CacheEvict(value = "livroPorEditora", allEntries = true)
            }
    )
    public Livro salvarLivro(Livro livro) {
        validarDataPublicacao(livro.getDataPublicacao());
        if (livro.getEditora() == null ||
                livro.getEditora().getId() == null) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.BAD_REQUEST,
                    "Informe a editora"
            );
        }

        Editora editora = editoraRepository
                .findById(livro.getEditora().getId())
                .orElseThrow(() ->
                        new ResourceNotFound("Editora não encontrada"));

        livro.setEditora(editora);

        if (livro.getAutores() == null || livro.getAutores().isEmpty()) {
            throw new org.springframework.web.server.ResponseStatusException(
                org.springframework.http.HttpStatus.BAD_REQUEST,
                "Informe pelo menos um autor"
            );
        }
        Set<Autor> autoresEncontrados = new HashSet<>();

        for (Autor referencia : livro.getAutores()) {
            if (referencia == null || referencia.getId() == null) {
                throw new org.springframework.web.server.ResponseStatusException(
                        org.springframework.http.HttpStatus.BAD_REQUEST,
                        "Informe o ID do autor"
                );
            }

            Autor autor = autorRepository.findById(referencia.getId())
                    .orElseThrow(() ->
                            new ResourceNotFound("Autor não encontrado"));

            autoresEncontrados.add(autor);
        }

        livro.setAutores(autoresEncontrados);
        Set<Genero> generosEncontrados = new HashSet<>();

        if (livro.getGeneros() != null) {
            for (Genero referencia : livro.getGeneros()) {
                if (referencia == null || referencia.getId() == null) {
                    throw new org.springframework.web.server.ResponseStatusException(
                            org.springframework.http.HttpStatus.BAD_REQUEST,
                            "Informe o ID do gênero"
                    );
                }

                Genero genero = generoRepository.findById(referencia.getId())
                        .orElseThrow(() ->
                                new ResourceNotFound("Gênero não encontrado"));

                generosEncontrados.add(genero);
            }
        }

        livro.setGeneros(generosEncontrados);
        return livroRepository.save(livro);
    }
    @Caching(evict = {
            @CacheEvict(value = "livroPorId", key = "#id"),
            @CacheEvict(value = "livroPorTitulo", allEntries = true),
            @CacheEvict(value = "livroPorAutor", allEntries = true),
            @CacheEvict(value = "livroPorEditora", allEntries = true)
    })
    public Livro atualizarFoto(Integer id, MultipartFile arquivo) {
        Livro livro = encontrarLivroPorId(id);

        String nomeArquivo = imagemService.salvar(arquivo);
        livro.setFotoId(nomeArquivo);

        return livroRepository.save(livro);
    }

    public Resource carregarFoto(Integer id) {
        Livro livro = encontrarLivroPorId(id);

        return imagemService.carregar(livro.getFotoId());
    }

    public List<Livro> encontrarTodosLivros(){
        return livroRepository.findAll();
    }

    @Cacheable(value = "livroPorId", key="#id")
    public Livro encontrarLivroPorId(Integer id){
        return livroRepository.findById(id).orElseThrow(() -> new ResourceNotFound("Não foi possível encontrar o livro por ID"));
    }

    @Cacheable(value = "livroPorTitulo", key="#titulo.trim().toLowerCase()")
    public List<Livro> encontrarLivroPorTitulo(String titulo){
        return livroRepository.findByTituloContainingIgnoreCase(titulo.trim());
    }

    @Cacheable(value = "livroPorAutor", key="#autor?.id")
    public Livro encontrarLivroPorAutor(Autor autor){
        return livroRepository.findByAutoresContainingIgnoreCase(autor).orElseThrow(() -> new ResourceNotFound("Não foi possível encontrar o livro por Autor"));
    }

    @Cacheable(value = "livroPorEditora", key="#editora?.id")
    public Livro encontrarLivroPorEditora(Editora editora){
        return livroRepository.findByEditoraContainingIgnoreCase(editora).orElseThrow(() -> new ResourceNotFound("Não foi possível encontrar o livro por Editora"));
    }

    @Caching(
            put={
                    @CachePut(value = "livroPorId", key="#result.id")
            },
            evict={
                    @CacheEvict(value = "livroPorTitulo",allEntries = true),
                    @CacheEvict(value = "livroPorAutor", allEntries = true),
                    @CacheEvict(value = "livroPorEditora", allEntries = true)
            }
    )
    public Livro atualizarLivroPorId(Integer id, Livro dadosLivro){
        Livro livroAtualizado = encontrarLivroPorId(id);
        livroAtualizado.setNome(dadosLivro.getNome());
        livroAtualizado.setSinopse(dadosLivro.getSinopse());
        livroAtualizado.setNumeroPaginas(dadosLivro.getNumeroPaginas());
        livroAtualizado.setIsbn(dadosLivro.getIsbn());
        livroAtualizado.setTituloOriginal(dadosLivro.getTituloOriginal());
        livroAtualizado.setTitulo(dadosLivro.getTitulo());
        livroAtualizado.setGeneros(dadosLivro.getGeneros());
        livroAtualizado.setDataPublicacao(dadosLivro.getDataPublicacao());
        livroAtualizado.setAutores(dadosLivro.getAutores());
        livroAtualizado.setEditora(dadosLivro.getEditora());
        return salvarLivro(livroAtualizado);
    }

    @Caching(
            evict = {
                    @CacheEvict(value = "livroPorId", key="#id"),
                    @CacheEvict(value = "livroPorTitulo",allEntries = true),
                    @CacheEvict(value = "livroPorAutor", allEntries = true),
                    @CacheEvict(value = "livroPorEditora", allEntries = true)
            }
    )
    public void deletarLivroPorId(int id){
        encontrarLivroPorId(id);
        livroRepository.deleteById(id);
    }
}
