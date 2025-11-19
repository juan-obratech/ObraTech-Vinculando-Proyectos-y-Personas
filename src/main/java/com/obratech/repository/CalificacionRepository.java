
package com.obratech.repository;

import com.obratech.entity.Calificacion;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CalificacionRepository extends JpaRepository<Calificacion, Long> {
	List<Calificacion> findByContratistaId(Long contratistaId);
	boolean existsByProyectoIdAndContratistaId(Long proyectoId, Long contratistaId);
}
