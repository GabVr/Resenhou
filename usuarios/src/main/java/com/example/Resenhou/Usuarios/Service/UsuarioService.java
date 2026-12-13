package com.example.Resenhou.Usuarios.Service;

import com.example.Resenhou.Exception.DataFormatException;
import com.example.Resenhou.Exception.NameErrorException;
import com.example.Resenhou.Exception.UserNotFoundException;
import com.example.Resenhou.Usuarios.Dto.AtualizarSenhaDTO;
import com.example.Resenhou.Usuarios.Model.Usuario;
import com.example.Resenhou.Usuarios.Repository.UsuarioRepository;
import com.resend.core.exception.ResendException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import com.example.Resenhou.Usuarios.Model.UsuarioTipo;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;
import java.time.LocalDate;
import java.util.List;


@Service
public class UsuarioService {


    @Autowired
    private UsuarioRepository usuarioRepository;

    private static final Logger logger =
            LoggerFactory.getLogger(UsuarioService.class);

    @Autowired
    private EmailService emailService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private ImagemService imagemService;
    
    @Caching(evict = {
            @CacheEvict(
                    value = "usuarioPorUsername",
                    key = "#username.toLowerCase()"
            ),
            @CacheEvict(value = "usuarioPorId", allEntries = true),
            @CacheEvict(value = "usuarioPorNome", allEntries = true)
    })
    public void atualizarFoto(String username, MultipartFile arquivo) {
        Usuario usuario = encontrarPorUsername(username);

        String nomeArquivo = imagemService.salvar(arquivo);
        usuario.setFotoId(nomeArquivo);

        usuarioRepository.save(usuario);
    }

    public Resource carregarFoto(String username) {
        Usuario usuario = encontrarPorUsername(username);

        return imagemService.carregar(usuario.getFotoId());
    }

    public static void validarDataCadastro(LocalDate dataCadastro) {
        if(dataCadastro.isAfter(LocalDate.now())){
            throw new DataFormatException("Não pode ser posterior a data atual");
        }
    }

    private String limparCpf(String cpf) {
        if (cpf == null) {
            return null;
        }

        return cpf.replaceAll("\\D", "");
    }

    @Cacheable(value = "usuarioPorUsername", key = "#username.toLowerCase()")
    public Usuario encontrarPorUsername(String username) {
        return usuarioRepository.findByUsernameIgnoreCase(username)
                .orElseThrow(() ->
                        new UserNotFoundException("Usuário não encontrado"));
    }

    @Caching(
            put = {
                    @CachePut(value = "usuarioPorId", key = "#result.id", condition = "#result != null && #result.id != null"),
                    @CachePut(value = "usuarioPorUsername", key = "#result.username.toLowerCase()", condition = "#result != null && #result.username != null")
            },
            evict = {
                    @CacheEvict(value = "usuarioPorNome", allEntries = true)
            }
    )
    public Usuario salvarUsuario(Usuario usuario) {

        validarDataCadastro(usuario.getDataCadastro());

        usuario.setCpf(limparCpf(usuario.getCpf()));
        usuario.setSenha(passwordEncoder.encode(usuario.getSenha()));
        return usuarioRepository.save(usuario);
    }

    public Usuario cadastrarUsuario(Usuario usuario) {
        usuario.setId(null);
        usuario.setTipo(UsuarioTipo.USUARIO);

        Usuario novoUsuario = salvarUsuario(usuario);

        try {
            String mensagem = """
                <h2>Olá, %s!</h2>
                <p>Seja muito bem-vindo(a) ao <strong>Resenhou</strong>!</p>
                <p>Sua conta foi criada com sucesso.</p>
                <p>Agora você pode descobrir livros, compartilhar avaliações
                e organizar suas histórias favoritas.</p>
                <p>Esperamos que aproveite nossa comunidade!</p>
                <br>
                <p><strong>Equipe Resenhou</strong></p>
                """.formatted(novoUsuario.getNome());

            emailService.enviarEmail(
                    novoUsuario.getEmail(),
                    "Bem-vindo ao Resenhou!",
                    mensagem
            );

        } catch (ResendException e) {
            logger.error("Não foi possível enviar o e-mail de boas-vindas.", e);
        }

        return novoUsuario;
    }

