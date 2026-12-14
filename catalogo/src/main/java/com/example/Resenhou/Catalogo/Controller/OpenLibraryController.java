
package com.example.Resenhou.Catalogo.Controller;

import com.example.Resenhou.Catalogo.DTO.OpenLibraryLivroDTO;
import com.example.Resenhou.Catalogo.Service.OpenLibraryService;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/livros/externo/openlibrary")
public class OpenLibraryController {

    private final OpenLibraryService openLibraryService;

    public OpenLibraryController(OpenLibraryService openLibraryService) {
        this.openLibraryService = openLibraryService;
    }

    @GetMapping("/titulo")
    public List<OpenLibraryLivroDTO> buscarPorTitulo(
            @RequestParam String titulo
    ) {

        if (titulo == null || titulo.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "O título do livro deve ser informado."
            );
        }

        return openLibraryService.buscarPorTitulo(titulo);
    }

    @GetMapping("/isbn/{isbn}")
    public List<OpenLibraryLivroDTO> buscarPorIsbn(
            @PathVariable String isbn
    ) {

        if (isbn == null || isbn.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "O ISBN deve ser informado."
            );
        }

        return openLibraryService.buscarPorIsbn(isbn);
    }
}
