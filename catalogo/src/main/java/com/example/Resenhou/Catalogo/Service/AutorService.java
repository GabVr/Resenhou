package com.example.Resenhou.Catalogo.Service;


import com.example.Resenhou.Catalogo.Model.Autor;
import com.example.Resenhou.Catalogo.Repository.AutorRepository;
import com.example.Resenhou.Exception.DataFormatException;
import com.example.Resenhou.Exception.ResourceNotFound;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.stereotype.Service;
import org.springframework.core.io.Resource;
import java.time.LocalDate;
import java.util.List;


@Service
public class AutorService {

    @Autowired
    private AutorRepository autorRepository;
    
    @Autowired    
    private ImagemService imagemService;

    public static void validarDataNascimento(LocalDate dataNascimento) {
        if(dataNascimento.isAfter(LocalDate.now())) {
            throw new DataFormatException("Não pode ser posterior a data de nascimento");
        }
    }

    public Autor atualizarFoto(Integer id, MultipartFile arquivo) {
        Autor autor = encontrarAutorPorId(id);
        String nomeArquivo = imagemService.salvar(arquivo);
        autor.setFotoId(nomeArquivo);
        return autorRepository.save(autor);
    }

    public Autor salvarAutor(Autor autor) {
        validarDataNascimento(autor.getDataNascimento());
        return autorRepository.save(autor);
    }

    public List<Autor> encontrarTodosAutores() {
        return autorRepository.findAll();
    }

    public Autor encontrarAutorPorId(Integer id) {
        return autorRepository.findById(id).orElseThrow(() -> new ResourceNotFound("Não foi possível encontrar autor por ID"));
    }

    public List<Autor> encontrarAutorPorNome(String nomeAutor) {
        return autorRepository.findByNomeContainingIgnoreCase(nomeAutor);
    }

    public Autor atualizarAutorPorId(Integer id, Autor dadosAutor) {
        Autor autorAtualizado = encontrarAutorPorId(id);

        autorAtualizado.setNome(dadosAutor.getNome());
        autorAtualizado.setBiografia(dadosAutor.getBiografia());
        autorAtualizado.setNacionalidade(dadosAutor.getNacionalidade());
        autorAtualizado.setLivros(dadosAutor.getLivros());
        autorAtualizado.setDataNascimento(dadosAutor.getDataNascimento());
        return salvarAutor(autorAtualizado);
    }

    public Resource carregarFoto(Integer id) {
        Autor autor = encontrarAutorPorId(id);

        return imagemService.carregar(autor.getFotoId());
    }

    public void deletarAutorPorId(int id) {
        encontrarAutorPorId(id);
        autorRepository.deleteById(id);
    }
}
