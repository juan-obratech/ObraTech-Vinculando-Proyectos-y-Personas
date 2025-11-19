
package com.obratech.controllers;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import com.obratech.entity.Contratista;
import com.obratech.entity.Usuario;
import com.obratech.repository.ContratistaRepository;

import jakarta.servlet.http.HttpSession;

@Controller
@RequestMapping("/contratistas")
public class ContratistaControllers {

    @Autowired
    private ContratistaRepository contratistaRepository;
    @Autowired
    private com.obratech.repository.PersonaRepository personaRepository;
    @Autowired
    private com.obratech.repository.CalificacionRepository calificacionRepository;
    @Autowired
    private com.obratech.repository.ProyectoRepository proyectoRepository;

    // Listar todos los contratistas
    @GetMapping
    public String listarContratistas(HttpSession session, Model model) {
        Usuario usuario = (Usuario) session.getAttribute("usuario");

        if (usuario == null) {
            return "redirect:/login";
        }

        List<Contratista> contratistas = contratistaRepository.findAll();
        model.addAttribute("contratistas", contratistas);
        model.addAttribute("usuario", usuario);
        model.addAttribute("totalContratistas", contratistas.size());

        return "listar-contratistas";
    }

    // Ver detalles de un contratista
    @GetMapping("/{id}")
    public String verDetallesContratista(
            @PathVariable Long id,
            HttpSession session,
            Model model) {

        Usuario usuario = (Usuario) session.getAttribute("usuario");

        if (usuario == null) {
            return "redirect:/login";
        }

        Contratista contratista = contratistaRepository.findById(id).orElse(null);

        if (contratista == null) {
            return "redirect:/contratistas";
        }

        model.addAttribute("contratista", contratista);
        // Intentar encontrar una Persona relacionada por email para mostrar calificaciones
        if (contratista != null && contratista.getEmail() != null) {
            com.obratech.entity.Persona persona = personaRepository.findAll()
                    .stream()
                    .filter(p -> p.getEmail() != null && p.getEmail().equalsIgnoreCase(contratista.getEmail()))
                    .findFirst().orElse(null);

            if (persona != null) {
                java.util.List<com.obratech.entity.Calificacion> calificaciones = calificacionRepository.findByContratistaId(persona.getId());
                model.addAttribute("calificaciones", calificaciones);
                model.addAttribute("personaId", persona.getId());
            }
        }
        model.addAttribute("usuario", usuario);
        return "detalles-contratista";
    }

    // Ver detalles por username (útil cuando tenemos el Usuario y no el id de Contratista)
    @GetMapping("/por-username/{username}")
    public String verPorUsername(@PathVariable String username, HttpSession session, Model model) {
        Usuario usuario = (Usuario) session.getAttribute("usuario");
        if (usuario == null) return "redirect:/login";

        // buscar contratista por username (case-insensitive)
        Contratista contratista = contratistaRepository.findByUsernameIgnoreCase(username);
        if (contratista == null) {
            return "redirect:/contratistas";
        }

        model.addAttribute("contratista", contratista);
        // Intentar encontrar persona relacionada por email para mostrar calificaciones
        if (contratista.getEmail() != null) {
            com.obratech.entity.Persona persona = personaRepository.findAll()
                    .stream()
                    .filter(p -> p.getEmail() != null && p.getEmail().equalsIgnoreCase(contratista.getEmail()))
                    .findFirst().orElse(null);

            if (persona != null) {
                java.util.List<com.obratech.entity.Calificacion> calificaciones = calificacionRepository.findByContratistaId(persona.getId());
                model.addAttribute("calificaciones", calificaciones);
                model.addAttribute("personaId", persona.getId());
            }
        }

        model.addAttribute("usuario", usuario);
        return "detalles-contratista";
    }

    // Mostrar formulario para crear contratista
    @GetMapping("/crear")
    public String mostrarFormularioCrear(HttpSession session, Model model) {
        Usuario usuario = (Usuario) session.getAttribute("usuario");

        if (usuario == null) {
            return "redirect:/login";
        }

        // Solo administradores pueden crear contratistas
        if (!usuario.getRole().equals("ROLE_ADMIN")) {
            return "redirect:/desboard";
        }

        model.addAttribute("contratista", new Contratista());
        model.addAttribute("usuario", usuario);
        return "crear-contratista";
    }
    // Creation, editing and deletion of contratistas is handled via the
    // registration flow. Admin-based creation/edit/delete endpoints removed
    // per project convention (contractors register themselves).

        // Proyectos asignados al contratista
    @GetMapping("/proyectos-asignados")
    public String proyectosAsignados(HttpSession session, Model model) {
        Usuario usuario = (Usuario) session.getAttribute("usuario");
        if (usuario == null) return "redirect:/login";

        // Buscar contratista por username
        Contratista contratista = contratistaRepository.findByUsernameIgnoreCase(usuario.getUsername());
        if (contratista == null) return "redirect:/desboard";

        // Buscar proyectos donde está asignado
        java.util.List<com.obratech.entity.Proyecto> proyectos = new java.util.ArrayList<>();
        // Suponiendo que Proyecto tiene el campo contratistaAsignado
        proyectos = proyectoRepository.findAll()
                .stream()
                .filter(p -> p.getContratistaAsignado() != null && p.getContratistaAsignado().getId().equals(contratista.getId()))
                .toList();
        model.addAttribute("proyectos", proyectos);
        model.addAttribute("usuario", usuario);
        return "contratista-proyectos-asignados";
    }

    // Buscar contratistas por especialidad
    @GetMapping("/buscar/{especialidad}")
    public String buscarPorEspecialidad(
            @PathVariable String especialidad,
            HttpSession session,
            Model model) {

        Usuario usuario = (Usuario) session.getAttribute("usuario");

        if (usuario == null) {
            return "redirect:/login";
        }

        List<Contratista> contratistas = contratistaRepository.findAll()
                .stream()
                .filter(c -> c.getEspecialidad() != null && 
                            c.getEspecialidad().toLowerCase().contains(especialidad.toLowerCase()))
                .toList();

        model.addAttribute("contratistas", contratistas);
        model.addAttribute("usuario", usuario);
        model.addAttribute("especialidad", especialidad);
        model.addAttribute("totalContratistas", contratistas.size());

        return "listar-contratistas";
    }

    @GetMapping("/para-calificar/{proyectoId}")
public String contratistasParaCalificar(
        @PathVariable Long proyectoId,
        HttpSession session,
        Model model) {

    Usuario usuario = (Usuario) session.getAttribute("usuario");
    if (usuario == null) return "redirect:/login";

    List<Contratista> contratistas = contratistaRepository.findAll();
    model.addAttribute("contratistas", contratistas);
    model.addAttribute("usuario", usuario);
    model.addAttribute("totalContratistas", contratistas.size());

    // Agregar proyectoId al modelo para Thymeleaf
    model.addAttribute("proyectoId", proyectoId);

    return "clientes/contratistas-para-calificar"; // tu plantilla HTML
}

}