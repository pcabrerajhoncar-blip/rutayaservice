package com.rutaya.service.controller;

import com.rutaya.service.dto.ApiResponse;
import com.rutaya.service.dto.ContactoDto;
import com.rutaya.service.dto.ContactoRequest;
import com.rutaya.service.security.AuthInterceptor;
import com.rutaya.service.service.ContactoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/contactos")
public class ContactoController {

    private final ContactoService contactoService;

    public ContactoController(ContactoService contactoService) {
        this.contactoService = contactoService;
    }

    @GetMapping
    public ApiResponse<List<ContactoDto>> listar(@RequestAttribute(AuthInterceptor.ATRIBUTO) String usuarioId) {
        return ApiResponse.ok(contactoService.listar(usuarioId));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<ContactoDto> crear(@RequestAttribute(AuthInterceptor.ATRIBUTO) String usuarioId,
                                           @Valid @RequestBody ContactoRequest request) {
        return ApiResponse.ok(contactoService.crear(usuarioId, request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Map<String, String>> eliminar(@RequestAttribute(AuthInterceptor.ATRIBUTO) String usuarioId,
                                                      @PathVariable String id) {
        contactoService.eliminar(usuarioId, id);
        return ApiResponse.ok(Map.of("id", id));
    }
}
