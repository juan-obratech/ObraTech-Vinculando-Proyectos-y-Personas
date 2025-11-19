
package com.obratech.repository;

import com.obratech.entity.Contratista;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ContratistaRepository extends JpaRepository<Contratista, Long> {
	Contratista findByUsername(String username);
	// case-insensitive lookup to avoid mismatches between Usuario.username and Contratista.username
	Contratista findByUsernameIgnoreCase(String username);
}
