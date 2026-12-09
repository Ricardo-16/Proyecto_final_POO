package com.renta.controller;

import com.fasterxml.jackson.databind.exc.InvalidTypeIdException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.lang.Nullable;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.Map;

/**
 * Manejo global de excepciones: garantiza que ningún error escape sin control y que
 * todas las respuestas de error tengan el formato JSON {"error": "mensaje"}.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private static final String CLAVE_ERROR = "error";

    /** Validaciones de negocio (setters, días, descuento). */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Object> manejarArgumentoInvalido(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().body(Map.of(CLAVE_ERROR, ex.getMessage()));
    }

    /** Parámetros de URL con tipo incorrecto (ej. dias=abc o id=xyz). */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Object> manejarTipoParametro(MethodArgumentTypeMismatchException ex) {
        return ResponseEntity.badRequest()
                .body(Map.of(CLAVE_ERROR, "Valor inválido para el parámetro: " + ex.getName()));
    }

    /** Red de seguridad final: errores de BD u otros inesperados. */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> manejarErrorGeneral(Exception ex) {
        LOG.error("Error no controlado en la API", ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of(CLAVE_ERROR, "Error interno del servidor."));
    }

    /** Unifica el formato de las excepciones estándar de Spring MVC. */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex, @Nullable Object body, HttpHeaders headers,
            HttpStatusCode statusCode, WebRequest request) {
        return ResponseEntity.status(statusCode)
                .headers(headers)
                .body(Map.of(CLAVE_ERROR, construirMensaje(ex)));
    }

    private String construirMensaje(Exception ex) {
        if (ex instanceof HttpMessageNotReadableException) {
            return mensajeJsonInvalido(ex);
        }
        if (ex instanceof MissingServletRequestParameterException faltante) {
            return "Falta el parámetro requerido: " + faltante.getParameterName();
        }
        if (ex instanceof NoResourceFoundException) {
            return "Recurso no encontrado.";
        }
        return ex.getMessage();
    }

    /** Recorre la cadena de causas para recuperar el mensaje real de validación. */
    private String mensajeJsonInvalido(Throwable ex) {
        Throwable causa = ex;
        while (causa != null) {
            if (causa instanceof IllegalArgumentException) {
                return causa.getMessage();
            }
            if (causa instanceof InvalidTypeIdException) {
                return "El campo 'tipo' es obligatorio y debe ser AUTOMOVIL o MOTOCICLETA.";
            }
            causa = causa.getCause();
        }
        return "El cuerpo de la petición no es un JSON válido.";
    }
}
