package com.obratech;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import com.obratech.entity.Usuario;
import com.obratech.entity.Contratista;
import com.obratech.entity.Cliente;
import com.obratech.repository.UsuarioRepository;
import com.obratech.repository.ContratistaRepository;
import com.obratech.repository.ClienteRepository;

import java.util.List;

@Component
public class DataSyncRunner implements ApplicationRunner {

    private final UsuarioRepository usuarioRepository;
    private final ContratistaRepository contratistaRepository;
    private final ClienteRepository clienteRepository;

    public DataSyncRunner(UsuarioRepository usuarioRepository,
                          ContratistaRepository contratistaRepository,
                          ClienteRepository clienteRepository) {
        this.usuarioRepository = usuarioRepository;
        this.contratistaRepository = contratistaRepository;
        this.clienteRepository = clienteRepository;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        // Sync existing Usuario rows into domain tables (safe idempotent operations)
        List<Usuario> usuarios = usuarioRepository.findAll();
        for (Usuario u : usuarios) {
            String role = u.getRole() != null ? u.getRole().toLowerCase() : "";
            try {
                if (role.contains("contractor") || role.contains("contratista")) {
                    Contratista existing = contratistaRepository.findByUsernameIgnoreCase(u.getUsername());
                    if (existing == null) {
                        Contratista c = new Contratista();
                        c.setUsername(u.getUsername());
                        c.setRole(u.getRole());
                        if (u.getUsername() != null && u.getUsername().contains("@")) {
                            c.setEmail(u.getUsername());
                            String local = u.getUsername().substring(0, u.getUsername().indexOf('@'));
                            String pretty = java.util.Arrays.stream(local.split("[._-]"))
                                    .filter(s -> s != null && !s.isBlank())
                                    .map(s -> s.substring(0,1).toUpperCase() + s.substring(1))
                                    .reduce((a,b) -> a + " " + b).orElse(local);
                            c.setNombre(pretty);
                        }
                        contratistaRepository.save(c);
                    }
                } else if (role.contains("client") || role.contains("cliente")) {
                    Cliente existing = clienteRepository.findAll().stream()
                            .filter(cl -> cl.getUsername() != null && cl.getUsername().equalsIgnoreCase(u.getUsername()))
                            .findFirst().orElse(null);
                    if (existing == null) {
                        Cliente cl = new Cliente();
                        cl.setUsername(u.getUsername());
                        cl.setRole(u.getRole());
                        clienteRepository.save(cl);
                    }
                }
            } catch (Exception ex) {
                // non-fatal, log to stdout for now
                System.out.println("DataSyncRunner: error syncing user " + u.getUsername() + " -> " + ex.getMessage());
            }
        }
    }
}
