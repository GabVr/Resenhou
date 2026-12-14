package com.example.Resenhou.ResenhouWeb.Controller.api;

import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.CacheControl;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.bind.annotation.ExceptionHandler;

@RestController
@RequestMapping("/api/livros")
public class LivroApiController {

        private final RestClient catalogo = RestClient.builder()
                        .baseUrl("http://catalogo:8080")
                        .build();

        @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
        public String listar(HttpSession session) {
                String token = (String) session.getAttribute("accessToken");

                if (token == null) {
                        throw new ResponseStatusException(
                                        HttpStatus.UNAUTHORIZED,
                                        "Faça login para consultar os livros");
                }

                return catalogo.get()
                                .uri("/api/livros")
                                .headers(headers -> headers.setBearerAuth(token))
                                .retrieve()
                                .body(String.class);
        }

        public record ReferenciaRequest(Integer id) {
        }

        public record LivroRequest(
                        String nome,
                        String titulo,
                        String sinopse,
                        String isbn,
                        String tituloOriginal,
                        Integer numeroPaginas,
                        java.time.LocalDate dataPublicacao,
                        ReferenciaRequest editora,
                        java.util.List<ReferenciaRequest> autores,
                        java.util.List<ReferenciaRequest> generos) {
        }

        @PostMapping
        public String salvarLivro(HttpSession session, @RequestBody LivroRequest livro) {
                String token = (String) session.getAttribute("accessToken");

                if (token == null) {
                        throw new ResponseStatusException(
                                        HttpStatus.UNAUTHORIZED,
                                        "Faça login para cadastrar livros");
                }

                return catalogo.post()
                                .uri("/api/livros")
                                .headers(headers -> headers.setBearerAuth(token))
                                .contentType(MediaType.APPLICATION_JSON)
                                .body(livro)
                                .retrieve()
                                .body(String.class);
        }

        @PutMapping("/{id}")
        public String atualizarLivro(HttpSession session, @PathVariable Integer id, @RequestBody LivroRequest livro) {
                String token = (String) session.getAttribute("accessToken");

                if (token == null) {
                        throw new ResponseStatusException(
                                        HttpStatus.UNAUTHORIZED,
                                        "Faça login para atualizar livros");
                }

                return catalogo.put()
                                .uri("/api/livros/{id}", id)
                                .headers(headers -> headers.setBearerAuth(token))
                                .contentType(MediaType.APPLICATION_JSON)
                                .body(livro)
                                .retrieve()
                                .body(String.class);
        }

        @DeleteMapping("/{id}")
        public ResponseEntity<Void> excluirLivro(HttpSession session, @PathVariable Integer id) {
                String token = (String) session.getAttribute("accessToken");

                if (token == null) {
                        throw new ResponseStatusException(
                                        HttpStatus.UNAUTHORIZED,
                                        "Faça login para excluir livros");
                }

                catalogo.delete()
                                .uri("/api/livros/{id}", id)
                                .headers(headers -> headers.setBearerAuth(token))
                                .retrieve()
                                .toBodilessEntity();

                return ResponseEntity.noContent().build();
        }

        private String obterToken(HttpSession session) {
                String token = (String) session.getAttribute("accessToken");

                if (token == null) {
                        throw new ResponseStatusException(
                                        HttpStatus.UNAUTHORIZED,
                                        "Faça login para continuar");
                }

                return token;
        }

        @PostMapping(value = "/{id}/foto", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
        public String atualizarFoto(
                        HttpSession session,
                        @PathVariable Integer id,
                        @RequestParam("arquivo") MultipartFile arquivo) {
                String token = obterToken(session);

                var formulario = new LinkedMultiValueMap<String, Object>();
                formulario.add("arquivo", arquivo.getResource());

                return catalogo.post()
                                .uri("/api/livros/{id}/foto", id)
                                .headers(headers -> headers.setBearerAuth(token))
                                .contentType(MediaType.MULTIPART_FORM_DATA)
                                .body(formulario)
                                .retrieve()
                                .body(String.class);
        }

        @GetMapping("/{id}/foto")
        public ResponseEntity<byte[]> carregarFoto(
                        HttpSession session,
                        @PathVariable Integer id) {
                String token = obterToken(session);

                ResponseEntity<byte[]> resposta = catalogo.get()
                                .uri("/api/livros/{id}/foto", id)
                                .headers(headers -> headers.setBearerAuth(token))
                                .retrieve()
                                .toEntity(byte[].class);

                MediaType tipo = resposta.getHeaders().getContentType();

                if (tipo == null ||
                                !(MediaType.IMAGE_JPEG.equals(tipo)
                                                || MediaType.IMAGE_PNG.equals(tipo))) {
                        throw new ResponseStatusException(
                                        HttpStatus.BAD_GATEWAY,
                                        "O catálogo retornou uma imagem inválida");
                }

                return ResponseEntity.ok()
                                .contentType(tipo)
                                .cacheControl(CacheControl.noStore())
                                .body(resposta.getBody());
        }


        @GetMapping("/externo/openlibrary/titulo")
        public String buscarOpenLibraryPorTitulo(
                HttpSession session,
                @RequestParam String titulo) {

                String token = obterToken(session);

                return catalogo.get()
                        .uri(uriBuilder -> uriBuilder
                                .path("/api/livros/externo/openlibrary/titulo")
                                .queryParam("titulo", titulo)
                                .build())
                        .headers(headers -> headers.setBearerAuth(token))
                        .retrieve()
                        .body(String.class);
        }

        @GetMapping("/externo/openlibrary/isbn/{isbn}")
        public String buscarOpenLibraryPorIsbn(
                HttpSession session,
                @PathVariable String isbn) {

                String token = obterToken(session);

                return catalogo.get()
                        .uri("/api/livros/externo/openlibrary/isbn/{isbn}", isbn)
                        .headers(headers -> headers.setBearerAuth(token))
                        .retrieve()
                        .body(String.class);
        }


        @ExceptionHandler(RestClientResponseException.class)
        public ResponseEntity<byte[]> tratarErroCatalogo(
                        RestClientResponseException erro) {
                MediaType tipo = erro.getResponseHeaders() == null
                                ? null
                                : erro.getResponseHeaders().getContentType();

                return ResponseEntity.status(erro.getStatusCode())
                                .contentType(tipo == null
                                                ? MediaType.APPLICATION_OCTET_STREAM
                                                : tipo)
                                .body(erro.getResponseBodyAsByteArray());
        }

}