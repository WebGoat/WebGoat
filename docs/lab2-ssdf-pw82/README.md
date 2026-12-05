# Laboratorio 2: pruebas negativas y escaneo pasivo con ZAP (SSDF PW.8.2)

- **Commit con las pruebas:** <https://github.com/joguerrero10/WebGoat/commit/68279788811621080ffe602595c43373342b9640>
- **Rama:** `worktree-lab2-pruebas-negativas`
- **Informe ZAP:** [`zap-webgoat-pasivo.html`](zap-webgoat-pasivo.html) (también en [Markdown](zap-webgoat-pasivo.md) y [JSON](zap-webgoat-pasivo.json))

## Parte 1: pruebas negativas

**Endpoint elegido:** `/service/admin/users/**` (`AdminController`), que es código del *container* y
no una lección, así que endurecerlo no elimina ninguna vulnerabilidad didáctica.

**Archivo:** `src/test/java/org/owasp/webgoat/container/users/AdminControllerSecurityTest.java`

La prueba existente `AdminControllerTest` usa `standaloneSetup` (sin filtros), así que nunca ejecutaba
la seguridad. La nueva clase levanta el contexto completo y aplica la cadena real de Spring Security
(`apply(springSecurity())`).

El endpoint no validaba el `username` ni tenía un manejo de errores propio. Por eso el mismo commit
agrega esos dos controles en `AdminController`, que son los que verifican las pruebas de validación y
de manejo de errores:

- `@Pattern(regexp = "^[A-Za-z0-9._@-]{1,255}$")` sobre el `@PathVariable`.
- Un `@ExceptionHandler` local que responde un 500 genérico y registra el detalle solo en el log.

### Qué control verifica cada prueba

| Control (checklist) | Prueba | Qué verifica |
|---|---|---|
| Autorización (12, 103) | `usuarioSinRolAdminNoPuedeListarUsuarios` | `WEBGOAT_USER` → **403** en `GET /service/admin/users` |
| Autorización (12, 103) | `usuarioANoPuedeConsultarProgresoDeUsuarioB` | alumno-a no ve el progreso de alumno-b → **403** |
| Autorización (12, 103) | `usuarioANoPuedeRestablecerContrasenaDeUsuarioB` | **403** y `userService.resetPassword` **nunca** se invoca |
| Autenticación/sesión (10, 132) | `peticionAjaxSinSesionEsRechazadaCon401` | sin sesión y con `X-Requested-With` → **401** |
| Autenticación/sesión (10, 132) | `navegacionSinSesionRedirigeAlLogin` | sin sesión desde el navegador → **302** a `/login` |
| Autenticación/sesión (10, 132) | `credencialesBasicNoSustituyenLaSesion` | el header `Authorization: Basic` con las credenciales de admin por defecto no autentica → **401** |
| Validación de entradas (134) | `usernameMaliciosoOInvalidoEsRechazado` (5 casos) | `' OR '1'='1`, `<img src=x onerror=alert(1)>`, espacios, `;`, no ASCII → **400**, sin reflejar la entrada |
| Validación de entradas (134) | `usernameDemasiadoLargoEsRechazado` | 256 caracteres → **400** |
| Manejo de errores (105) | `errorInternoNoExponeDetalles` | excepción interna → **500** sin `IllegalStateException`, mensaje, URL JDBC ni `at org.owasp…` |
| Control de referencia | `adminPuedeListarUsuarios`, `usernameValidoPasaLaValidacion` | el admin recibe 200 y un username válido llega al controlador (404), así que los rechazos de arriba no se deben a un setup roto |

### Verificación: ¿fallan si quito el control?

Cada control se quitó temporalmente y después se restauró. Resultados de `./mvnw -Dtest=AdminControllerSecurityTest test`:

