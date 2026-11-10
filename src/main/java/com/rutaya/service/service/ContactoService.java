package com.rutaya.service.service;

import com.rutaya.service.dto.ContactoDto;
import com.rutaya.service.dto.ContactoRequest;
import com.rutaya.service.entity.Contacto;
import com.rutaya.service.exception.BadRequestException;
import com.rutaya.service.exception.NotFoundException;
import com.rutaya.service.repository.ContactoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/** Personas de confianza (máximo 5). Solo se guarda nombre y teléfono. */
@Service
public class ContactoService {

    private static final int MAXIMO = 5;

    private final ContactoRepository contactoRepository;

    public ContactoService(ContactoRepository contactoRepository) {
        this.contactoRepository = contactoRepository;
    }

    @Transactional(readOnly = true)
    public List<ContactoDto> listar(String usuarioId) {
        return contactoRepository.findByUsuarioIdOrderByCreadoAsc(usuarioId).stream().map(ContactoDto::de).toList();
    }

    @Transactional
    public ContactoDto crear(String usuarioId, ContactoRequest r) {
        String telefono = r.telefono().replaceAll("[^0-9]", "");
        if (telefono.length() < 7 || telefono.length() > 15) {
            throw new BadRequestException("Escribe un teléfono válido (solo números).");
        }
        if (contactoRepository.countByUsuarioId(usuarioId) >= MAXIMO) {
            throw new BadRequestException("Puedes tener hasta " + MAXIMO + " personas de confianza.");
        }
        Contacto c = new Contacto(UUID.randomUUID().toString(), usuarioId, r.nombre().trim(), telefono,
                System.currentTimeMillis());
        return ContactoDto.de(contactoRepository.save(c));
    }

    @Transactional
    public void eliminar(String usuarioId, String id) {
        Contacto c = contactoRepository.findByIdAndUsuarioId(id, usuarioId)
                .orElseThrow(() -> new NotFoundException("No se encontró el contacto."));
        contactoRepository.delete(c);
    }
}
