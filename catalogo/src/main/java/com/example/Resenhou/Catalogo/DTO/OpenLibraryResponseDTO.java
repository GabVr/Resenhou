
package com.example.Resenhou.Catalogo.DTO;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public record OpenLibraryResponseDTO(

        @JsonProperty("num_found")
        Integer quantidadeEncontrada,

        Integer start,

        List<OpenLibraryLivroDTO> docs

) {
}
