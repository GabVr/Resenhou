package com.example.Resenhou.ResenhouWeb.Controller.api;

import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.CacheControl;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/perfil")
public class PerfilApiController {

    private final RestClient usuarios;

    public PerfilApiController(
            @Value("${services.usuarios.url}") String url
    ) {
        usuarios = RestClient.builder()
                .baseUrl(url)
                .build();
    }

    public record PerfilRequest(
            String nome,
            String biografia
    ) {}

    private String obterToken(HttpSession session) {
        String token = (String) session.getAttribute("accessToken");

        if (token == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Faça login para acessar seu perfil"
            );
        }

        return token;
    }

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public String consultar(HttpSession session) {
        return usuarios.get()
                .uri("/api/usuarios/me")
                .headers(headers ->
                        headers.setBearerAuth(obterToken(session)))
                .retrieve()
                .body(String.class);
    }

    @PutMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public String atualizar(
            HttpSession session,
            @RequestBody PerfilRequest dados
    ) {
        return usuarios.put()
                .uri("/api/usuarios/me")
                .headers(headers ->
                        headers.setBearerAuth(obterToken(session)))
                .contentType(MediaType.APPLICATION_JSON)
                .body(dados)
                .retrieve()
                .body(String.class);
    }

    @PostMapping(
        value = "/foto",
        consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<Void> atualizarFoto(
        HttpSession session,
        @RequestParam("arquivo") MultipartFile arquivo
    ) {
        String token = obterToken(session);

        var formulario = new LinkedMultiValueMap<String, Object>();
        formulario.add("arquivo", arquivo.getResource());

        usuarios.post()
            .uri("/api/usuarios/me/foto")
            .headers(headers -> headers.setBearerAuth(token))
            .contentType(MediaType.MULTIPART_FORM_DATA)
            .body(formulario)
            .retrieve()
            .toBodilessEntity();

        return ResponseEntity.noContent().build();
    }

    @GetMapping("/foto")
    public ResponseEntity<byte[]> carregarFoto(HttpSession session) {
        String token = obterToken(session);

        ResponseEntity<byte[]> resposta = usuarios.get()
            .uri("/api/usuarios/me/foto")
            .headers(headers -> headers.setBearerAuth(token))
            .retrieve()
            .toEntity(byte[].class);

        MediaType tipo = resposta.getHeaders().getContentType();

        if (tipo == null ||
                !(MediaType.IMAGE_JPEG.equals(tipo)
                        || MediaType.IMAGE_PNG.equals(tipo))) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "O serviço de usuários retornou uma imagem inválida"
                );
        }

        return ResponseEntity.ok()
                .contentType(tipo)
                .cacheControl(CacheControl.noStore())
                .body(resposta.getBody());
        }

    @ExceptionHandler(RestClientResponseException.class)
    public ResponseEntity<byte[]> tratarErro(
            RestClientResponseException erro
    ) {
        MediaType tipo = erro.getResponseHeaders() == null
                ? null
                : erro.getResponseHeaders().getContentType();

        return ResponseEntity.status(erro.getStatusCode())
                .contentType(tipo == null
                        ? MediaType.APPLICATION_JSON
                        : tipo)
                .body(erro.getResponseBodyAsByteArray());
    }
}