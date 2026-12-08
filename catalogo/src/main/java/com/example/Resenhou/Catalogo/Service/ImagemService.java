package com.example.Resenhou.Catalogo.Service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import javax.imageio.ImageIO;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

@Service
public class ImagemService {

    private static final long TAMANHO_MAXIMO = 5L * 1024 * 1024;
    private static final long PIXELS_MAXIMOS = 20_000_000;

    private final Path pasta;

    public ImagemService(@Value("${app.upload-dir:./uploads}") String diretorio) {
        this.pasta = Path.of(diretorio).toAbsolutePath().normalize();
    }

    public String salvar(MultipartFile arquivo) {
        if (arquivo == null || arquivo.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Selecione uma imagem"
            );
        }

        if (arquivo.getSize() > TAMANHO_MAXIMO) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A imagem deve ter no máximo 5 MB"
            );
        }

        try (var entrada = ImageIO.createImageInputStream(
                arquivo.getInputStream())) {

            if (entrada == null) {
                throw imagemInvalida();
            }

            var leitores = ImageIO.getImageReaders(entrada);

            if (!leitores.hasNext()) {
                throw imagemInvalida();
            }

            var leitor = leitores.next();

            try {
                leitor.setInput(entrada);

                String formato = leitor.getFormatName();
                String extensao;

                if ("JPEG".equalsIgnoreCase(formato)) {
                    extensao = ".jpg";
                } else if ("PNG".equalsIgnoreCase(formato)) {
                    extensao = ".png";
                } else {
                    throw imagemInvalida();
                }

                long largura = leitor.getWidth(0);
                long altura = leitor.getHeight(0);

                if (largura <= 0 || altura <= 0
                        || largura * altura > PIXELS_MAXIMOS) {
                    throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "A imagem deve ter no máximo 20 milhões de pixels"
                    );
                }

                var imagem = leitor.read(0);

                if (imagem == null) {
                    throw imagemInvalida();
                }

                Files.createDirectories(pasta);

                String nome = UUID.randomUUID() + extensao;
                Path destino = pasta.resolve(nome);

                boolean gravou = ImageIO.write(
                        imagem,
                        extensao.equals(".jpg") ? "jpg" : "png",
                        destino.toFile()
                );

                if (!gravou) {
                    throw new IOException("Não foi possível gravar a imagem");
                }

                return nome;
            } finally {
                leitor.dispose();
            }
        } catch (javax.imageio.IIOException erro) {
            throw imagemInvalida();
        } catch (IOException erro) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Não foi possível processar ou salvar a imagem",
                    erro
            );
        }
    }
    public Resource carregar(String nomeArquivo) {
        if (nomeArquivo == null ||
                !nomeArquivo.matches(
                        "[a-f0-9]{8}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{12}\\.(jpg|png)"
                )) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Imagem não encontrada"
            );
        }

        Path arquivo = pasta.resolve(nomeArquivo).normalize();

        if (!arquivo.startsWith(pasta)
                || !Files.isRegularFile(arquivo)
                || !Files.isReadable(arquivo)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Imagem não encontrada"
            );
        }

        try {
            return new UrlResource(arquivo.toUri());
        } catch (IOException erro) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Não foi possível carregar a imagem",
                    erro
            );
        }
    }

    private ResponseStatusException imagemInvalida() {
        return new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Envie uma imagem JPEG ou PNG válida"
        );
    }
}