package com.aluno.projetoPro01.configs;

import java.util.HashSet;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import com.aluno.projetoPro01.models.Game;
import com.aluno.projetoPro01.models.User;
import com.aluno.projetoPro01.models.enums.ProfileEnum;
import com.aluno.projetoPro01.repositories.GameRepository;
import com.aluno.projetoPro01.repositories.UserRepository;

@Component
public class DatabaseSeeder implements CommandLineRunner {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private GameRepository gameRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Value("${app.bootstrap-admin.username:}")
    private String adminUsername;

    @Value("${app.bootstrap-admin.email:}")
    private String adminEmail;

    @Value("${app.bootstrap-admin.password:}")
    private String adminPassword;

    @Override
    public void run(String... args) throws Exception {
        seedAdminIfConfigured();

        // Garante a existência de ao menos um Game para os testes de rota protegida (GET /game/1)
        if (gameRepository.count() == 0) {
            Game game = new Game();
            game.setNomeGameJam("Odysplay Game Jam 2026");
            game.setTema("Exploração Espacial e Cyberpunk");
            game.setRegras("1. Jogo 100% original; 2. Desenvolvido durante o evento; 3. Sem assets protegidos por copyright.");
            game.setDescricaoGameJam("Maior Game Jam da comunidade Odysplay para desenvolvimento de protótipos rápidos.");
            game.setPremios("Troféu Digital Odysplay + R$ 5.000 em cursos de programação.");
            gameRepository.save(game);
        }
    }

    private void seedAdminIfConfigured() {
        boolean usernameConfigured = !adminUsername.isBlank();
        boolean emailConfigured = !adminEmail.isBlank();
        boolean passwordConfigured = !adminPassword.isBlank();

        if (!usernameConfigured && !emailConfigured && !passwordConfigured) {
            return;
        }
        if (!usernameConfigured || !emailConfigured || !passwordConfigured) {
            throw new IllegalStateException(
                    "Configure BOOTSTRAP_ADMIN_USERNAME, BOOTSTRAP_ADMIN_EMAIL and BOOTSTRAP_ADMIN_PASSWORD together.");
        }
        if (adminPassword.length() < 12) {
            throw new IllegalStateException("BOOTSTRAP_ADMIN_PASSWORD must contain at least 12 characters.");
        }

        User existing = userRepository.findByUsername(adminUsername).orElse(null);
        if (existing != null) {
            if (!existing.getProfiles().contains(ProfileEnum.ADMIN)) {
                throw new IllegalStateException(
                        "The configured bootstrap administrator username already belongs to a non-admin user.");
            }
            return;
        }
        if (userRepository.findByEmail(adminEmail).isPresent()) {
            throw new IllegalStateException("The configured bootstrap administrator email is already in use.");
        }

        User admin = new User();
        admin.setNome("Administrador OdysPlay");
        admin.setUsername(adminUsername);
        admin.setEmail(adminEmail);
        admin.setPassword(passwordEncoder.encode(adminPassword));
        admin.setProfiles(new HashSet<>(Set.of(ProfileEnum.ADMIN, ProfileEnum.USER)));
        userRepository.save(admin);
    }
}
