# Tiza · registro de notas para docentes

App Android nativa (Kotlin + Jetpack Compose) con base de datos en **Neon** (Postgres).
APK de release: **~2.5 MB**. Sin Retrofit, Room, Hilt ni JDBC: HTTP nativo + `org.json`.

📲 **Descargar APK:** [Tiza.apk](https://github.com/gabcastrobat/RegistroDocente/raw/main/apk/Tiza.apk) (Android 8.0+)

![capturas](capturas.png)

## Qué hace

| | |
|---|---|
| **Cursos → estudiantes → notas** | Escala 1.0–5.0, por periodo (1–4). 3.0 aprueba. |
| **Sanción** | Botón naranja en el estudiante: registra una nota de **1.0** con motivo. Cuenta en el promedio y se ve marcada. |
| **Calificar actividad** | Pones "Quiz 2" y le asignas nota a todo el curso en una pantalla. Se guarda en una sola transacción. Escribir `45` equivale a 4.5. |
| **Agregar estudiantes en lote** | Pegas la lista (uno por línea) desde Excel o WhatsApp. |
| **Foto de la lista** | En *Agregar estudiantes* tocas **Foto** (o **Galería**): la app lee los nombres en el celular, sin internet, quita numeración, encabezados y repetidos, y te los deja para revisar antes de guardar. |
| **Hoy es Día X** | La pantalla de inicio muestra el día del ciclo, la clase en curso, la próxima y las de hoy. |
| **Avisos** | Notificación X min antes de cada clase ("En 10 min: 9°A · Matemáticas") y un resumen a las 6:00 a. m. Funciona sin internet. |

## El horario numérico

- El colegio define **N días de ciclo** (ej. 6) y **qué fecha fue Día 1**.
- Solo los días de lunes a viernes **con clase** consumen número.
- Si un día no hay clase (festivo, paro, jornada), se marca en *Ajustes → Días sin clase* o con el botón **"Hoy no hay clase"** de la pantalla de inicio, y **el siguiente día con clase hereda ese número**.

```
lun (sin clase) → mar = Día 1 → mié = Día 2 → ...
```

La lógica vive en `dominio/CicloEscolar.kt` y tiene pruebas en `CicloEscolarTest.kt`.
El calendario (N, Día 1 y los días sin clase) es **compartido por todo el colegio**; el horario (qué grado tienes cada Día) es de cada docente.

## Sin PC: solo el celular

1. Descarga [Tiza.apk](https://github.com/gabcastrobat/RegistroDocente/raw/main/apk/Tiza.apk) e instálala (permite "instalar apps de origen desconocido" cuando Android lo pida).
2. Crea un proyecto gratis en neon.tech desde el navegador → **Connect** → copia la cadena `postgresql://...`.
3. Abre Tiza, pégala en "Conecta tu base de datos". Las tablas se crean solas.
4. Los demás docentes instalan el mismo APK y pegan la misma cadena.

La llave de firma (`firma/`) no está en el repo porque tiene contraseña. Las actualizaciones deben firmarse con la misma llave para instalarse encima.

## Puesta en marcha con Android Studio

1. **Neon**: crea un proyecto en [console.neon.tech](https://console.neon.tech), abre el *SQL Editor*, pega `db/schema.sql` y ejecútalo.
2. Copia la *connection string* (botón **Connect**). Se ve así:
   `postgresql://usuario:clave@ep-xxxx.us-east-2.aws.neon.tech/neondb?sslmode=require`
3. (Opcional) En la raíz del proyecto crea o edita `local.properties` para no tener que pegarla en la app:
   ```properties
   NEON_URL=postgresql://usuario:clave@ep-xxxx.us-east-2.aws.neon.tech/neondb?sslmode=require
   ```
4. Abre la carpeta en Android Studio y dale ▶︎. Crea tu cuenta (correo + PIN) y listo.
5. En *Ajustes* configura los días del ciclo y la fecha del Día 1. Luego en *Horario* agrega tus clases por Día.

Requisitos: Android 8.0+ (minSdk 26). Compila con AGP 9.5, Gradle 9.9, Kotlin 2.5.

## Estructura

```
app/src/main/java/com/tiza/app/
├─ data/NeonClient.kt     ← POST https://api.<región>.neon.tech/sql (SQL por HTTP)
├─ data/Repositorio.kt    ← todo el SQL, siempre filtrado por docente
├─ dominio/CicloEscolar.kt← cálculo de Día 1..N saltando días sin clase
├─ dominio/ListaNombres.kt← de texto de una foto a nombres limpios
├─ ocr/LectorLista.kt     ← lector de texto de Google (ML Kit) en el celular
├─ avisos/Avisos.kt       ← caché local + AlarmManager + notificaciones
└─ ui/                    ← Compose: tema, patrón, pantallas, ViewModel
db/schema.sql             ← tablas para Neon
```

## Ojo con la seguridad

La cadena de conexión va dentro del APK. Con ella, quien saque el archivo podría leer la base de datos.
**Sirve para un piloto con docentes de confianza.** Antes de repartirla a todo el colegio:

- Crea en Neon un rol con permisos solo sobre estas tablas (no uses el `owner`).
- Siguiente paso recomendado: un backend pequeño (o la Data API de Neon con RLS) para que el teléfono nunca tenga la contraseña de la base.

El PIN se guarda con bcrypt (`pgcrypto`), nunca en texto plano.
