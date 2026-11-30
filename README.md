# Backend Clínica Veterinaria PetSalud (`backendpetsalud`)

Microservicio backend desarrollado en **Java 17** y **Spring Boot 3.3.6** para la gestión integral de la Clínica Veterinaria **PetSalud** (Asignatura: **Desarrollo Backend II - PBY2202**, Semana 6).

## Funcionalidades y Control de Acceso (RBAC)
El sistema implementa autenticación mediante `Spring Security` (`BCryptPasswordEncoder` + `UsuarioDetailsService`) y autorización granular por roles (`CLIENTE`, `VETERINARIO`, `ADMIN`):

* **Gestión de Citas (`/api/citas`):** Agendamiento, consulta por mascota/veterinario/fechas y actualización de estados (`Agendada`, `Completada`, `Cancelada` restringido a `VETERINARIO` y `ADMIN`).
* **Expedientes Médicos (`/api/expedientes`):** Registro y eliminación de diagnósticos y tratamientos exclusivos para `VETERINARIO` y `ADMIN`; lectura habilitada para usuarios autenticados.
* **Mascotas y Propietarios (`/api/mascotas`):** Registro y actualización de perfiles clínicos vinculando múltiples mascotas por propietario; eliminación restringida a `ADMIN`.
* **Ventas e Inventario (`/api/ventas`):** Cálculo transaccional de totales con `BigDecimal`, descuento automático de stock y validación de disponibilidad.

## Estructura del Proyecto
```text
backendpetsalud/
├── src/main/java/com/petsalud/backendpetsalud/
│   ├── controller/   # Endpoints REST protegidos por rol
│   ├── entity/       # Entidades JPA (Cita, ExpedienteMedico, Mascota, Venta, Producto, Usuario, Rol)
│   ├── repository/   # Interfaces Spring Data JPA
│   ├── security/     # SecurityConfig, UsuarioDetails, UsuarioDetailsService
│   └── service/      # Lógica de negocio (CitaServiceImpl, ExpedienteMedicoServiceImpl, etc.)
├── src/test/java/com/petsalud/backendpetsalud/
│   ├── security/     # Pruebas de autenticación y autorización por rol (SecurityRolesTest)
│   └── service/      # Pruebas unitarias JUnit 5 + Mockito para entidades clave
└── pom.xml           # Dependencias Spring Boot, JUnit 5, Mockito, H2 y plugin JaCoCo
```

## Ejecución de Pruebas Unitarias y Cobertura (JaCoCo)
Para ejecutar las 27 pruebas unitarias y de seguridad junto con el reporte de cobertura HTML/XML:

```bash
./mvnw clean test
```

El reporte interactivo de cobertura se genera en:
`target/site/jacoco/index.html`