| Control eliminado | Resultado |
|---|---|
| Regla `/service/admin/**` **y** `@PreAuthorize` | 3 fallos (403 → 200/404) |
| Solo uno de los dos anteriores | 0 fallos: la otra capa sigue protegiendo (defensa en profundidad) |
| Autenticación (`permitAll` global, sin `@PreAuthorize`) | 6 fallos (401/302 → 200/404, 403 → 200/404) |
| `@Pattern` del `username` | 5 fallos (400 → 404) |
| `@ExceptionHandler(Exception.class)` | 1 error: se ve `IllegalStateException: fallo en BD: jdbc:hsqldb:…` |

En el caso `admin;DROP TABLE users`, el `;` ya lo rechaza el `StrictHttpFirewall` de Spring
Security antes de llegar al validador, por eso ese caso no cae cuando se quita el `@Pattern`.

### Ejecución

```bash
./mvnw -Dtest='AdminController*Test' test      # 26 pruebas, 0 fallos
./mvnw spotless:check test                     # 413 pruebas, 0 fallos (con locale en_US)
```

> Con el locale del sistema en `es_ES` fallan 20 pruebas **preexistentes** de lecciones, porque
> comparan el texto de `$.feedback` en inglés. No tienen relación con este cambio. Con
> `-DargLine="-Duser.language=en -Duser.country=US"` pasan todas.

## Parte 2: escaneo pasivo con OWASP ZAP

**Entorno:** WebGoat local (`localhost:8080/WebGoat` y `localhost:9090/WebWolf`) y ZAP 2.17.1 con el
**proxy en 127.0.0.1:8090**, para no chocar con el 8080 de WebGoat. Se registró el usuario de
laboratorio `zaplab2` y se navegaron por el proxy el login, el registro, la página de inicio, el
menú, las 46 lecciones (`.lesson`, `lessonoverview`, `lessoninfo`), el informe, el buzón y WebWolf:
199 mensajes en total. Solo se usó el **escaneo pasivo**, sin escaneo activo.

### Resumen de alertas

| Riesgo | Alerta | Sitio |
|---|---|---|
| Medio | Absence of Anti-CSRF Tokens | 8080, 9090 |
| Medio | Content Security Policy (CSP) Header Not Set | 8080, 9090 |
| Medio | Missing Anti-clickjacking Header | 8080 |
| Medio | Sub Resource Integrity Attribute Missing | 8080 |
| Bajo | Cookie without SameSite Attribute | 8080, 9090 |
| Bajo | Private IP Disclosure | 8080 |
| Bajo | Timestamp Disclosure - Unix | 8080 |
| Bajo | X-Content-Type-Options Header Missing | 8080 |
| Info | Suspicious Comments, Modern Web App, Session/Auth identified | 8080, 9090 |

### Notas de las tres alertas elegidas

#### 1. Missing Anti-clickjacking Header: riesgo **Medio** (CWE-1021)

- **Evidencia:** `GET /WebGoat/WebGoatIntroduction.lesson` y otras 4 URL responden sin
  `X-Frame-Options` y sin `Content-Security-Policy: frame-ancestors` (parámetro `x-frame-options`).
- **Causa raíz:** en `WebSecurityConfig` está `.headers(headers -> headers.disable())`, que apaga
  **todas** las cabeceras de seguridad por defecto de Spring Security. Por eso también aparecen
  *CSP Header Not Set* y *X-Content-Type-Options Header Missing*.
- **Impacto:** un sitio malicioso puede cargar WebGoat en un `<iframe>` invisible y engañar al
  usuario para que haga clic en acciones autenticadas (clickjacking).
- **Corrección:** volver a activar las cabeceras por defecto y restringir quién puede enmarcar la página:

  ```java
  .headers(headers -> headers
      .frameOptions(frame -> frame.sameOrigin())
      .contentSecurityPolicy(csp -> csp.policyDirectives("frame-ancestors 'self'")))
  ```

  `sameOrigin()` es la opción conservadora. Si ninguna página necesita enmarcarse, se usa `deny()`
  y `frame-ancestors 'none'`. En WebGoat habría que confirmar antes que ninguna lección dependa de
  que falten estas cabeceras. En una aplicación real, esta corrección se aplica sin más.

