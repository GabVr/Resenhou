
package com.example.Resenhou.Catalogo.Service;

import com.example.Resenhou.Catalogo.DTO.OpenLibraryLivroDTO;
import com.example.Resenhou.Catalogo.DTO.OpenLibraryResponseDTO;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;

@Service
public class OpenLibraryService {

    private final RestClient restClient;

    private static final String CAMPOS =
            "key,title,author_name,first_publish_year,cover_i," +
                    "edition_count,isbn,publisher,number_of_pages,publish_date";

    public OpenLibraryService(
            RestClient.Builder builder,
            @Value("${openlibrary.user-agent:Resenhou/1.0}") String userAgent
    ) {

        this.restClient = builder
                .baseUrl("https://openlibrary.org")
                .defaultHeader("User-Agent", userAgent)
                .build();
    }

    public List<OpenLibraryLivroDTO> buscarPorTitulo(String titulo) {

        OpenLibraryResponseDTO resposta = restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/search.json")
                        .queryParam("title", titulo)
                        .queryParam("fields", CAMPOS)
                        .queryParam("limit", 10)
                        .build())
                .retrieve()
                .body(OpenLibraryResponseDTO.class);

        return obterResultados(resposta);
    }

    public List<OpenLibraryLivroDTO> buscarPorIsbn(String isbn) {

        OpenLibraryResponseDTO resposta = restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/search.json")
                        .queryParam("isbn", isbn)
                        .queryParam("fields", CAMPOS)
                        .queryParam("limit", 10)
                        .build())
                .retrieve()
                .body(OpenLibraryResponseDTO.class);

        return obterResultados(resposta);
    }

    private List<OpenLibraryLivroDTO> obterResultados(
            OpenLibraryResponseDTO resposta
    ) {

        if (resposta == null || resposta.docs() == null) {
            return List.of();
        }

        return resposta.docs();
    }
}
