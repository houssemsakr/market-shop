package com.example.marketshop.services;


import com.example.marketshop.models._Role;
import com.example.marketshop.models._Token;
import com.example.marketshop.models._User;
import com.example.marketshop.repositories.TokenRepository;
import com.example.marketshop.repositories.UserRepository;
import com.example.marketshop.request.*;
import com.example.marketshop.utils.MailService;
import jakarta.mail.MessagingException;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@AllArgsConstructor
public class UserService {


    private final UserRepository userRepository;
    private  final PasswordEncoder passwordEncoder;
    private  final AuthenticationManager authenticationManager;
    private  final JwtEncoder jwtEncoder;
    private final TokenRepository tokenRepository;
    private final MailService mailService;



    public void register(RegisterRequest registerRequest) {
        if (userRepository.findByEmail(registerRequest.getEmail()).isPresent()) {
            throw new IllegalArgumentException("This email is already in use.");
        }
        if (userRepository.findByUserName(registerRequest.getUserName()).isPresent()) {
            throw new IllegalArgumentException("This username has been taken.");
        }

        _User user = _User.builder()
                .fullName(registerRequest.getFullName())
                .email(registerRequest.getEmail())
                .userName(registerRequest.getUserName())
                .birthDate(registerRequest.getBirthDate())
                .role(_Role.ROLE_USER)
                .password(passwordEncoder.encode(registerRequest.getPassword()))
                .isEnabled(true)
                .build();
        userRepository.save(user);
    }
    public JwtToken Login(LoginRequest loginRequest) {
        try {
            System.out.println("=== LOGIN ATTEMPT ===");
            System.out.println("LoginRequest object: " + loginRequest);
            System.out.println("Email from request: " + loginRequest.getEmail());
            System.out.println("Password from request: " + loginRequest.getPassword());

            if (loginRequest.getEmail() == null || loginRequest.getEmail().isEmpty()) {
                System.out.println("ERROR: Email is null or empty!");
                throw new IllegalArgumentException("Email is required");
            }

            var auth = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            loginRequest.getEmail(),
                            loginRequest.getPassword()));

            System.out.println("=== LOGIN SUCCESS ===");
            return new JwtToken(createToken(auth));

        } catch (DisabledException e) {
            System.out.println("=== ACCOUNT DISABLED ===");
            throw new IllegalArgumentException("The account has been disabled");
        } catch (BadCredentialsException e) {
            System.out.println("=== BAD CREDENTIALS ===");
            throw new IllegalArgumentException("Incorrect credentials");
        } catch (Exception e) {
            System.out.println("=== OTHER ERROR ===");
            e.printStackTrace();
            throw new RuntimeException("Incorrect credentials");
        }
    }
    private String createToken(Authentication authentication) {
        // Récupérer l'utilisateur depuis la base de données
        String email = authentication.getName();
        _User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        var claims = JwtClaimsSet.builder()
                .issuer("self")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(60 * 300))
                .subject(authentication.getName())
                .claim("username", user.getUsername())
                .claim("userId", user.getId())
                .claim("fullName", user.getFullName())
                .claim("role", user.getRole().name())
                .claim("scope", createScope(authentication))
                .build();

        JwtEncoderParameters jwtEncoderParameters = JwtEncoderParameters.from(claims);
        return jwtEncoder.encode(jwtEncoderParameters).getTokenValue();
    }
    private String createScope(Authentication authentication) {
        return authentication.getAuthorities().stream().map(a -> a.getAuthority()).collect(Collectors.joining(" "));
    }

    private String generateToken() {
        return UUID.randomUUID().toString().substring(0, 8);
    }

    private Date getExpirationDate() {
        return new Date(System.currentTimeMillis() + 1000 * 60 * 10);
    }

    public void createAdmin(RegisterRequest registerRequest) {
        if (userRepository.findByUserName(registerRequest.getUserName()).isEmpty()
                && userRepository.findByEmail(registerRequest.getEmail()).isEmpty()) {
            _User user = _User.builder()
                    .userName(registerRequest.getUserName())
                    .email(registerRequest.getEmail())
                    .password(passwordEncoder.encode(registerRequest.getPassword()))
                    .isEnabled(true)
                    .role(_Role.ROLE_ADMIN)
                    .build();
            userRepository.save(user);
        }
    }
    public List<_User> getUser() {
        return userRepository.findAll().stream().filter(user->user.getRole().equals(_Role.ROLE_USER)).toList();
    }



    public _User getById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));
    }
    public _User getByUsername(String username) {
        return userRepository.findByUserName(username).orElseThrow(() -> new IllegalArgumentException("user not found"));

    }
    public _User getByEmail(String email) {
        return userRepository.findByEmail(email).orElseThrow(() -> new IllegalArgumentException("user not found"));

    }
    public void resetPassword(ResetPasswordRequest request) {
        _User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new IllegalArgumentException("there is no user with this email!"));
        _Token token = tokenRepository.findByUserEmail(request.getEmail());

        if (request.getNewPassword().equals(request.getConfirmPassword()) &&
                request.getTokenText().equals(token.getTokenText())) {

            user.setPassword(passwordEncoder.encode(request.getNewPassword()));
            tokenRepository.deleteById(token.getId_token());
        } else {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Something went wrong");
        }
    }
    public void sendToken(String email) {
        Optional<_User> user = userRepository.findByEmail(email);
        if (user.isPresent()) {
            String tokenText = this.generateToken();
            _Token existingToken = tokenRepository.findByUserEmail(email);
            if (existingToken != null) {
                tokenRepository.deleteById(existingToken.getId_token());
            }
            _Token tokenToSave = new _Token();
            tokenToSave.setTokenText(tokenText);
            tokenToSave.setExpiryDate(this.getExpirationDate());
            tokenToSave.setUser(user.get());
            _Token token = tokenRepository.save(tokenToSave);
            if (token == null) {
                throw new RuntimeException("Failed to save token");
            }

            try {
                mailService.sendEmail(user.get().getEmail(), "Reset_Password",
                        "Here is your reset token: " + token.getTokenText());
            } catch (MessagingException e) {
                throw new RuntimeException(e.getMessage());
            }


        } else {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No such user with provided email");
        }
    }
    public void verifiedToken(VerifiedTokenRequest request) {
        Date dateNow = new Date(System.currentTimeMillis());
        _Token token = tokenRepository.findByUserEmail(request.getEmail());
        Date expDateCurrentToken = token.getExpiryDate();
        int result = dateNow.compareTo(expDateCurrentToken);
        if (result > 0) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "The link has expired.");
        }
        if (!request.getTokenText().equals(token.getTokenText())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Wrong token provided");
        }
    }

    // Méthode requise par NotificationService
    public List<_User> getUsersByRole(_Role role) {
        return userRepository.findByRole(role);
    }
    // Méthode requise par NotificationService
    public _User getUserById(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("Utilisateur non trouvé avec l'ID : " + userId));
    }

}
