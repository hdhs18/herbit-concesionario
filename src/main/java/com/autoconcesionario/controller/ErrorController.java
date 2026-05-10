package com.autoconcesionario.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class ErrorController implements org.springframework.boot.web.servlet.error.ErrorController {

    @GetMapping("/error")
    public String handleError(HttpServletRequest request, Model model) {
        Object status = request.getAttribute("jakarta.servlet.error.status_code");
        Object message = request.getAttribute("jakarta.servlet.error.message");
        Object exception = request.getAttribute("jakarta.servlet.error.exception");

        model.addAttribute("status", status != null ? status : "???");
        model.addAttribute("message", message != null ? message : "Error desconocido");
        model.addAttribute("exception", exception != null ? exception.toString() : "Sin detalle");

        return "error";
    }
}