package com.rutaya.service.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

public record NotaRequest(
        @Min(value = 1, message = "Elige de 1 a 5 estrellas.")
        @Max(value = 5, message = "Elige de 1 a 5 estrellas.") int estrellas,
        @Size(max = 300, message = "El comentario es demasiado largo (máximo 300 letras).") String comentario
) {
}
