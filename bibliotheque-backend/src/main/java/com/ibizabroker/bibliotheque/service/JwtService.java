package com.ibizabroker.bibliotheque.service;

import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.dto.JwtRequest;
import com.ibizabroker.bibliotheque.dto.JwtResponse;
import com.ibizabroker.bibliotheque.dto.UserResponse;
import com.ibizabroker.bibliotheque.entity.Users;
import com.ibizabroker.bibliotheque.util.JwtUtil;
import org.springframework.context.annotation.Lazy;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.Set;

@Service
public class JwtService implements UserDetailsService {

    private final JwtUtil jwtUtil;

    private final UsersRepository userDao;

    private final AuthenticationManager authenticationManager;

    // @Lazy casse le cycle : l'AuthenticationManager depend de ce UserDetailsService.
    public JwtService(JwtUtil jwtUtil, UsersRepository userDao, @Lazy AuthenticationManager authenticationManager) {
        this.jwtUtil = jwtUtil;
        this.userDao = userDao;
        this.authenticationManager = authenticationManager;
    }

    /**
     * Verifie les identifiants et delivre un jeton.
     *
     * <p>Un couple refuse leve une {@link BadCredentialsException}, que le
     * gestionnaire global traduit en 401 portant le libelle
     * {@code INVALID_CREDENTIALS}. La methode enveloppait auparavant l'echec dans
     * une {@code java.lang.Exception} generique : la chaine de filtres finissait
     * par la traduire en 401, mais sans corps, et le libelle annonce par la
     * documentation OpenAPI n'apparaissait nulle part.
     */
    @Transactional(readOnly = true)
    public JwtResponse createJwtToken(JwtRequest jwtRequest) {
        String username = jwtRequest == null ? null : jwtRequest.getUsername();
        String password = jwtRequest == null ? null : jwtRequest.getPassword();

        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Le champ username est obligatoire.");
        }

        authenticate(username, password);

        UserDetails userDetails = loadUserByUsername(username);
        String newGeneratedToken = jwtUtil.generateToken(userDetails);

        Users user = userDao.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found with username: " + username));
        return new JwtResponse(UserResponse.de(user), newGeneratedToken);
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        Users user = userDao.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found with username: " + username));

        return new org.springframework.security.core.userdetails.User(
                user.getUsername(),
                user.getPassword(),
                getAuthority(user)
        );
    }

    private Set<SimpleGrantedAuthority> getAuthority(Users user) {
        Set<SimpleGrantedAuthority> authorities = new HashSet<>();
        if (user.getRole() != null) {
            user.getRole().forEach(role ->
                    authorities.add(new SimpleGrantedAuthority("ROLE_" + role.getRoleName())));
        }
        return authorities;
    }

    /**
     * Toutes les causes de rejet — mot de passe faux, compte inconnu, compte
     * desactive — ressortent sous le meme libelle. Les distinguer indiquerait a
     * un attaquant quels identifiants existent.
     */
    private void authenticate(String userName, String userPassword) {
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(userName, userPassword));
        } catch (AuthenticationException e) {
            throw new BadCredentialsException("INVALID_CREDENTIALS", e);
        }
    }
}
