# Authentication Failures — OWASP Top 10 A07:2021

Ejemplo didáctico en **Java 17** y **Spring Boot 3** para estudiar la vulnerabilidad **Identification and Authentication Failures**.

## Qué incluye

- Una API REST con endpoint `POST /api/auth/login`.
- Dos modos conmutables:
  - `vulnerable`
  - `secure`
- Usuarios persistidos en una base de datos **H2** con **JPA**.
- Contraseñas almacenadas con **BCrypt**.
- Un servicio simple de control de intentos para la versión corregida.

## Cómo cambiar de versión

En `src/main/resources/application.properties` cambia:

```properties
spring.profiles.active=vulnerable
```

por:

```properties
spring.profiles.active=secure
```

También puedes hacerlo al ejecutar la app con el perfil correspondiente.

## Scripts de prueba

Se agregaron scripts PowerShell para demostrar el comportamiento de ambos modos desde Windows:

- `scripts/demo-vulnerable.ps1`
- `scripts/demo-secure.ps1`

### Uso

1. Arranca la aplicación con el perfil que quieras probar.
2. Ejecuta el script correspondiente desde la raíz del proyecto.

Ejemplos:

```powershell
.\scripts\demo-vulnerable.ps1
```

```powershell
.\scripts\demo-secure.ps1
```

Si quieres apuntar a otra URL base:

```powershell
.\scripts\demo-secure.ps1 -BaseUrl http://localhost:8080
```

## Script para arrancar el backend

También agregué un script simple para levantar la API sin recordar el comando de Maven:

```powershell
.\scripts\start-backend.ps1
```

Por defecto arranca con el perfil `vulnerable` en el puerto `8080`.

Si quieres levantar la versión segura o cambiar el puerto:

```powershell
.\scripts\start-backend.ps1 -Profile secure -Port 8081
```

## Credenciales de demo

La aplicación crea estos usuarios al arrancar:

- `alice / Password123!`
- `bob / SpringBoot123!`
- `admin / Admin123!`

## Versión vulnerable

La implementación vulnerable muestra:

- mensaje distinto si el usuario no existe;
- mensaje distinto si la contraseña es incorrecta;
- sin límite de intentos;
- sin bloqueo temporal;
- sin rate limiting.

Eso permite enumeración de usuarios y ataques de fuerza bruta.

### Ejemplos de prueba

```http
POST /api/auth/login
Content-Type: application/json

{
  "username": "usuario_inventado",
  "password": "cualquiercosa"
}
```

Respuesta esperada:

```text
Usuario no existe
```

Prueba con un usuario válido y contraseña errónea:

```http
POST /api/auth/login
Content-Type: application/json

{
  "username": "alice",
  "password": "malaseña"
}
```

Respuesta esperada:

```text
Contraseña incorrecta
```

## Versión corregida

La implementación segura aplica:

- mensaje genérico `Credenciales inválidas`;
- `LoginAttemptService` en memoria para registrar intentos;
- bloqueo temporal tras 5 fallos;
- rate limiting por IP;
- reinicio del contador tras un login exitoso.

### Ejemplo de respuesta segura

```text
Credenciales inválidas
```

## Estructura principal del código

- `dto/LoginRequest.java` — request del login.
- `model/User.java` — entidad JPA.
- `repository/UserRepository.java` — acceso a datos.
- `controller/AuthController.java` — endpoint REST.
- `service/VulnerableAuthService.java` — versión insegura.
- `service/SecureAuthService.java` — versión corregida.
- `service/InMemoryLoginAttemptService.java` — control educativo de intentos.

## Uso en producción

La implementación en memoria es solo para fines educativos. En producción, los contadores y bloqueos deberían guardarse en **Redis** para:

- compartir estado entre varias instancias de la app;
- evitar perder datos si el proceso se reinicia;
- aplicar políticas de bloqueo y rate limiting consistentes.

## Buenas prácticas adicionales

- BCrypt para almacenar contraseñas.
- JWT con expiración corta.
- Refresh tokens.
- MFA.
- Protección contra timing attacks.
- Registro y monitoreo de eventos sospechosos.

## Ejecutar pruebas

El proyecto se valida con `mvn test`.
