package com.example.Resenhou.ResenhouWeb.Controller.api;

import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/avaliacoes")
public class AvaliacaoApiController {

    private final RestClient leitura = RestClient.builder()
            .baseUrl("http://leitura:8080")
            .build();

    public record AvaliacaoRequest(
            Integer livroId,
            BigDecimal nota,
            String texto) {
    }

    private String obterToken(HttpSession session) {
        String token = (String) session.getAttribute("accessToken");

        if (token == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Faça login para consultar ou publicar avaliações");
        }

        return token;
    }

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public String listar(HttpSession session) {
        String token = obterToken(session);

        return leitura.get()
                .uri("/api/avaliacoes")
                .headers(headers -> headers.setBearerAuth(token))
                .retrieve()
                .body(String.class);
    }

    @GetMapping(value = "/buscar/livro", produces = MediaType.APPLICATION_JSON_VALUE)
    public String buscarPorLivro(
            HttpSession session,
            @RequestParam Integer livroId) {
        String token = obterToken(session);

        return leitura.get()
                .uri(builder -> builder
                        .path("/api/avaliacoes/buscar/livro")
                        .queryParam("livroId", livroId)
                        .build())
                .headers(headers -> headers.setBearerAuth(token))
                .retrieve()
                .body(String.class);
    }

    @GetMapping(value = "/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    public String buscarPorId(
            HttpSession session,
            @PathVariable Integer id) {
        String token = obterToken(session);

        return leitura.get()
                .uri("/api/avaliacoes/{id}", id)
                .headers(headers -> headers.setBearerAuth(token))
                .retrieve()
                .body(String.class);
    }

    @PostMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<String> salvar(
            HttpSession session,
            @RequestBody AvaliacaoRequest dados) {
        String token = obterToken(session);

        String resposta = leitura.post()
                .uri("/api/avaliacoes")
                .headers(headers -> headers.setBearerAuth(token))
                .contentType(MediaType.APPLICATION_JSON)
                .body(dados)
                .retrieve()
                .body(String.class);

        return ResponseEntity.status(HttpStatus.CREATED)
                .contentType(MediaType.APPLICATION_JSON)
                .body(resposta);
    }

    @PutMapping(value = "/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    public String atualizar(
            HttpSession session,
            @PathVariable Integer id,
            @RequestBody AvaliacaoRequest dados) {
        String token = obterToken(session);

        return leitura.put()
                .uri("/api/avaliacoes/{id}", id)
                .headers(headers -> headers.setBearerAuth(token))
                .contentType(MediaType.APPLICATION_JSON)
                .body(dados)
                .retrieve()
                .body(String.class);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(
            HttpSession session,
            @PathVariable Integer id) {
        String token = obterToken(session);

        leitura.delete()
                .uri("/api/avaliacoes/{id}", id)
                .headers(headers -> headers.setBearerAuth(token))
                .retrieve()
                .toBodilessEntity();

        return ResponseEntity.noContent().build();
    }

    @ExceptionHandler(RestClientResponseException.class)
    public ResponseEntity<byte[]> tratarErro(
            RestClientResponseException erro) {
        MediaType tipo = erro.getResponseHeaders() == null
                ? null
                : erro.getResponseHeaders().getContentType();

        return ResponseEntity.status(erro.getStatusCode())
                .contentType(tipo == null
                        ? MediaType.APPLICATION_JSON
                        : tipo)
                .body(erro.getResponseBodyAsByteArray());
    }

    @GetMapping(value = "/minhas", produces = MediaType.APPLICATION_JSON_VALUE)
    public String listarMinhas(HttpSession session) {
        String token = obterToken(session);

        return leitura.get()
                .uri("/api/avaliacoes/minhas")
                .headers(headers -> headers.setBearerAuth(token))
                .retrieve()
                .body(String.class);
    }
}