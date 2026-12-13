package com.example.Resenhou.Usuarios.Repository;


import com.example.Resenhou.Usuarios.Model.Usuario;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UsuarioRepository extends JpaRepository<Usuario, Integer> {


    @Override
    Optional<Usuario> findById(Integer id);

    @Override
    List<Usuario> findAll();

    Optional<Usuario> findByNomeContainingIgnoreCase(String nome);;


    Optional<Usuario> findByUsernameIgnoreCase(String username);
    @Override
    boolean existsById(Integer id);


    Optional<Usuario> findByEmail(String email);
    void deleteById(int id);
}
