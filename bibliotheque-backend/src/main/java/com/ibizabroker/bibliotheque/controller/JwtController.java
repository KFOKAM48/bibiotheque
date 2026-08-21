package com.ibizabroker.bibliotheque.controller;

import com.ibizabroker.bibliotheque.entity.JwtRequest;
import com.ibizabroker.bibliotheque.entity.JwtResponse;
import com.ibizabroker.bibliotheque.service.JwtService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@CrossOrigin
@Tag(name = "Authentification", description = "Connexion et obtention du jeton JWT utilisé pour protéger les autres endpoints.")
//@RequestMapping("/")
public class JwtController {

    @Autowired
    private JwtService jwtService;

    @PostMapping("/authenticate")
    @Operation(summary = "S'authentifier", description = "Renvoie l'utilisateur et son jeton JWT. "
            + "Exemple de corps : { \"username\": \"admin\", \"password\": \"admin123\" }. "
            + "Copiez le jwtToken obtenu dans le bouton **Authorize** (préfixe : Bearer).")
    public JwtResponse createJwtToken(@RequestBody JwtRequest jwtRequest) throws Exception {
        return jwtService.createJwtToken(jwtRequest);
    }
}