package com.churrasqueiro.gestao.service;

import com.churrasqueiro.gestao.dto.FuncionarioRequestDTO;
import com.churrasqueiro.gestao.dto.FuncionarioResponseDTO;
import com.churrasqueiro.gestao.dto.LoginRequestDTO;
import com.churrasqueiro.gestao.dto.LoginResponseDTO;
import com.churrasqueiro.gestao.model.Funcionario;
import com.churrasqueiro.gestao.repository.FuncionarioRepository;
import com.churrasqueiro.gestao.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class FuncionarioService {

    private final FuncionarioRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public FuncionarioService(
            FuncionarioRepository repository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional(readOnly = true)
    public List<FuncionarioResponseDTO> listarTodos() {
        return repository.findAll().stream()
                .map(FuncionarioResponseDTO::fromEntity)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public FuncionarioResponseDTO buscarPorId(Long id) {
        Funcionario funcionario = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Funcionário não encontrado com o ID: " + id));
        return FuncionarioResponseDTO.fromEntity(funcionario);
    }

    @Transactional
    public FuncionarioResponseDTO salvar(FuncionarioRequestDTO dto) {
        if (dto.getSenha() == null || dto.getSenha().isBlank()) {
            throw new RuntimeException("A senha é obrigatória");
        }
        if (repository.existsByEmail(dto.getEmail())) {
            throw new RuntimeException("Já existe um funcionário cadastrado com o e-mail: " + dto.getEmail());
        }

        Funcionario funcionario = Funcionario.builder()
                .nome(dto.getNome())
                .email(dto.getEmail())
                .senha(passwordEncoder.encode(dto.getSenha()))
                .cargo(dto.getCargo())
                .ativo(true)
                .build();

        Funcionario salvo = repository.save(funcionario);
        return FuncionarioResponseDTO.fromEntity(salvo);
    }

    @Transactional
    public FuncionarioResponseDTO atualizar(Long id, FuncionarioRequestDTO dto) {
        Funcionario funcionario = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Funcionário não encontrado com o ID: " + id));

        if (!funcionario.getEmail().equalsIgnoreCase(dto.getEmail()) && repository.existsByEmail(dto.getEmail())) {
            throw new RuntimeException("Já existe outro funcionário cadastrado com o e-mail: " + dto.getEmail());
        }

        funcionario.setNome(dto.getNome());
        funcionario.setEmail(dto.getEmail());
        funcionario.setCargo(dto.getCargo());
        if (dto.getSenha() != null && !dto.getSenha().isBlank()) {
            funcionario.setSenha(passwordEncoder.encode(dto.getSenha()));
        }
        if (dto.getAtivo() != null) {
            funcionario.setAtivo(dto.getAtivo());
        }

        Funcionario atualizado = repository.save(funcionario);
        return FuncionarioResponseDTO.fromEntity(atualizado);
    }

    @Transactional
    public void deletar(Long id) {
        if (!repository.existsById(id)) {
            throw new RuntimeException("Funcionário não encontrado com o ID: " + id);
        }
        repository.deleteById(id);
    }

    @Transactional(readOnly = true)
    public LoginResponseDTO autenticar(LoginRequestDTO dto) {
        Funcionario funcionario = repository.findByEmail(dto.getEmail())
                .orElseThrow(() -> new RuntimeException("Credenciais inválidas: e-mail não encontrado."));

        boolean senhaValida = passwordEncoder.matches(dto.getSenha(), funcionario.getSenha())
                || funcionario.getSenha().equals(dto.getSenha());

        if (!senhaValida) {
            throw new RuntimeException("Credenciais inválidas: senha incorreta.");
        }

        if (Boolean.FALSE.equals(funcionario.getAtivo())) {
            throw new RuntimeException("Este funcionário está inativo no sistema.");
        }

        String token = jwtService.gerarToken(funcionario);

        return LoginResponseDTO.builder()
                .id(funcionario.getId())
                .nome(funcionario.getNome())
                .email(funcionario.getEmail())
                .cargo(funcionario.getCargo())
                .token(token)
                .mensagem("Login realizado com sucesso!")
                .build();
    }
}
