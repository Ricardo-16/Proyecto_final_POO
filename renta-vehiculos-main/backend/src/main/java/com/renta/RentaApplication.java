package com.renta;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Punto de entrada de la API REST del Sistema de Renta de Vehículos (Spring Boot + SQLite JDBC).
 */
@SpringBootApplication
public class RentaApplication {

	/**
	 * Arranca el contenedor embebido de Spring Boot en el puerto configurado (8080 por defecto).
	 *
	 * @param args argumentos de línea de comandos
	 */
	public static void main(String[] args) {
		SpringApplication.run(RentaApplication.class, args);
	}

}
