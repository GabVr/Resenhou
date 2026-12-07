package com.example.Resenhou.Usuarios.Model;


import jakarta.persistence.Id;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Getter
@Setter
@Data
@Document(collection = "fotos")
public class Foto {
    @Id
    private String id;

    private String url;
    private Usuario usuario;
    private String nomeArquivo;
    private String tipoArquivo;
    private LocalDateTime upload;
}
