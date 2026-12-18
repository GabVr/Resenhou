package com.example.Resenhou.Leitura.Repository;

import com.example.Resenhou.Leitura.Model.Avaliacao;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface AvaliacaoRepository extends JpaRepository<Avaliacao, Integer> {

    @Override
    Optional<Avaliacao> findById(Integer id);

    boolean existsById(Integer id);

    @Override
    List<Avaliacao> findAll();

    List<Avaliacao> findByNota(BigDecimal nota);

    Optional<Avaliacao> findByUsuarioId(Integer usuarioId);

    Optional<Avaliacao> findByLivroId(Integer livroId);

    void deleteById(int integer);

    List<Avaliacao> findAllByUsuarioId(Integer usuarioId);

    List<Avaliacao> findAllByLivroId(Integer livroId);

    Optional<Avaliacao> findByIdAndUsuarioId(
            Integer id,
            Integer usuarioId
    );
}
