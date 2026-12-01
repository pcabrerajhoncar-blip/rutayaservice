package com.rutaya.service.repository;

import com.rutaya.service.entity.Empresa;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EmpresaRepository extends JpaRepository<Empresa, Integer> {

    List<Empresa> findAllByOrderByNombreAsc();
}
