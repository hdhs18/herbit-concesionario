package com.autoconcesionario.controller;

import com.autoconcesionario.entity.Usuario;
import com.autoconcesionario.service.UsuarioService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AuthController {

    private final UsuarioService usuarioService;

    public AuthController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/registro")
    public String mostrarRegistro() {
        return "registro";
    }

    @PostMapping("/registro")
    public String procesarRegistro(
            @RequestParam String nombre,
            @RequestParam String email,
            @RequestParam String telefono,
            @RequestParam String password,
            @RequestParam String confirmarPassword,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (!password.equals(confirmarPassword)) {
            model.addAttribute("error", "Las contraseñas no coinciden");
            return "registro";
        }

        if (usuarioService.existeEmail(email)) {
            model.addAttribute("error", "Ya existe una cuenta con ese correo");
            return "registro";
        }

        Usuario usuario = new Usuario();
        usuario.setNombre(nombre);
        usuario.setEmail(email);
        usuario.setTelefono(telefono);
        usuario.setPassword(password);
        usuario.setRol("CLIENTE");
        usuario.setActivo(true);

        usuarioService.guardar(usuario);

        redirectAttributes.addFlashAttribute("registro", true);
        return "redirect:/login?registro=true";
    }

    @GetMapping("/")
    public String raiz() {
        return "redirect:/inicio";
    }

    /**
     * Redirige al admin a /admin y al cliente a /dashboard
     * después del login exitoso.
     */
    @GetMapping("/inicio")
    public String inicio(org.springframework.security.core.Authentication auth) {
        if (auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"))) {
            return "redirect:/admin";
        }
        return "redirect:/dashboard";
    }
}
