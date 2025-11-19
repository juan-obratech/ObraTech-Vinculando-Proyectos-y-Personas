package com.obratech.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.obratech.entity.Postulacion;

public interface PostulacionRepository extends JpaRepository<Postulacion, Long> {
    List<Postulacion> findByProyectoId(Long proyectoId);
    List<Postulacion> findByUsuarioId(Long usuarioId);
    boolean existsByProyectoIdAndUsuarioId(Long proyectoId, Long usuarioId);
}