    @Cacheable(value ="usuarioPorNome", key="#nomeUsuario.toLowerCase()")
    public Usuario encontrarUsuarioPorNome(String nomeUsuario){
        return usuarioRepository.findByNomeContainingIgnoreCase(nomeUsuario).orElseThrow(() -> new NameErrorException("O nome desse usuário não foi encontrado."));
    }

    @Cacheable(value ="usuarioPorId", key="#idUsuario")
    public Usuario encontrarUsuarioId(Integer idUsuario){
    return usuarioRepository.findById(idUsuario).orElseThrow( () -> new UserNotFoundException("Não foi possível encontrar o usuário por meio do ID"));
    }

    public List<Usuario> encontrarTodosUsuarios(){
        return usuarioRepository.findAll();
    }

    @Caching(
            put = {
                    @CachePut(value = "usuarioPorId", key = "#result.id"),
                    @CachePut(value = "usuarioPorUsername", key = "#result.username.toLowerCase()")
            },
            evict = {
                    @CacheEvict(value = "usuarioPorNome", allEntries = true)
            }
    )
    public Usuario atualizarUsuarioPorId(Integer idUsuario, Usuario DadosUsuario){
        Usuario usuarioAtualizado = encontrarUsuarioId(idUsuario);
        usuarioAtualizado.setNome(DadosUsuario.getNome());
        usuarioAtualizado.setEmail(DadosUsuario.getEmail());
        usuarioAtualizado.setCpf(DadosUsuario.getCpf());
        usuarioAtualizado.setSenha(DadosUsuario.getSenha());
        return salvarUsuario(usuarioAtualizado);
    }

    @Caching(
            put = {
                    @CachePut(value = "usuarioPorId", key = "#result.id"),
                    @CachePut(value = "usuarioPorUsername", key = "#result.username.toLowerCase()")
            },
            evict = {
                    @CacheEvict(value = "usuarioPorNome", allEntries = true)
            }
    )
    public Usuario atualizarPerfil(
        String username,
        String nome,
        String biografia
    ) {
        Usuario usuario = encontrarPorUsername(username);

        usuario.setNome(nome.trim());
        usuario.setBiografia(
                biografia == null || biografia.isBlank()
                        ? null
                        : biografia.trim()
        );

        return usuarioRepository.save(usuario);
    }

    @Caching(evict = {
            @CacheEvict(value = "usuarioPorId", allEntries = true),
            @CacheEvict(value = "usuarioPorUsername", allEntries = true)
    })
    public void atualizarSenha(AtualizarSenhaDTO dados) {

        Usuario usuario = usuarioRepository.findByEmail(dados.getEmail())
                .orElseThrow(() -> new UserNotFoundException(
                        "Não encontramos uma conta com esse e-mail."
                ));

        if (!passwordEncoder.matches(
                dados.getSenhaAtual(),
                usuario.getSenha()
        )) {
            throw new IllegalArgumentException("A senha atual está incorreta.");
        }

        if (dados.getSenhaAtual().equals(dados.getNovaSenha())) {
            throw new IllegalArgumentException(
                    "A nova senha não pode ser igual à senha atual."
            );
        }

        usuario.setSenha(passwordEncoder.encode(dados.getNovaSenha()));

        usuarioRepository.save(usuario);

        try {
            String mensagem = """
                <h2>Olá, %s!</h2>
                <p>Sua senha do Resenhou foi atualizada com sucesso.</p>
                <p>Se você não realizou essa alteração, entre em contato conosco.</p>
                <p><strong>Equipe Resenhou</strong></p>
                """.formatted(usuario.getNome());

            emailService.enviarEmail(
                    usuario.getEmail(),
                    "Sua senha foi atualizada!",
                    mensagem
            );

        } catch (ResendException e) {
            logger.error("Não foi possível enviar o e-mail de confirmação.", e);
        }
    }

    @Caching(evict = {
            @CacheEvict(value = "usuarioPorId", key = "#idUsuario"),
            @CacheEvict(value = "usuarioPorUsername", allEntries = true),
            @CacheEvict(value = "usuarioPorNome", allEntries = true)
    })
    public void deletarUsuarioPorId(int idUsuario){
        if(!usuarioRepository.existsById(idUsuario)){
            throw new UserNotFoundException("Usuário não foi encontrado.");
        }
        usuarioRepository.deleteById(idUsuario);
    }
}