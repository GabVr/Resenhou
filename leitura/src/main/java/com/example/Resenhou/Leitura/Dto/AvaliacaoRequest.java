package com.example.Resenhou.Leitura.Dto;

import com.example.Resenhou.Leitura.Model.Avaliacao;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record AvaliacaoRequest(
        @NotNull
        @Positive
        Integer livroId,

        @NotNull
        @DecimalMin("0.0")
        @DecimalMax("5.0")
        BigDecimal nota,

        @NotBlank
        @Size(max = 2000)
        String texto
) {
    public Avaliacao toEntity() {
        Avaliacao avaliacao = new Avaliacao();

        avaliacao.setLivroId(livroId);
        avaliacao.setNota(nota);
        avaliacao.setTexto(texto.trim());

        return avaliacao;
    }
}