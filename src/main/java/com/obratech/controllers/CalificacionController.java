package com.obratech.controllers;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import com.obratech.entity.Calificacion;
import com.obratech.entity.Persona;
import com.obratech.entity.Proyecto;
import com.obratech.entity.Usuario;

import jakarta.servlet.http.HttpSession;
import java.util.List;

@Controller
@RequestMapping("/calificaciones")
public class CalificacionController {

    @Autowired
    private com.obratech.repository.CalificacionRepository calificacionRepository;

    @Autowired
    private com.obratech.repository.PersonaRepository personaRepository;

    @Autowired
    private com.obratech.repository.ProyectoRepository proyectoRepository;

    @Autowired
    private com.obratech.repository.ContratistaRepository contratistaRepository;

    // Lista de contratistas para calificar
    @GetMapping("/contratistas")
    public String contratistasParaCalificar(HttpSession session, Model model) {
        Usuario usuario = (Usuario) session.getAttribute("usuario");
        if (usuario == null) return "redirect:/desboard";

        List<com.obratech.entity.Contratista> contratistas = contratistaRepository.findAll();
        model.addAttribute("contratistas", contratistas);
        model.addAttribute("usuario", usuario);
        model.addAttribute("totalContratistas", contratistas.size());
        return "clientes/contratistas-para-calificar";
    }

    // Redirigir al formulario de calificación
    @GetMapping("/crearPorContratista/{proyectoId}/{contratistaId}")
    public String crearPorContratista(@PathVariable Long proyectoId, @PathVariable Long contratistaId, HttpSession session) {
        Usuario usuario = (Usuario) session.getAttribute("usuario");
        if (usuario == null) return "redirect:/desboard";

        Proyecto proyecto = proyectoRepository.findById(proyectoId).orElse(null);
        com.obratech.entity.Contratista cont = contratistaRepository.findById(contratistaId).orElse(null);

        if (proyecto == null || cont == null) return "redirect:/desboard";

        // Buscar o crear persona
        Persona persona = null;
        if (cont.getEmail() != null) {
            persona = personaRepository.findAll().stream()
                    .filter(p -> cont.getEmail().equalsIgnoreCase(p.getEmail()))
                    .findFirst().orElse(null);
        }

        if (persona == null) {
            persona = new Persona(cont.getNombre() + " " + cont.getApellido(), cont.getEmail());
            personaRepository.save(persona);
        }

        return "redirect:/calificaciones/crear/" + proyectoId + "/" + persona.getId();
    }

    // Formulario de calificación
    @GetMapping("/crear/{proyectoId}/{personaId}")
    public String formCalificar(@PathVariable Long proyectoId, @PathVariable Long personaId, HttpSession session, Model model) {
        Usuario usuario = (Usuario) session.getAttribute("usuario");
        if (usuario == null) return "redirect:/desboard";

        Proyecto proyecto = proyectoRepository.findById(proyectoId).orElse(null);
        Persona persona = personaRepository.findById(personaId).orElse(null);

        if (proyecto == null || persona == null) return "redirect:/desboard";

        // Revisar si ya existe calificación
        if (calificacionRepository.existsByProyectoIdAndContratistaId(proyectoId, personaId)) {
            Calificacion existing = calificacionRepository.findByContratistaId(personaId).stream()
                    .filter(c -> c.getProyecto() != null && c.getProyecto().getId().equals(proyectoId))
                    .findFirst().orElse(null);
            if (existing != null) return "redirect:/calificaciones/" + existing.getId() + "/editar";
        }

        model.addAttribute("proyecto", proyecto);
        model.addAttribute("contratista", persona);
        model.addAttribute("calificacion", new Calificacion());
        return "clientes/calificar";
    }