#### 2. Sub Resource Integrity Attribute Missing: riesgo **Medio** (CWE-345)

- **Evidencia:** `GET /WebGoat/HijackSession.lesson` (también `SpoofCookie.lesson` y
  `VulnerableComponents.lesson`) incluye
  `<link rel="stylesheet" href="http://code.jquery.com/ui/1.9.1/themes/base/jquery-ui.css" />`
  sin atributo `integrity`. Además, el recurso se carga por **HTTP**, no por HTTPS.
- **Causa raíz:** el recurso de un CDN externo se referencia sin hash ni TLS en
  `src/main/resources/lessons/{hijacksession,spoofcookie,vulnerablecomponents}/html/*.html`.
- **Impacto:** si el CDN se compromete o alguien intercepta la conexión (MITM, posible porque va por
  HTTP), se puede inyectar contenido en la página (con CSS, por ejemplo, exfiltrar datos o
  desfigurar la página). Es un riesgo de cadena de suministro.
- **Corrección:** servir el recurso localmente desde `/webgoat/static`, como se hace con el resto de
  jQuery. Si se mantiene el CDN, usar HTTPS más `integrity="sha384-…"` y `crossorigin="anonymous"`,
  y añadir `style-src`/`script-src` en la CSP. *VulnerableComponents* es una lección sobre
  componentes vulnerables: allí la versión antigua de jQuery UI es intencional, pero eso no impide
  añadir SRI y HTTPS.

#### 3. Cookie without SameSite Attribute: riesgo **Bajo** (CWE-1275)

- **Evidencia:** `GET /WebGoat/` → `Set-Cookie: JSESSIONID` sin `SameSite` (y `WEBWOLFSESSION` en
  `/WebWolf/`).
- **Causa raíz:** ni `application-webgoat.properties` ni `application-webwolf.properties` definen el
  atributo, y además `WebSecurityConfig` tiene `.csrf(csrf -> csrf.disable())`. ZAP también lo
  reporta como *Absence of Anti-CSRF Tokens*.
- **Impacto:** el navegador envía la cookie de sesión en peticiones iniciadas desde otros sitios, lo
  que facilita CSRF. Ahora mismo lo mitiga solo el valor por defecto `Lax` de algunos navegadores.
- **Corrección:** en `application-*.properties`:

  ```properties
  server.servlet.session.cookie.same-site=lax
  server.servlet.session.cookie.secure=true   # cuando se sirva por HTTPS
  ```

  Además, reactivar la protección CSRF de Spring Security para los formularios con estado. En
  WebGoat esto **choca con la lección de CSRF**, que necesita que el ataque desde WebWolf funcione.
  Por eso aquí se documenta como deuda técnica y no se aplica.

### Clasificación según la guía (gate 5)

No hay alertas **altas ni críticas**, así que no se bloquearía el despliegue. Las medias y bajas se
registran como deuda técnica. Se excluyen las que son material didáctico intencional (CSRF y
cabeceras que las lecciones necesitan).

### Cómo repetirlo con la interfaz gráfica de ZAP

1. ZAP → *Tools → Options → Network → Local Servers/Proxies*: cambiar el puerto a **8090**.
2. Navegador → proxy HTTP `127.0.0.1:8090` (y quitar `localhost` de la lista de exclusiones), o
   abrir *Manual Explore* con `http://localhost:8080/WebGoat`.
3. Iniciar sesión y recorrer lecciones; revisar la pestaña **Alerts**.
4. *Report → Generate Report* (HTML/Markdown).

Variante sin interfaz gráfica, la que se usó para generar este informe:

```bash
docker run -d --name zap --network host ghcr.io/zaproxy/zaproxy:stable \
  zap.sh -daemon -host 127.0.0.1 -port 8090 -config api.disablekey=true
# navegar con: curl -x http://127.0.0.1:8090 --noproxy '' ...
curl -s http://127.0.0.1:8090/OTHER/core/other/htmlreport/ -o zap-webgoat-pasivo.html
```
