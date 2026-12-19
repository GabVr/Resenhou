package com.example.Resenhou.ResenhouWeb.Controller.page;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class AvaliacoesPageController {

    @GetMapping("/avaliacoes")
    public String avaliacoes() {
        return "avaliacoes";
    }
}