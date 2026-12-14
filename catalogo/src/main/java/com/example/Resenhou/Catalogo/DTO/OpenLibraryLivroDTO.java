
package com.example.Resenhou.Catalogo.DTO;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public record OpenLibraryLivroDTO(

        String key,

        String title,

        @JsonProperty("author_name")
        List<String> autores,

        @JsonProperty("first_publish_year")
        Integer anoPrimeiraPublicacao,

        @JsonProperty("cover_i")
        Integer idCapa,

        @JsonProperty("edition_count")
        Integer quantidadeEdicoes,

        List<String> isbn,

        List<String> publisher,

        @JsonProperty("number_of_pages")
        Integer numeroPaginas,

        @JsonProperty("publish_date")
        List<String> datasPublicacao

) {

    public String getCapaUrl() {
        if (idCapa == null) {
            return null;
        }

        return "https://covers.openlibrary.org/b/id/" + idCapa + "-L.jpg";
    }
}
