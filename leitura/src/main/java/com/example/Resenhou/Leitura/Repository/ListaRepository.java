package com.example.Resenhou.Leitura.Repository;

import com.example.Resenhou.Leitura.Model.Lista;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ListaRepository extends JpaRepository<Lista, Integer> {

    @Override
    Optional<Lista> findById(Integer id);

    @Override
    List<Lista> findAll();

    @Override
    boolean existsById(Integer id);

    void deleteById(int id);

    List<Lista> findAllByUsuarioId(Integer usuarioId);
    List<Lista> findByPublicaTrueAndNomeContainingIgnoreCase(String nome);
    Optional<Lista> findByIdAndUsuarioId(Integer id, Integer usuarioId);

}