    // Crear calificación
    @PostMapping("/crear/{proyectoId}/{personaId}")
    public String crearCalificacion(@PathVariable Long proyectoId, @PathVariable Long personaId,
                                    Calificacion calificacion, HttpSession session) {
        try {
            Usuario usuario = (Usuario) session.getAttribute("usuario");
            if (usuario == null) return "redirect:/desboard";

            Proyecto proyecto = proyectoRepository.findById(proyectoId).orElse(null);
            Persona persona = personaRepository.findById(personaId).orElse(null);
            if (proyecto == null || persona == null) return "redirect:/desboard";

            // Evitar calificación duplicada
            if (calificacionRepository.existsByProyectoIdAndContratistaId(proyectoId, personaId)) {
                session.setAttribute("error", "Ya existe una calificación para este proyecto y contratista.");
                return "redirect:/calificaciones/contratistas";
            }

            calificacion.setContratista(persona);
            calificacion.setProyecto(proyecto);
            calificacion.setFecha(java.time.LocalDateTime.now());
            calificacionRepository.save(calificacion);

            // Recalcular promedio
            List<Calificacion> lista = calificacionRepository.findByContratistaId(personaId);
            double avg = lista.stream().mapToInt(Calificacion::getPuntuacion).average().orElse(0.0);
            if (persona.getEmail() != null) {
                com.obratech.entity.Contratista contratista = contratistaRepository.findAll().stream()
                        .filter(c -> persona.getEmail().equalsIgnoreCase(c.getEmail()))
                        .findFirst().orElse(null);
                if (contratista != null) {
                    contratista.setCalificacionPromedio(avg);
                    contratistaRepository.save(contratista);
                }
            }

            session.setAttribute("mensaje", "Calificación guardada.");
            return "redirect:/calificaciones/contratistas";

        } catch (Exception e) {
            return "redirect:/desboard";
        }
    }

    // Editar calificación existente
    @GetMapping("/{id}/editar")
    public String editarForm(@PathVariable Long id, HttpSession session, Model model) {
        try {
            Usuario usuario = (Usuario) session.getAttribute("usuario");
            if (usuario == null) return "redirect:/desboard";

            Calificacion calificacion = calificacionRepository.findById(id).orElse(null);
            if (calificacion == null || calificacion.getProyecto() == null) return "redirect:/desboard";

            model.addAttribute("proyecto", calificacion.getProyecto());
            model.addAttribute("contratista", calificacion.getContratista());
            model.addAttribute("calificacion", calificacion);
            return "clientes/calificar";

        } catch (Exception e) {
            return "redirect:/desboard";
        }
    }

    @PostMapping("/{id}/editar")
    public String editarCalificacion(@PathVariable Long id, Calificacion calificacionForm, HttpSession session) {
        try {
            Usuario usuario = (Usuario) session.getAttribute("usuario");
            if (usuario == null) return "redirect:/desboard";

            Calificacion calificacion = calificacionRepository.findById(id).orElse(null);
            if (calificacion == null || calificacion.getProyecto() == null) return "redirect:/desboard";

            calificacion.setPuntuacion(calificacionForm.getPuntuacion());
            calificacion.setComentario(calificacionForm.getComentario());
            calificacionRepository.save(calificacion);

            // Recalcular promedio
            List<Calificacion> lista = calificacionRepository.findByContratistaId(calificacion.getContratista().getId());
            double avg = lista.stream().mapToInt(Calificacion::getPuntuacion).average().orElse(0.0);
            if (calificacion.getContratista() != null && calificacion.getContratista().getEmail() != null) {
                com.obratech.entity.Contratista contratista = contratistaRepository.findAll().stream()
                        .filter(c -> calificacion.getContratista().getEmail().equalsIgnoreCase(c.getEmail()))
                        .findFirst().orElse(null);
                if (contratista != null) {
                    contratista.setCalificacionPromedio(avg);
                    contratistaRepository.save(contratista);
                }
            }

            session.setAttribute("mensaje", "Calificación actualizada.");
            return "redirect:/calificaciones/contratistas";

        } catch (Exception e) {
            return "redirect:/desboard";
        }
    }
}
