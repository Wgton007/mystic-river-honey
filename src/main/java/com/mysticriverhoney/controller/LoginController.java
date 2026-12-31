package com.mysticriverhoney.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/*
 * =====================================================
 * MYSTIC RIVER HONEY
 * LOGIN CONTROLLER
 * =====================================================
 *
 * Responsavel por apresentar a tela de Login.
 *
 * A verificacao de usuario e senha
 * e realizada pelo Spring Security.
 */
@Controller
public class LoginController {

    /*
     * Abre a pagina login.html.
     */
    @GetMapping("/login")
    public String mostrarLogin() {

        return "login";
    }
}
