package recipefinder.backend.service;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import recipefinder.backend.dto.AuthResponse;
import recipefinder.backend.dto.CurrentUserResponse;
import recipefinder.backend.entity.AppUser;
import recipefinder.backend.repository.UserRepository;
import recipefinder.backend.security.JwtService;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final UserRepository userRepository;

    public AuthService(AuthenticationManager authenticationManager,
                       JwtService jwtService,
                       UserRepository userRepository) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.userRepository = userRepository;
    }

    public AuthResponse login(String username, String password) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(username, password));

        String token = jwtService.generateToken(authentication);
        UserDetails principal = (UserDetails) authentication.getPrincipal();
        return AuthResponse.builder()
                .accessToken(token)
                .tokenType("Bearer")
                .username(principal.getUsername())
                .roles(principal.getAuthorities().stream().map(a -> a.getAuthority()).collect(Collectors.toList()))
                .expiresInSeconds(jwtService.getExpirationSeconds())
                .build();
    }

    public CurrentUserResponse currentUser(Authentication authentication) {
        if (authentication == null || !(authentication.getPrincipal() instanceof UserDetails)) {
            throw new UsernameNotFoundException("No authenticated user available");
        }
        UserDetails principal = (UserDetails) authentication.getPrincipal();
        return CurrentUserResponse.builder()
                .authenticated(true)
                .username(principal.getUsername())
                .roles(principal.getAuthorities().stream().map(a -> a.getAuthority()).collect(Collectors.toList()))
                .build();
    }

    public AppUser getSeedUser(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found: " + username));
    }

    public List<AppUser> listUsers() {
        return userRepository.findAll();
    }
}

