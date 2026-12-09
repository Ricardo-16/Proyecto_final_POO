package com.renta.interfaces;

import java.util.List;

/**
 * Contrato genérico de persistencia CRUD.
 * <p>
 * <b>Pilar POO — Abstracción:</b> desacopla los controladores y servicios de la
 * tecnología de almacenamiento concreta (SQLite JDBC).
 * </p>
 *
 * @param <T> tipo de entidad gestionada por el repositorio
 */
public interface IRepositorio<T> {

    /**
     * Persiste una nueva entidad y le asigna su identificador generado.
     *
     * @param entidad instancia a registrar
     * @return entidad persistida con su {@code id} asignado
     */
    T crear(T entidad);

    /**
     * Recupera todas las entidades registradas.
     *
     * @return lista de entidades (vacía si no existen registros)
     */
    List<T> obtenerTodos();

    /**
     * Busca una entidad por su llave primaria.
     *
     * @param id identificador único
     * @return entidad encontrada o {@code null} si no existe
     */
    T obtenerPorId(int id);

    /**
     * Reemplaza los datos de una entidad existente.
     *
     * @param id      identificador de la entidad a modificar
     * @param entidad nuevos valores validados
     * @return {@code true} si el registro existía y fue actualizado
     */
    boolean actualizar(int id, T entidad);

    /**
     * Elimina una entidad por su identificador.
     *
     * @param id identificador del registro a borrar
     * @return {@code true} si el registro existía y fue eliminado
     */
    boolean eliminar(int id);
}
