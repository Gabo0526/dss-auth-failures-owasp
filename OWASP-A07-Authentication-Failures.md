# OWASP A07:2021 - Identification and Authentication Failures

Este documento explica, de forma didáctica, qué es la vulnerabilidad **OWASP Top 10 A07:2021 — Identification and Authentication Failures**, cómo se manifiesta en el proyecto de ejemplo, cómo se explotó en la versión vulnerable y cómo se corrigió en la versión segura.

## 1. Introducción

La categoría **Identification and Authentication Failures** agrupa errores en el diseño o implementación del proceso de autenticación. En otras palabras, la aplicación no verifica correctamente la identidad del usuario o lo hace de una forma que facilita el ataque.

Esto es peligroso porque el login es la primera puerta de entrada a sistemas, datos sensibles y funciones administrativas. Si un atacante logra abusar de ese mecanismo, puede:

- acceder a cuentas válidas;
- robar información;
- escalar privilegios;
- automatizar ataques contra miles de usuarios.

### Ataques comunes

- **Fuerza bruta**: probar muchas contraseñas hasta acertar.
- **Credential stuffing**: usar credenciales filtradas en otros servicios.
- **Enumeración de usuarios**: descubrir qué cuentas existen observando las respuestas del sistema.

---

## 2. Escenario del proyecto

El proyecto simula una **API REST** desarrollada con **Java 17** y **Spring Boot 3**.

### Elementos principales

- Endpoint: `POST /api/auth/login`
- Persistencia: usuarios almacenados en una base de datos **H2** con **JPA**
- Contraseñas: almacenadas con **BCrypt**
- Modos de ejecución:
  - `vulnerable`
  - `secure`

La idea es que puedas cambiar entre ambas versiones sin modificar el código de negocio, solo ajustando el perfil activo.

---

## 3. Implementación vulnerable

La versión vulnerable está diseñada para enseñar qué **no** debe hacerse.

### Qué hace mal

- devuelve mensajes distintos para usuario inexistente y contraseña incorrecta;
- no limita intentos de autenticación;
- no bloquea temporalmente cuentas;
- no aplica rate limiting;
- facilita la enumeración de usuarios y la fuerza bruta.

### Clases involucradas

- `LoginRequest`
- `User`
- `UserRepository`
- `AuthController`
- `VulnerableAuthService`

### Código vulnerable: intención educativa

La lógica vulnerable responde así:

- si el usuario no existe: `Usuario no existe`
- si el usuario existe pero la contraseña falla: `Contraseña incorrecta`

Ese simple detalle revela demasiada información. Un atacante ya sabe si va por buen camino.

### Qué ve el atacante

1. Envía un login con un usuario inventado.
2. Si recibe `Usuario no existe`, descarta esa cuenta.
3. Si recibe `Contraseña incorrecta`, confirma que el usuario es real.
4. Luego automatiza pruebas de contraseñas.

---

## 4. Cómo se explotó el sistema

### Paso 1: enumeración de usuarios

El atacante prueba diferentes nombres de usuario.

Ejemplo:

```http
POST /api/auth/login
Content-Type: application/json

{
  "username": "usuario_falso",
  "password": "cualquiercosa"
}
```

Si la respuesta dice que el usuario no existe, ese nombre se descarta.

Ahora prueba con uno real:

```http
POST /api/auth/login
Content-Type: application/json

{
  "username": "alice",
  "password": "incorrecta"
}
```

Si la respuesta cambia a `Contraseña incorrecta`, el atacante ya sabe que `alice` existe.

### Paso 2: fuerza bruta

Con un usuario válido identificado, el atacante prueba varias contraseñas:

- `123456`
- `Password1`
- `SpringBoot123!`
- `Password123!`

Como no hay límites, el ataque puede seguir durante mucho tiempo.

### Paso 3: impacto

Un login comprometido puede derivar en:

- acceso a datos sensibles;
- fraude;
- robo de identidad;
- acceso a funciones administrativas;
- daño reputacional.

---

## 5. Análisis de las vulnerabilidades

### 5.1 Mensajes diferentes

**Problema:** se confirma si un usuario existe o no.

**Clasificación OWASP:** Authentication Failure, porque la autenticación filtra información útil para atacar el sistema.

**Riesgo:** enumeración de usuarios.

### 5.2 Sin límite de intentos

**Problema:** permite automatización infinita.

