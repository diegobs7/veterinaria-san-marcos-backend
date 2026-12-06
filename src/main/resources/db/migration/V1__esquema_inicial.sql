SET FOREIGN_KEY_CHECKS = 0;

CREATE TABLE `categorias` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `descripcion` varchar(255) DEFAULT NULL,
  `icono` varchar(10) DEFAULT NULL,
  `nombre` varchar(60) NOT NULL,
  `slug` varchar(60) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKqcog8b7hps1hioi9onqwjdt6y` (`nombre`),
  UNIQUE KEY `UK7a8rqmhb8umdlquyud4j0j2xt` (`slug`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE `citas` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `creada_en` datetime(6) NOT NULL,
  `estado` enum('CANCELADA','COMPLETADA','CONFIRMADA','PENDIENTE') NOT NULL,
  `fecha` date NOT NULL,
  `hora` time NOT NULL,
  `mascota_id` bigint NOT NULL,
  `servicio_id` bigint NOT NULL,
  `usuario_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FKmoh4y7wq0bqnr9hf70j2m8hjk` (`mascota_id`),
  KEY `FKl89m4psdo9tdi6smrdq3n3p33` (`servicio_id`),
  KEY `FK885bv099qj7bwu833i0d3jagt` (`usuario_id`),
  CONSTRAINT `FK885bv099qj7bwu833i0d3jagt` FOREIGN KEY (`usuario_id`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `FKl89m4psdo9tdi6smrdq3n3p33` FOREIGN KEY (`servicio_id`) REFERENCES `servicios` (`id`),
  CONSTRAINT `FKmoh4y7wq0bqnr9hf70j2m8hjk` FOREIGN KEY (`mascota_id`) REFERENCES `mascotas` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE `consultas` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `creada_en` datetime(6) NOT NULL,
  `diagnostico` varchar(500) DEFAULT NULL,
  `fecha` date NOT NULL,
  `medicamentos` varchar(255) DEFAULT NULL,
  `motivo` varchar(255) NOT NULL,
  `proximo_control` date DEFAULT NULL,
  `tratamiento` varchar(500) DEFAULT NULL,
  `mascota_id` bigint NOT NULL,
  `registrada_por_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FKhu5n8dgylk2x8g62h2ny6oui4` (`mascota_id`),
  KEY `FKrg4yje2pt0j6h6yjxey7yhnn0` (`registrada_por_id`),
  CONSTRAINT `FKhu5n8dgylk2x8g62h2ny6oui4` FOREIGN KEY (`mascota_id`) REFERENCES `mascotas` (`id`),
  CONSTRAINT `FKrg4yje2pt0j6h6yjxey7yhnn0` FOREIGN KEY (`registrada_por_id`) REFERENCES `usuarios` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE `mascotas` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `comentario` varchar(255) DEFAULT NULL,
  `creada_en` datetime(6) NOT NULL,
  `especie` varchar(30) NOT NULL,
  `esterilizada` bit(1) NOT NULL,
  `fecha_nacimiento` date DEFAULT NULL,
  `nombre` varchar(60) NOT NULL,
  `raza` varchar(60) DEFAULT NULL,
  `sexo` varchar(10) DEFAULT NULL,
  `usuario_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FKsipbn9kucyamwbaqlpc2lf4vr` (`usuario_id`),
  CONSTRAINT `FKsipbn9kucyamwbaqlpc2lf4vr` FOREIGN KEY (`usuario_id`) REFERENCES `usuarios` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE `roles` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `nombre` varchar(30) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKldv0v52e0udsh2h1rs0r0gw1n` (`nombre`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE `servicio_incluye` (
  `servicio_id` bigint NOT NULL,
  `item` varchar(200) NOT NULL,
  `posicion` int NOT NULL,
  PRIMARY KEY (`servicio_id`,`posicion`),
  CONSTRAINT `FK5nxbdylf36luu19aky5lf9ltn` FOREIGN KEY (`servicio_id`) REFERENCES `servicios` (`id`),
  CONSTRAINT `servicio_incluye_chk_1` CHECK ((`posicion` >= 0))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE `servicios` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `codigo` varchar(10) NOT NULL,
  `descripcion` varchar(500) DEFAULT NULL,
  `descuento` int DEFAULT NULL,
  `duracion` varchar(30) NOT NULL,
  `especie` varchar(30) NOT NULL,
  `observaciones` varchar(150) DEFAULT NULL,
  `precio` int NOT NULL,
  `titulo` varchar(100) NOT NULL,
  `categoria_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKrxhi1hlw2f8f4x0pl531c8okd` (`codigo`),
  KEY `FK6huyxw0ybs3lb0wdx37oumeq9` (`categoria_id`),
  CONSTRAINT `FK6huyxw0ybs3lb0wdx37oumeq9` FOREIGN KEY (`categoria_id`) REFERENCES `categorias` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE `usuarios` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `activo` bit(1) NOT NULL,
  `apellidos` varchar(100) DEFAULT NULL,
  `aplicacion` varchar(20) NOT NULL DEFAULT 'VETERINARIA',
  `creado_en` datetime(6) NOT NULL,
  `direccion` varchar(300) DEFAULT NULL,
  `email` varchar(120) NOT NULL,
  `fecha_nacimiento` date DEFAULT NULL,
  `nombre` varchar(100) NOT NULL,
  `password_hash` varchar(100) NOT NULL,
  `region` varchar(60) DEFAULT NULL,
  `rut` varchar(12) DEFAULT NULL,
  `telefono` varchar(15) DEFAULT NULL,
  `rol_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_usuarios_email_aplicacion` (`email`,`aplicacion`),
  KEY `FKqf5elo4jcq7qrt83oi0qmenjo` (`rol_id`),
  CONSTRAINT `FKqf5elo4jcq7qrt83oi0qmenjo` FOREIGN KEY (`rol_id`) REFERENCES `roles` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE `vacunas` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `creada_en` datetime(6) NOT NULL,
  `fecha_aplicacion` date NOT NULL,
  `fecha_vencimiento` date NOT NULL,
  `nombre` varchar(80) NOT NULL,
  `observacion` varchar(255) DEFAULT NULL,
  `mascota_id` bigint NOT NULL,
  `registrada_por_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FKqold5s85s9okwk886lfehm6ds` (`mascota_id`),
  KEY `FKldnrj82ogajjj6bjlbu9apww9` (`registrada_por_id`),
  CONSTRAINT `FKldnrj82ogajjj6bjlbu9apww9` FOREIGN KEY (`registrada_por_id`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `FKqold5s85s9okwk886lfehm6ds` FOREIGN KEY (`mascota_id`) REFERENCES `mascotas` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;


SET FOREIGN_KEY_CHECKS = 1;
