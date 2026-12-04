package cl.duoc.mpazpro.resultados.dto;

/** Respuesta de salida: estado de aprobación de un objetivo para un estudiante. */
public record AprobacionResponse(
        Integer estudianteId,
        Integer oaId,
        int intentos,
        double promedio,
        boolean aprobado
) {
}