**Clasificación OWASP:** Authentication Failure, porque la autenticación no resiste abuso sistemático.

**Riesgo:** fuerza bruta y credential stuffing.

### 5.3 Sin bloqueo temporal

**Problema:** el atacante puede insistir sobre la misma cuenta.

**Clasificación OWASP:** Authentication Failure, porque no hay control de abuso en el proceso de autenticación.

**Riesgo:** persistencia del ataque hasta acertar.

### 5.4 Sin rate limiting

**Problema:** una sola IP puede hacer muchísimas solicitudes.

**Clasificación OWASP:** Authentication Failure, porque no hay freno contra automatización.

**Riesgo:** saturación, bot attacks y detección de credenciales válidas.

---

## 6. Implementación corregida

La versión segura se diseñó para cerrar los puntos débiles anteriores sin cambiar el objetivo del ejemplo.

### Cambios aplicados

- mensaje genérico: `Credenciales inválidas`
- registro de intentos con `LoginAttemptService`
- bloqueo temporal después de 5 fallos
- rate limiting por IP
- reinicio de contador tras login exitoso
- mitigación de timing attacks

### Qué cambia en la práctica

Ahora la API ya no ayuda al atacante a distinguir entre usuario inexistente y contraseña incorrecta.

Además, si la misma cuenta acumula demasiados fallos, queda bloqueada temporalmente, y si la IP supera el ritmo esperado, se limita la tasa de solicitudes.

---

## 7. Cómo funciona la corrección

### Mensaje genérico

La respuesta se unifica para todos los fallos:

```text
Credenciales inválidas
```

Eso evita enumeración de usuarios.

### LoginAttemptService

El servicio educativo en memoria guarda:

- intentos por IP;
- intentos fallidos por usuario + IP;
- instante de bloqueo temporal.

### Bloqueo temporal

Después de 5 fallos, la cuenta queda bloqueada durante un tiempo.

### Reinicio tras éxito

Cuando el login es correcto, el contador se limpia para no castigar a usuarios legítimos que ya recuperaron el acceso.

### Protección contra timing attacks

Incluso si el usuario no existe, el código realiza una comparación BCrypt con un hash ficticio. Así se reduce la diferencia temporal entre:

- usuario inexistente;
- contraseña incorrecta.

---

## 8. Ejemplo de uso de la demo

### Arrancar el backend

```powershell
.\scripts\start-backend.ps1
```

Versión segura:

```powershell
.\scripts\start-backend.ps1 -Profile secure
```

### Probar la versión vulnerable

```powershell
.\scripts\demo-vulnerable.ps1
```

### Probar la versión segura

```powershell
.\scripts\demo-secure.ps1
```

---

## 9. Comparación resumida

| Aspecto | Vulnerable | Corregido |
|---|---|---|
| Mensaje de error | Diferente según el caso | Genérico |
| Enumeración de usuarios | Sí | No |
| Fuerza bruta | Sin límites | Con bloqueo y rate limiting |
| Bloqueo temporal | No | Sí |
| Reinicio tras éxito | No aplica | Sí |
| Timing attacks | Más expuesto | Mitigado |

---

## 10. Buenas prácticas adicionales

Además de lo implementado, en sistemas reales conviene usar:

- **BCrypt** o Argon2 para contraseñas;
- **JWT** con expiración corta;
- **refresh tokens**;
- **MFA**;
- registro de eventos de autenticación;
- monitoreo de intentos sospechosos.

---

## 11. Producción vs demo

La implementación `InMemoryLoginAttemptService` es excelente para enseñar el concepto, pero en producción debe reemplazarse por **Redis** o una solución equivalente.

### Por qué Redis

- mantiene estado compartido entre instancias;
- permite TTL automático;
- soporta despliegues escalados;
- evita perder el conteo si la app reinicia.

---

## 12. Conclusión

La lección principal es que la autenticación no debe revelar información innecesaria ni permitir intentos ilimitados.

Cuando una aplicación:

- unifica mensajes de error;
- limita intentos;
- bloquea temporalmente;
- controla el ritmo de solicitudes;
- usa hashes seguros;
- mitiga timing attacks;

el riesgo de abuso baja de forma muy importante.

Este ejemplo muestra exactamente cómo un fallo pequeño en autenticación puede convertirse en una puerta de entrada seria, y cómo una serie de medidas simples lo reduce muchísimo.
