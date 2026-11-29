package lt.cartogether.controller;

import jakarta.servlet.http.HttpServletRequest;
import lt.cartogether.dto.RegisterRequest;
import lt.cartogether.dto.UserResponse;
import lt.cartogether.model.Role;
import lt.cartogether.model.User;
import lt.cartogether.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserRepository userRepository;
    private final BCryptPasswordEncoder passwordEncoder;

    public AuthController(UserRepository userRepository, BCryptPasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public String register(@RequestBody RegisterRequest request){

        if (request.getName() == null || request.getName().isBlank() || request.getEmail() == null || request.getEmail().isBlank() || request.getPassword() == null || request.getPassword().isBlank()){
            throw new IllegalArgumentException("All fields are required");
        }

        String email = request.getEmail().trim().toLowerCase();

        if (userRepository.existsByEmail(email)){
            throw new IllegalArgumentException("Email already registered");
        }

        if (request.getPassword().length() < 8){
            throw new IllegalArgumentException("Password must contain at least 8 characters");
        }

        User user = new User();
        user.setName(request.getName().trim());
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setTenantId(1L);
        user.setRole(Role.USER);

        userRepository.save(user);

        return "Registration successful";
    }

    @GetMapping("/me")
    public UserResponse getCurrentUser(Principal principal){

        User user = userRepository.findByEmail(principal.getName());

        if (user == null){
            throw new IllegalStateException("User not found");
        }

        return new UserResponse(user.getId(), user.getName(), user.getEmail());
    }

    @GetMapping("/csrf")
    public String getCsrfToken(HttpServletRequest request){
        CsrfToken csrfToken = (CsrfToken) request.getAttribute(CsrfToken.class.getName());
        return csrfToken.getToken();
    }
}
