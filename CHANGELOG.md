# Registro de cambios de AsvTools

## [1.41.0] — 2027-01-02

**Alarma con QR o frase y comprobador de portal cautivo.** `versionCode` pasa a
**60** y `versionName` a **1.41.0**; el hub tiene **162 herramientas** en **20
secciones**. Sin dependencias nuevas ni cambios en Room (sigue en 36). Las
notas quedan en local: sin push, sin tag y sin Release.

### Utilidades: alarma con QR o frase

- Nueva herramienta para programar una alarma por hora o un temporizador en
  minutos. La alarma solo deja de sonar al escanear el código guardado (QR o
  Code 128) o al escribir la frase larga elegida (mínimo 20 caracteres,
  comparada sin distinguir mayúsculas ni espacios repetidos).
- Guarda etiqueta, tipo de reto, código, formato, frase y hora en DataStore.
  Se puede reescoger el código con «Nuevo código», cambiar entre QR y Code 128,
  editar la etiqueta y la frase, cancelar la alarma y ver la cuenta atrás.
- Vista previa del código con Guardar PNG en `Pictures/AsvTools`, Imprimir en
  A4 con el impresor del sistema y Compartir como imagen.
- Usa `AlarmManager.setAlarmClock` y un servicio en primer plano con sonido
  por `USAGE_ALARM` (volumen de alarma del sistema) y vibración si el móvil no
  está en silencio. La notificación persistente no ofrece cerrar la alarma y
  el botón Atrás se bloquea mientras suena. Al abrir la herramienta se pide el
  permiso de notificaciones; la cámara solo se pide al tocar «Escanear».
- Lógica pura en `AlarmChallengeMath` y pruebas de código, frase, validación,
  hora siguiente, temporizador y cuentas atrás.

### Red: comprobador de portal cautivo

- Nueva herramienta en Red > Internet y DNS. Lee la URL de detección de
  conectividad de los ajustes globales del sistema (`captive_portal_http_url`,
  `captive_portal_https_url`, `captive_portal_server`) y hace una sola
  petición GET sin seguir redirecciones.
- Muestra código HTTP, tipo y tamaño del contenido, redirección y vista previa
  del cuerpo. Interpreta la respuesta como red abierta (204 vacío), redirigida,
  portal cautivo (HTML, página de acceso o 511) o respuesta manipulada, e
  incluye botón «Abrir portal». Solo lectura: no cambia ajustes del sistema.
- Lógica pura en `CaptivePortalMath` y pruebas de URL del sistema, redirección
  absoluta y relativa, portal HTML, 511, manipulación, error y vista previa.

### Revisado sin duplicar

- **Estadística de una lista** no se añade: la herramienta **Estadística** ya
  existe en Cálculo desde 1.40.0 con resumen, percentiles, regresión lineal y
  polinómica de grado 1 a 3 e histograma ajustable. También se descarta
  **Consumo de datos por app**, que ya está en Red > Red avanzada.

### Pruebas

- Pruebas JVM nuevas de la alarma con reto, del comprobador de portal cautivo y
  del catálogo del hub y su armazón. Total: **1678 pruebas**.

## [1.40.4] — 2026-12-31

**Baldosas del icono al 95 % del lienzo.** `versionCode` pasa a **59** y
`versionName` a **1.40.4**. Solo cambia la parte gráfica: sin dependencias
nuevas, sin tocar herramientas (siguen **160**) y sin cambios en Room ni en
`.github/workflows/`.

### Icono

- **Trazado nuevo**: el primer plano usa la variante 6 actualizada, con la
  cuadrícula 2x2 al 95 % del lienzo (de 25,5 a 998,5 px sobre 1024) y los
  iconos y el texto ASV escalados en la misma proporción. ASV sigue en Poppins
  Bold convertido a trazados vectoriales.
- **Icono adaptativo**: el fondo oscuro (#161E2B a #0C1119) se mantiene a
  sangre y el logo completo se encaja dentro de la zona segura circular de
  66 dp con el mismo criterio que en 1.40.3. La capa monocroma usa la misma
  composición y encaje.
- **Respaldo PNG**: regenerados los mipmaps en mdpi, hdpi, xhdpi, xxhdpi y
  xxxhdpi. El icono normal muestra la cuadrícula al 95 % sobre el fondo
  redondeado; el redondeado encaja la cuadrícula dentro del círculo.

### Publicación

- **Memoria de compilación**: `gradle.properties` sube la memoria de Gradle a
  4096 MB y la del compilador de Kotlin a 3584 MB para que el build de
  GitHub Actions termine sin errores de memoria.

## [1.40.3] — 2026-12-31

**Nuevo icono de la app.** `versionCode` pasa a **58** y `versionName` a
**1.40.3**. Solo cambia la parte gráfica: sin dependencias nuevas, sin
tocar herramientas (siguen **160**) y sin cambios en Room ni en
`.github/workflows/`.

### Icono

- **Icono adaptativo**: fondo oscuro a sangre con degradado radial (#161E2B a
  #0C1119), primer plano con la cuadrícula 2x2 de baldosas (tres oscuras y la
  superior derecha azul) y capa monocroma para los iconos temáticos de
  Android 13+.
- **Interior de las baldosas**: radar blanco, texto ASV en Poppins Bold
  convertido a trazados vectoriales, icono NFC de Material outlined y
  Bluetooth blanco. La cuadrícula queda dentro de la zona segura circular de
  66 dp del icono adaptativo.
- **Respaldo PNG**: mipmaps en mdpi, hdpi, xhdpi, xxhdpi y xxxhdpi para
  `ic_launcher` (fondo redondeado) e `ic_launcher_round` (fondo circular).
- **Splash y atajos**: el color de fondo del splash pasa a #0C1119 para
  acompañar al icono, y los atajos de favoritas usan el nuevo icono de
  lanzador. No había otros logos propios en la interfaz.

## [1.40.2] — 2026-12-31

**Textos del inicio e interfaz legibles en Cristal y Sereno.** `versionCode`
pasa a **57** y `versionName` a **1.40.2**. Sin dependencias nuevas, sin
herramientas nuevas (siguen **160**) y sin cambios en Room ni en
`.github/workflows/`.

### Causa y corrección

- **Color de contenido global**: `MaterialTheme` no define `LocalContentColor`
  y los textos sin color explícito heredaban el negro por defecto de Compose.
  `AsvToolsTheme` proporciona ahora `onBackground` como color de contenido, así
  que cualquier texto sin color usa el token del tema activo en Luz, Cristal y
  Sereno.
- **Inicio (HubScreen)**: títulos de página, títulos de bloque («Sigue donde lo
  dejaste», «Favoritos», grupos de intención), índice de secciones con los
  nombres de cada fila, resultados de búsqueda, lista de orden y pie usan
  explícitamente `onBackground`, `onSurface`, `onSurfaceVariant` o `primary`.
- **Componentes reutilizables**: títulos de `HubSectionHeader`, `ToolRow`,
  `DataRow`, cabeceras de sección/grupo, tarjetas de herramienta, bloque de
  tareas, panel de actualización y placeholder del buscador con tokens del
  tema.
- **Tipografía**: revisados todos los estilos de `AsvToolsTypography`,
  `AsvDesign.kt` y `AsvComponents.kt`; ninguno define color fijo.
- **Prueba ampliada**: `ThemeContrastTest` comprueba que la tipografía no fija
  color, que el tema proporcione `LocalContentColor`, que ningún `TextStyle`,
  `SpanStyle`, `Typography` ni `contentColor` use colores fijos, que todos los
  `Text` del hub tengan token explícito y que los estilos de encabezado y pie
  lleguen a 4,5:1 en los tres temas.

## [1.40.1] — 2026-12-31

**Corrección de visibilidad en Cristal y Sereno.** `versionCode` pasa a **56**
y `versionName` a **1.40.1**. Sin dependencias nuevas, sin herramientas nuevas
(siguen **160**) y sin cambios en Room ni en `.github/workflows/`.

### Colores de texto y contraste

- **Botones «Copiar» y acciones deshabilitadas**: en Cristal y Sereno usaban
  texto casi negro sobre un fondo oscuro translúcido. Ahora usan los tokens de
  superficie y texto secundario del tema, legibles en los tres temas.
- **Acentos de panel**: `Texto y datos` y `Cálculo y medida` usaban colores
  fijos claros (`#9C8CFF` y `#48C6E8`) también en Luz. Ahora usan el acento de
  sección adaptado a cada tema.
- **Texto sobre acentos, muestras y fondos forzados**: se añade el token
  `onColor` (extremos claro/oscuro del tema) para elegir el texto con más
  contraste; se aplica a botones de resultado, chips, interruptores, panel de
  reacción, vista previa de códigos QR y de barras, obturador de cámara, mira
  del cuentagotas, mapa de calor Wi-Fi, topología, test de píxeles y test de
  pantalla.
- **Estados y etiquetas**: los avisos y estados de semáforo del sonómetro,
  diagnóstico del router, detección de root y familias NFC usan ahora tokens
  del tema (`tertiary`, `error` y el nuevo aviso ámbar legible) en lugar de
  verdes, naranjas y amarillos fijos.
- **Tokens ajustados**: en Luz se oscurecen `primary`, `tertiary`,
  `onSurfaceVariant` y los acentos de sección; en Cristal se aclara
  `onSurfaceVariant`; en Cristal y Sereno se oscurece `inversePrimary` para el
  texto de acción de los avisos. Todos superan **4,5:1** sobre las superficies
  de su tema.
- **Widget**: revisados los colores de texto de `widget_favorites.xml`; todos
  salen de recursos con variante clara y nocturna y mantienen el contraste.
- **Prueba nueva**: `ThemeContrastTest` comprueba los contrastes de tokens,
  acentos y avisos de los tres temas, la elección de texto sobre fondos
  ajenos, que no haya colores de texto fijos oscuros fuera de tokens y que el
  widget use colores de recursos.

## [1.40.0] — 2027-01-01

**Nueve herramientas nuevas y el QR de Wi-Fi ampliado.** `versionCode` pasa a
**55** y `versionName` a **1.40.0**; el hub tiene **160 herramientas** en **20
secciones**. Sin dependencias nuevas y sin cambios en Room (sigue en 36).

### Herramientas nuevas

- **Área por GPS** (Mapas): grabación de puntos GPS mientras se recorre el
  perímetro, con precisión de cada punto, «Añadir punto actual», «Deshacer
  último punto» y «Borrar todos». Calcula superficie (m², hectáreas y acres) y
  perímetro con el último punto unido al primero, muestra aviso en parcelas
  pequeñas con precisión mala o pocos puntos y permite copiar el resultado.
  Lógica pura en `GpsAreaMath` y pantalla `GpsAreaScreen`.
- **Rango auditivo** (Audio): barrido de tono en hercios con búsqueda binaria
  entre 20 Hz y 20 kHz, botones «Lo oigo» y «No lo oigo», volumen limitado al
  40 %, aviso de seguridad y resultado con copiar. Usa el `AudioOutput`
  existente para generar el tono senoidal. Lógica pura en `HearingMath`.
- **Test de reacción** (Salud): espera con retardo aleatorio, toque en cuanto
  cambie la pantalla, detección de adelantarse, media, mejor marca, último
  intento y valoración orientativa. Lógica pura en `ReactionMath`.
- **Materiales de obra** (Cálculo): cuatro modos con campos editables e
  inmediatos: pintura (m², manos, rendimiento y botes), baldosas (tamaño,
  merma y piezas por caja), suelo (rendimiento por caja y merma) y hormigón
  (largo, ancho, grosor, merma y rendimiento del saco) con volumen y sacos.
  Lógica pura en `MaterialsMath`.
- **Tablas de taller** (Utilidades): roscas métricas de M3 a M24 con paso,
  broca para roscar y broca de paso; roscas Whitworth BSW con TPI y broca en
  milímetros; tacos por diámetro de broca con tornillo, carga orientativa y
  uso; guía rápida y buscador. Lógica pura en `WorkshopTablesMath`.
- **Fuga de IP y DNS** (Red): consulta tres servicios de IP pública
  (`api.ipify.org`, `ifconfig.me` e `icanhazip.com`), detecta la VPN activa y
  los DNS del sistema, consulta dos resolvers DoH (Cloudflare y Google) y
  valora IP incoherente, DNS local con VPN activa, VPN correcta o ausencia de
  VPN. Lógica pura en `IpLeakMath`.
- **Chequeo de segunda mano** (Diagnóstico): mide escritura y lectura en caché
  (8 MiB), prueba de píxeles a pantalla completa con cinco colores, cuenta de
  sensores y acelerómetro, salud, nivel y ciclos de batería; reúne todo en un
  informe con desglose y puntuación sobre 100. Lógica pura en
  `SecondHandMath`.
- **Tabla periódica y moles** (Cálculo): 118 elementos offline con nombre,
  símbolo, masa, grupo, período y familia, buscador y detalle; calculadora de
  moles por masa, molaridad, masa de soluto para una disolución y dilución
  C1·V1 = C2·V2, con botón para usar la masa del elemento elegido. Lógica pura
  en `ChemistryMath`.
- **Estadística** (Cálculo): resumen con media, mediana, desviación, mínimo,
  máximo y percentiles 25, 50, 75 y 90; regresión lineal y polinómica de grado
  1 a 3 con R² y ecuación; histograma de 1 a 20 barras con datos separados por
  espacios, punto y coma o saltos de línea y coma o punto decimal. Lógica pura
  en `StatisticsMath`.

### QR de Wi-Fi

- **QR de Wi-Fi** se mueve de Impresoras 3D a **Red > Wi-Fi**; Impresoras 3D
  queda con 4 herramientas y Red con 32.
- Nuevo interruptor de **red oculta** que añade `H:true` al texto `WIFI:` y
  lector de QR de WiFi desde una imagen de la galería para rellenar SSID,
  contraseña, seguridad y red oculta. Se añade `WifiQrMath.parse` y se reutiliza
  el lector ZXing existente.
- Textos de la herramienta y de la pantalla adaptados a Wi-Fi en general.

### Revisado sin duplicar

- **Cronómetro de intervalos** no se añade: ya existe en Salud el
  **Temporizador de intervalos** con trabajo, descanso, rondas, voz, pitido y
  vibración (`IntervalTimerScreen`). No se duplica.
- El generador de tonos ya existía, pero el **Rango auditivo** es una
  herramienta distinta de búsqueda del límite audible; se añade sin tocar el
  generador. El test de píxeles, los sensores y la batería ya existían por
  separado; el **Chequeo de segunda mano** los reúne en un informe con
  puntuación. DNS y IP pública ya existían; la **Fuga de IP y DNS** compara IP,
  VPN y DNS en una sola prueba.

### Pruebas

- Pruebas JVM nuevas de GPS, audición, reacción, materiales de obra, tablas de
  taller, fuga de IP/DNS, chequeo de segunda mano, química, estadística y QR de
  Wi-Fi (red oculta y lectura), además del recuento del hub (160 herramientas).

## [1.39.1] — 2026-12-30

**Combinación de diseño: Instrumento, Salto y Tarea.** Solo cambia la parte
visual: `versionCode` pasa a **54** y `versionName` a **1.39.1**; se mantienen
las **151 herramientas** en **20 secciones**. Sin herramientas nuevas, sin
dependencias nuevas y Room sigue en 36.

### Inicio (Salto + Instrumento)

- El buscador es la acción principal: campo grande a ancho completo que abre
  una búsqueda a pantalla completa con cursor, resultados en vivo (icono,
  nombre, sección y descripción corta), primer resultado resaltado y bloque
  «Ir a una sección». Sin teclado propio.
- «Sigue donde lo dejaste»: hasta tres últimas herramientas abiertas, guardadas
  en DataStore (persistentes), como filas limpias con «Sección · hace 12 min».
  Se oculta si no hay historial.
- Grupos por intención con chips que abren herramienta o sección: Comprobar y
  medir (Velocidad, Wi‑Fi, Puertos, DNS), Escanear (QR, NFC, Bluetooth,
  Cámaras), Crear y convertir (STL, PDF, Texto, Imágenes), Salud (Deporte,
  Comida, Mente) y Sistema (Batería, Almacenamiento, Apps). «Ver las 20
  secciones» despliega el índice completo; no se pierde ninguna sección.
- Se mantienen Favoritos y «Tareas en curso». Iconos monocromos, contadores
  alineados y filas planas con líneas finas en los tres temas.

### Herramientas (Tarea) e Instrumento

- Componentes comunes `AsvTaskScaffold`, `AsvResultPanel` y `ActiveTaskChip`:
  cabecera con título grande que se pliega al hacer scroll, chip discreto de
  tarea en curso que vuelve al bloque de tareas del inicio, panel de resultado
  fijo inferior con cifra grande y acciones «Copiar», «Compartir» y limpiar,
  botón primario de 56 dp y áreas táctiles de al menos 48 dp.
- El patrón de cabecera se aplica a todas las herramientas con panel (Calculadora,
  Conversor de texto, Finanzas, RF, Coordenadas, Morse, Tonos, Duplicados,
  Paquetes e historial de códigos) y al test de velocidad. El panel fijo
  inferior se aplica a Calculadora (Propina, porcentajes, regla de tres,
  unidades y tallas), Conversor de texto y test de velocidad. Los escáneres,
  historiales y listas quedan fuera del panel fijo donde no aporta.
- Cifras tabulares (`tnum`) en los estilos de número de los tres temas y un solo
  acento por pantalla para la tarea, la acción primaria y la selección activa.
  Se mantienen Luz, Cristal y Sereno con su selector y sus tokens.

### Pruebas

- Nuevas pruebas de búsqueda ordenada, recientes persistentes y grupos por
  intención. Total: **1588 pruebas**.

## [1.39.0] — 2026-12-30

**Gestor central de tareas en curso.** `versionCode` pasa a **53** y
`versionName` a **1.39.0**; el hub mantiene las **151 entradas** en **20
secciones**. Sin dependencias nuevas y Room sigue en 36.

### Núcleo de tareas

- `TaskManager` es un singleton con `StateFlow<List<RunningTask>>`: guarda id,
  herramienta, título, estado, progreso 0..1 o indeterminado, fase, si se puede
  cancelar y hora de inicio. Las corrutinas viven en un scope ligado a la
  Application, así que siguen al salir de la pantalla.
- Cancelación cooperativa con `CancellationException` y aviso opcional al motor
  de la herramienta (`onCancel`). Una sola instancia por tarea: lanzar la misma
  dos veces no la duplica; dos tareas distintas sí avanzan a la vez.
- Soporte de tareas externas (`registerExternal`/`finishExternal`) para el
  monitor de estabilidad y la descarga de actualizaciones.
- `TaskCoordinator` enlaza el gestor con Android: un servicio en primer plano
  `specialUse` (`TaskService`) solo mientras hay tareas y notificaciones de
  progreso/resultado. Se apaga solo cuando la lista queda vacía.

### Hub y notificaciones

- Bloque «Tareas en curso» arriba del hub con una tarjeta por tarea (icono,
  nombre, barra animada, fase, «Abrir» y «Cancelar»). Se oculta si no hay
  tareas. En Luz y Cristal usa las tarjetas del tema; en Sereno, filas con
  línea fina sin caja pesada.
- Notificación persistente por tarea con barra, fase, botón «Cancelar» y toque
  que abre la herramienta con el enlace `asvtools://tool/<toolId>` (las claves
  de tarea se resuelven además de las secciones del hub). Canal propio de baja
  importancia, silencioso y con `setOnlyAlertOnce`.
- Al terminar, aviso breve «Listo» o «No se pudo completar» que se descarta al
  tocarlo o a los 8 segundos. Cancelar no deja aviso de error.
- En Android 13+ el hub muestra un aviso discreto para activar
  `POST_NOTIFICATIONS` cuando hay tareas activas, sin bloquear su ejecución.

### Herramientas integradas

- Analizador de red, descubrimiento, escáner de puertos, test de velocidad,
  bufferbloat, traceroute, monitor de estabilidad, duplicados por SHA-256,
  analizador de almacenamiento, exportar APK, imágenes a PDF, STL (reparar,
  transformar al guardar/escalar, cortar y convertir) y descarga de
  actualizaciones.
- El estado de las herramientas principales se comparte para mostrar el
  progreso real al volver a la pantalla. Se retira la cancelación automática al
  pasar a segundo plano; el monitor de estabilidad y la descarga de
  actualizaciones quedan enganchados al gestor y el servicio propio del monitor
  deja de lanzarse (lo mantiene `TaskService`).

### Pruebas

- `TaskManagerTest`: estado y progreso, no duplicar la misma tarea, cancelación
  con aviso al motor, dos tareas simultáneas con progreso independiente y
  tareas externas. Total: **1575 pruebas**.

## [1.38.1] — 2026-12-30

**Tres temas visuales: Luz, Cristal y Sereno.** Solo cambia la parte visual:
`versionCode` pasa a **52** y `versionName` a **1.38.1**; el hub mantiene las
**151 entradas** en **20 secciones**. Sin herramientas nuevas, sin cambios de
comportamiento ni de datos, sin dependencias nuevas y Room sigue en 36.

### Ajustes: selector de tema

- **Ajustes → Aspecto → Tema** muestra las tres opciones con una miniatura de
  cada una: **Luz**, **Cristal** y **Sereno**. Al tocar se aplica al instante,
  sin reiniciar, y se guarda en DataStore con la misma preferencia (`theme_mode`).
- Por defecto queda **Cristal**, para que quien actualice desde 1.38.0 note
  continuidad. El antiguo «Sistema» y «Oscuro» se migran a Cristal y «Claro» a
  Luz; la opción de seguir al sistema se retira sin dejar ajustes duplicados.

### Tres direcciones visuales

- **Luz:** modo claro con fondo `#F3F5FA`, tarjetas blancas `#FFFFFF` con sombra
  ligera, texto `#0F172A`, secundario `#64748B` y líneas `#E7EBF3`. Los acentos
  de sección son vivos y legibles sobre blanco.
- **Cristal:** modo oscuro con fondo `#0E131D` y una luz azul tenue muy
  difuminada, tarjetas translúcidas `#161C26` con borde sutil e iconos con un
  poco de brillo, texto `#EEF2F8` y secundario `#8A96A8`. Sin desenfoques
  costosos: solo color y un borde, para que vaya suave.
- **Sereno:** modo oscuro sin tarjetas, fondo `#0C0F13`, listas limpias con
  líneas finas `#1E2532`, un solo acento `#7C9CFF`, texto `#F2F5F9` y
  secundario `#8B95A5`. En el hub, las secciones y los grupos son filas con
  línea fina en vez de tarjetas.
- Los tokens comunes (color, formas, sombras, bordes, fondo, iconos y acento de
  sección) se aplican a hub, secciones, buscador, cabeceras, todas las
  herramientas, tarjetas, listas, gráficas que usan el tema, diálogos, hojas de
  ajustes (también las seis con `ModalBottomSheet` propia) y barras de estado y
  navegación.

### Pruebas

- Pruebas JVM del nuevo `ThemeMode`: valor por defecto, ida y vuelta de los
  tres temas y migración desde `LIGHT`, `DARK` y `SYSTEM`. Total: **1571
  pruebas**.

## [1.38.0] — 2026-12-30

**Calculadora financiera y duplicados por SHA-256.** `versionCode` pasa a
**51** y `versionName` a **1.38.0**; el hub tiene **151 entradas** en **20
secciones**. Sin dependencias nuevas ni permisos nuevos y Room sigue en 36.

### Cálculo y medición: calculadora financiera

- Nueva herramienta con cuatro modos: **interés compuesto y simple** (capital,
  aporte por período, tipo anual, años y frecuencia de capitalización, con
  total, intereses, aportado y una gráfica sencilla de evolución), **cuota de
  préstamo** (importe, tipo y años: cuota mensual, total pagado e intereses),
  **descuento e IVA** (IVA configurable al 21 % por defecto, descuento en % y
  opción de precio con o sin impuesto) y **margen y ROI** (coste, precio de
  venta, beneficio, margen y retorno).
- Campos numéricos libres con coma o punto; todo offline, sin divisas ni
  cotizaciones. Lógica pura en `FinanceMath`.

### Utilidades: duplicados por SHA-256

- Nueva herramienta que elige una o varias carpetas con el selector del
  sistema (sin permisos nuevos) y agrupa archivos idénticos comparando primero
  el tamaño y después el SHA-256, para no leer lo que no hace falta.
- Lista por grupos con nombre, tamaño, fecha y ruta; total de espacio
  recuperable. Cada grupo conserva siempre al menos un archivo y no se puede
  borrar el último. El borrado pide confirmación con el resumen (cuántos
  archivos y cuántos MB); si un borrado falla, se avisa y se sigue con el
  resto.
- Progreso por fases y botón de cancelar en la búsqueda; tope de seguridad de
  5000 archivos. Lógica pura en `DuplicateMath` y acceso SAF en
  `DuplicateScanner`.

### Revisado sin duplicar

- «QR de Wi-Fi» ya existía en la app como **QR de WiFi de la placa**
  (Impresoras 3D): genera el texto `WIFI:` con WPA/WEP/abierta, guarda PNG y
  comparte. No se duplica; queda pendiente, si se pide, añadirle la red oculta
  y la lectura desde una imagen.

### Pruebas

- Pruebas JVM nuevas de la calculadora financiera (interés compuesto y
  simple, aportes, préstamo, descuento con IVA, margen y ROI, límites) y del
  agrupado de duplicados (tamaño, hash, conservar uno, borrado con fallos) y
  del catálogo del hub. Total: **1566 pruebas**.

## [1.37.0] — 2026-12-29

**Submenús plegables por grupos en las secciones grandes.** `versionCode` pasa a
**50** y `versionName` a **1.37.0**; el hub tiene **149 entradas** en **20
secciones**. Sin dependencias nuevas ni permisos nuevos y Room sigue en 36.

### Hub: grupos plegables

- Siete secciones con muchas herramientas se reparten en grupos: Herramientas de
  Red (5), Salud (3), Texto y datos (3), STL y modelos (3), Batería y sistema
  (2), NFC (2) y Seguridad práctica (2).
- Cada grupo es una fila fina con icono, nombre, número de herramientas y
  chevrón. Al tocar se despliega su cuadrícula de herramientas en el mismo
  sitio; al tocar de nuevo se cierra. Un solo grupo abierto por sección y el
  primero abierto por defecto al entrar.
- Los grupos cerrados quedan como filas finas y las secciones pequeñas siguen
  planas, como estaban.
- El buscador de la sección busca en todas las herramientas, también en las de
  grupos cerrados, y enseña los resultados en plano.
- La cabecera de la sección indica el total, por ejemplo «30 herramientas ·
  5 grupos». El grupo abierto se recuerda por sección durante la sesión, sin
  guardarlo en disco.
- Ajustes de catálogo: «Bobinas de filamento» queda solo en Impresoras 3D (se
  quita el duplicado de NFC) y la sección de clientes pasa a llamarse
  «Clientes»; la herramienta «Altas y cuentas de clientes» conserva su nombre.

### Pruebas

- Pruebas JVM nuevas del agrupado: cada herramienta en un solo grupo, sin
  perder ninguna, nombres y contadores de los grupos, claves únicas, duplicado
  de bobinas, renombrado de Clientes y memoria del grupo abierto. Total: **1546
  pruebas**.

## [1.36.0] — 2026-12-29

**Mapa offline MBTiles, historial y comprobador de carga, y detector de
metales.** `versionCode` pasa a **49** y `versionName` a **1.36.0**; el hub
tiene **150 entradas** en **20 secciones**. Room sube a **36** con la tabla
`charging_sessions`. Sin dependencias nuevas ni permisos nuevos.

### Mapas y GPS: mapa offline MBTiles

- Nueva herramienta que usa un archivo **`.mbtiles`** local (SQLite con teselas
  ráster) elegido con el selector de Android. El archivo se copia dentro de la
  app, se valida con el SQLite del sistema y se puede cambiar o borrar de la
  lista; se recuerda el archivo activo y se muestran sus metadatos (formato,
  zoom mínimo y máximo, zona).
- Vista propia con arrastre y zoom (botones y pinza), teselas leídas de la
  tabla `tiles` y convertidas de la fila TMS a XYZ. Sin red y sin cuentas.
- Integrada con el mapa que ya existía: pinta la posición actual y la flecha
  de rumbo con la brújula del móvil, con el mismo permiso de ubicación y los
  mismos sensores; el mapa sin conexión con osmdroid sigue igual.
- Lógica pura en `MbTilesMath` (teselas, arrastre, teselas visibles, nombres y
  metadatos).

### Sistema: historial de carga y comprobador de cargador

- Nueva herramienta **Historial de carga**: con la pantalla abierta registra
  cada sesión al enchufar y la guarda al desenchufar o al salir. Guarda nivel al
  empezar y al acabar, duración, tipo de enchufe (AC, USB, inalámbrico u otro),
  temperatura máxima y muestras de nivel y temperatura para dibujar las dos
  gráficas de cada sesión.
- Filtros **semana / mes / todo**, lista desplegable por sesión y exportación a
  **CSV** para compartir con el selector de Android. Tabla `charging_sessions`
  en Room 36 con migración 35 → 36.
- El **diagnóstico de carga** existente se amplía con el comprobador de
  cargador: media de corriente y potencia de las últimas 10 lecturas, pico de
  la sesión, etiqueta escrita a mano para guardar la media de cada cargador en
  DataStore y comparación con la lectura actual. Se reutilizan el
  `BatteryReader`, la comparación antes/después y el diagnóstico; no se añaden
  servicios ni canales de notificación.
- Lógica pura en `ChargingHistoryMath` y `ChargerMath`.

### Sensores: detector de metales

- Nueva herramienta con el magnetómetro: magnitud total del campo en µT,
  niveles **nada / cerca / muy cerca** con umbral ajustable (5–200 µT), barra
  de intensidad y curva de los últimos 60 segundos con la línea del umbral.
- Botón para tomar el valor actual como referencia (puesta a cero) y otro para
  reiniciar; aviso visual y vibración al pasar el umbral, con histéresis para
  no repetir en cada lectura.
- Si el móvil no tiene magnetómetro, lo dice con claridad y no dibuja controles
  vacíos. Lógica pura en `MetalDetectorMath`.

### Pruebas

- Pruebas JVM nuevas: matemática MBTiles (9), historial de carga (7),
  comprobador de cargador (7), detector de metales (7), migración 35 → 36 (3) y
  1 prueba del catálogo del hub. Total: **1538 pruebas**.

## [1.35.0] — 2026-12-28

**Avisos de carga, conversor de datos y escaneo de varios códigos a la vez.**
`versionCode` pasa a **48** y `versionName` a **1.35.0**; el hub tiene **147
entradas** en **20 secciones**. Sin dependencias nuevas ni permisos nuevos y
Room sigue en 35.

### Sistema: avisos de carga

- Nueva herramienta «Avisos de carga» junto al diagnóstico de batería.
- Tres tipos de aviso: **carga alta** (al llegar a un nivel, por ejemplo 90 %),
  **carga baja** (al bajar de un nivel, por ejemplo 20 %) y **temperatura
  alta** (por encima de un valor, por ejemplo 42 °C).
- Varios avisos guardados en local (DataStore), cada uno con su interruptor
  para activarlo o desactivarlo, y opción de editarlo o borrarlo.
- La notificación usa un canal de importancia alta con sonido y vibración. Con
  la pantalla abierta la batería se revisa cada 2 s; con la app cerrada,
  WorkManager la revisa cada 15 minutos (mínimo de Android).
- Cada aviso se dispara una vez por cruce y espera histeresis (3 % de nivel o
  2 °C) para volver a armarse, así no repite la notificación en cada lectura.

### Texto y datos: conversor de datos

- Nueva herramienta con cuatro modos: **CSV → JSON**, **JSON → CSV**,
  **unidades de datos** y **epoch ↔ fecha local**.
- CSV ↔ JSON en los dos sentidos: detecta si el delimitador es coma o punto y
  coma, soporta comillas escapadas y saltos de línea dentro de un campo, avisa
  de filas con más o menos columnas que la cabecera y conserva los ceros a la
  izquierda guardando los valores como texto.
- Unidades de datos SI (KB, MB, GB, TB) e IEC (KiB, MiB, GiB, TiB), además de
  bytes, con campos numéricos libres.
- Marcas de tiempo epoch en segundos o milisegundos a fecha local (y al
  revés), usando la zona horaria del móvil.
- Lógica pura separada en `DataConverterMath`.

### Códigos: escaneo de varios códigos a la vez

- Nueva herramienta en Códigos para detectar **varios QR o códigos en una
  misma imagen o en la vista de cámara**; reutiliza ZXing con el lector
  múltiple y la vista previa de cámara existentes.
- Los códigos detectados se acumulan en una cola sin duplicados. Tocar uno abre
  su detalle y la cola ofrece **«Copiar todo»**, **«Compartir todo»** y
  **«Vaciar»**.
- Si el contenido es un IMEI de 15 dígitos, se valida el dígito de control
  con Luhn y se marca como **válido** o **no válido**.
- No había antes escaneo múltiple ni validación de IMEI en la app; no se
  duplica nada.

### Pruebas

- Pruebas JVM nuevas: avisos de carga (7), conversor de datos (12), escaneo
  múltiple e IMEI (6) y 1 prueba del catálogo del hub. Total: **1504
  pruebas**.

## [1.34.0] — 2026-12-26

**Apertura en la ficha EXIF, escritura NFC por lotes y calculadoras de RF y
electrónica.** `versionCode` pasa a **47** y `versionName` a **1.34.0**; el hub
tiene **144 entradas** en **20 secciones**. Sin dependencias nuevas ni permisos
nuevos y Room sigue en 35.

### Imágenes: apertura (f-number) en «Limpiar metadatos»

- La ficha EXIF lee `FNumber` y enseña la apertura junto a la distancia focal,
  por ejemplo **f/1.8**. Acepta valores decimales y racionales EXIF (`18/10`).
- El limpiador ya conservaba `FNumber` como etiqueta técnica; no cambia qué se
  borra ni qué se copia.

### NFC: escritura por lotes

- Nueva herramienta en la sección NFC para grabar la misma etiqueta NDEF (URL,
  texto, WiFi, vCard o app) en varias etiquetas seguidas.
- Se elige cuántas etiquetas (1–100), se confirma el contenido una vez y la app
  pide «Acerca la siguiente etiqueta» con el contador (`3 de 6`). Se puede
  detener el lote cuando se quiera.
- Resumen por etiqueta con estado **escrita**, **protegida** (solo lectura) o
  **fallida** (con el motivo), y recuento final. Cada etiqueta escrita se guarda
  en el historial NFC.
- Reutiliza el formulario, la previsualización, el lector en primer plano, el
  escritor NDEF y la confirmación del escritor que ya existía.

### Cálculo: RF y electrónica

- Nueva herramienta con campos numéricos libres (coma o punto) en cinco modos:
  - **Longitud de onda**: λ, λ/2 y λ/4 a partir de la frecuencia en MHz.
  - **Espacio libre**: pérdida FSPL en dB para frecuencia y distancia.
  - **dBm y mW**: conversión en ambos sentidos.
  - **Divisor**: tensión de salida y corriente con dos resistencias.
  - **LED**: resistencia serie y potencia disipada con tensión, Vf y corriente.
- Cada modo enseña la fórmula, el resultado y los pasos con los números
  sustituidos. La lógica está separada en `RfCalcMath`.

### Mapas: conversor de coordenadas y declinación (ya existía)

- No se duplica: el **conversor de coordenadas** ya convierte entre decimal,
  GMS, GDM, UTM y MGRS, y la **brújula** ya calcula la declinación magnética con
  `GeomagneticField`, muestra el norte verdadero y corrige el rumbo. Se salta
  esta idea.

### Pruebas

- Pruebas JVM nuevas: apertura EXIF (2), reglas del lote NFC (5), fórmulas de
  RF y electrónica (9) y 1 prueba del catálogo del hub. Total: **1478
  pruebas**.

## [1.33.0] — 2026-12-26

**Tres herramientas nuevas: bobinas de filamento, póster en varias hojas y
utilidades de PDF.** `versionCode` pasa a **46** y `versionName` a **1.33.0**;
Room sube a **35** con la tabla `filament_spools`; el hub tiene **142 entradas**
en **20 secciones** (Bobinas de filamento aparece en NFC y en Impresoras 3D).
Sin dependencias nuevas ni permisos nuevos. Las tres ideas eran nuevas: el
analizador de G-code, el lector/escritor NFC y «Imágenes a PDF» ya existían,
pero no cubrían estas funciones.

### Impresoras 3D y NFC: bobinas de filamento

- **Inventario local** en Room: marca, material, color (nombre y HEX),
  diámetro, peso inicial, peso restante, precio y fecha de compra, con gramos y
  porcentaje restante. Se puede editar, borrar y consultar cada bobina.
- **Consumo**: a mano (gramos a restar) o desde un archivo de G-code: se analiza
  con el analizador de G-code existente usando el diámetro y el material de la
  bobina, se muestra el filamento que gasta y se pide confirmación antes de
  restarlo.
- **Etiquetas NFC OpenSpool**: lectura y escritura con el lector y el escritor
  NFC que ya tiene la app. Un registro MIME `application/json` con `protocol`,
  `version`, `type`, `color_hex`, `brand`, `weight`, `diameter`, `min_temp`,
  `max_temp`, `bed_min_temp` y `bed_max_temp`; al leer una etiqueta se abre el
  formulario con los datos para revisarlos y guardarlos. Sin Spoolman ni
  servidores.

### Imágenes y documentos: póster en varias hojas

- **Origen**: una imagen o una página concreta de un PDF.
- **Rejilla**: A4 o carta, filas y columnas libres (1–20) o escala en
  porcentaje (50–1000 %), solape y márgenes de la impresora en milímetros,
  marcas de corte y etiqueta de fila y columna en cada hoja.
- **Vista previa** del plano de hojas y PDF generado con `PdfDocument`, una
  página por hoja, con la imagen encajada o a la escala pedida. Guardado con el
  selector del sistema (SAF).

### Documentos: utilidades de PDF

- **Unir** varios PDF con orden libre (subir, bajar y quitar archivos).
- **Separar** un PDF por páginas (un archivo por página) o por rangos como
  `1-3, 5, 7-9`, con archivos sueltos en la carpeta elegida.
- **Comprimir** volviendo a dibujar cada página a 100, 150 o 200 ppp.
- **Pasar a JPG** cada página, numerada, en la carpeta elegida.
- Solo `PdfRenderer` y `PdfDocument` del sistema, sin dependencias nuevas; toda
  la salida pasa por SAF y se guarda donde elija el usuario.

### Pruebas

- Pruebas JVM nuevas: cálculo de filamento restante y validación de bobinas
  (6), JSON OpenSpool (5), matemática de la rejilla del póster (10), rangos,
  orden al unir y separar, nombres y render de PDF (9), migración 34 → 35 (3) y
  1 prueba del catálogo del hub. Total: **1461 pruebas**.

## [1.32.0] — 2026-12-25

**Una herramienta nueva: el mapa de topología de la red local.** `versionCode`
pasa a **45** y `versionName` a **1.32.0**; Room sigue en **34**, con **20
secciones** y **138 herramientas**. Sin dependencias nuevas ni permisos nuevos.
«Limpiar metadatos», el afinador y el metrónomo de cadencia ya existían, así que
no se duplican.

### Red

- **Mapa de topología**: dibuja con Compose el router en el centro y los
  dispositivos del último escaneo guardado a su alrededor, agrupados por tipo
  (router, móvil, ordenador, impresora, IoT y desconocido) y repartidos en uno,
  dos o tres anillos según cuántos haya. Usa la IP, la MAC, el fabricante OUI y
  el nombre que ya guarda el analizador de red, con leyenda de tipos. Al tocar
  un nodo se abre su ficha y se abren las herramientas existentes para ese
  dispositivo: escáner de puertos con el host relleno, Wake-on-LAN con la MAC
  rellena (si existe) y el analizador de red.

### Pruebas

- Pruebas JVM nuevas de la topología: grupos de tipos, router central con y sin
  puerta de enlace, orden por tipo e IP, colocación en anillos sin repetir
  posiciones, descarte de IP vacías o repetidas, recuentos de la leyenda y
  etiqueta corta, más 1 prueba del catálogo del hub. Total: **1427 pruebas**.

## [1.31.0] — 2026-12-23

**Cuatro herramientas nuevas y la ficha TLS ampliada, con código propio.**
`versionCode` pasa a **44** y `versionName` a **1.31.0**; Room sigue en **34**,
con **20 secciones** y **137 herramientas**. Sin dependencias nuevas ni permisos
nuevos. El nivel de burbuja y la calculadora de subred ya existían, así que no
se duplican; la regla y el transportador son la parte que faltaba de «Nivel y
regla».

### Audio

- **Analizador de espectro**: escucha el micrófono y dibuja el espectro en vivo
  con FFT (ventana de 1024 o 2048 muestras, con ventana de Hann), escala
  logarítmica de frecuencias, frecuencia dominante interpolada y pico en dB.
  Botón de pausa y selector de ventana y escala. El micrófono se detiene al
  salir de la pantalla.

### Cálculo y medida

- **Regla y transportador**: regla de 20 cm con centímetros y pulgadas usando
  el DPI real del móvil, con calibración manual frente a una tarjeta de crédito
  (85,6 mm). Transportador en pantalla de 0° a 180° que se toca o se arrastra.

### Imágenes y privacidad

- **Cuentagotas con la cámara**: lee el color medio del centro de la vista
  previa, lo fija y muestra HEX, RGB y HSL con copiar al portapapeles y lista
  de colores guardados durante la sesión.

### Red

- **Servicios mDNS**: explorador propio, aparte del descubrimiento general, que
  escucha multicast DNS y agrupa impresoras, AirPlay, Google Cast y otros
  servicios por tipo, con nombre, host, puerto, IPv4 y resumen del TXT. Botones
  de escanear y parar.
- **Certificado TLS ampliado**: la ficha de los puertos 443 y 8443 añade las
  versiones de TLS aceptadas (1.2 y 1.3), si la cadena de confianza es válida,
  si el nombre coincide con CN/SAN, los días para caducar y si responde con
  cabecera HSTS.

### Pruebas

- Pruebas JVM nuevas de lógica pura: FFT, frecuencia dominante, pico y barras
  logarítmicas; regla, calibración con tarjeta y lectura del transportador;
  color HEX/RGB/HSL y YUV; parseo mDNS y resumen TXT; nombre de host, días de
  caducidad y detalle TLS. Total: **1416 pruebas**.

## [1.30.0] — 2026-12-23

**Cinco herramientas nuevas, con código propio.** `versionCode` pasa a **43** y
`versionName` a **1.30.0**; Room sigue en **34**, con **20 secciones** y **133
herramientas**. Sin dependencias nuevas y sin permisos nuevos. El altímetro y
«Redimensionar y comprimir» ya existían, así que en su lugar se añadieron
Wi-Fi Direct/Aware y la copia de etiquetas NFC.

### Red

- **Distancia al router (Wi-Fi RTT)**: lista los puntos de acceso compatibles
  con 802.11mc, lanza una `RangingRequest` y muestra distancia en metros, error
  estimado y número de medidas, con botón para repetir. Comprueba
  `PackageManager.FEATURE_WIFI_RTT` y el servicio `WifiRttManager`; si el móvil
  o el AP no lo soportan, lo explica con la lista vacía.
- **Wi-Fi Direct y Aware**: descubre dispositivos cercanos con
  `WifiP2pManager` y con una sesión de `WifiAwareManager` que publica y busca el
  servicio de AsvTools. Muestra nombre, dirección, estado y WPS; solo lista, no
  conecta ni envía datos.

### Brújula y ruta

- **Rumbo del sol y de la luna**: con la hora y la ubicación GPS calcula
  acimut y elevación del sol y de la luna en tiempo real, con brújula de aguja,
  salida y puesta del sol y aviso de que no usa el magnetómetro. Cálculo
  astronómico propio (fórmulas NOAA y series de Meeus/Schlyter), sin red.

### Seguridad

- **Ocultar texto en una imagen**: esteganografía LSB propia en una copia PNG
  guardada en `Pictures/AsvTools`; segunda pantalla para leerla. Cifrado
  opcional con PBKDF2-HMAC-SHA256 + AES-GCM. Indica capacidad disponible y
  avisa si el texto no cabe.

### NFC

- **Copiar etiqueta**: lee el mensaje NDEF de una etiqueta y lo escribe tal
  cual, byte a byte, en otra. Reintentar y cambiar de origen sin repetir todo;
  avisa de solo lectura, capacidad insuficiente, NDEF ausente o etiqueta
  retirada.

### Pruebas

- 32 pruebas JVM nuevas (31 de lógica pura y la del catálogo del hub):
  posición solar y lunar (incluido el ejemplo 47.a de Meeus), salida y puesta,
  direcciones; esteganografía con y sin cifrado, contraseña incorrecta,
  capacidad y cabeceras dañadas; validaciones de RTT, Wi-Fi Direct/Aware y
  copia NFC. Total: **1389 pruebas**.

## [1.29.0] — 2026-12-21

**Actualizaciones desde GitHub.** Nueva mejora de la app (no es una herramienta
del hub): al abrir AsvTools se consulta en segundo plano la última Release de
GitHub, como mucho una vez al día. `versionCode` pasa a **42** y `versionName`
a **1.29.0**; Room sigue en **34**, con **20 secciones** y **128 herramientas**.

### Actualizaciones

- **Comprobación al iniciar**: consulta anónima a la API pública de GitHub
  (`/releases/latest`), sin tokens ni secretos en el APK. Compara la versión
  por `versionName` y `versionCode`. Si hay una más nueva, sale una tarjeta
  discreta en el hub; si no, no interrumpe.
- **Repositorio privado**: un 404, 401 o 403 se muestra como «no se pudo
  comprobar» con un texto claro, sin errores ni reintentos en bucle.
- **Descarga**: botón para bajar el APK de la Release a `files/updates`, con
  barra de progreso, porcentaje y cancelar. Si ya existe una descarga completa
  y válida de la misma versión, no se repite. Opción «Solo WiFi» desactivada por
  defecto; si se activa y hay datos móviles, avisa y no descarga.
- **Verificación del APK**: tamaño, SHA-256 del `digest` del Release si existe,
  nombre de paquete y firma con el mismo certificado que la app instalada.
- **Instalación**: abre el instalador de Android con FileProvider y permiso
  `REQUEST_INSTALL_PACKAGES`. Si falta el permiso de «instalar apps
  desconocidas», se explica y se abre el ajuste. Android siempre pide
  confirmación.
- **Ajustes**: grupo «Actualizaciones» con interruptor de comprobación al
  iniciar, «Solo WiFi», último resultado, botón «Buscar actualización ahora»,
  ignorar la versión y dejar de ignorarla.

### Notas

- Sin dependencias nuevas (`HttpURLConnection` y DataStore ya estaban). Nuevo
  permiso: `REQUEST_INSTALL_PACKAGES`.
- La API pública de un repo privado devuelve 404: mientras AsvTools siga
  privado, la comprobación mostrará «no se pudo comprobar».

### Pruebas

- 27 pruebas JVM nuevas de la lógica pura: comparación de versiones, JSON de
  GitHub, elección del APK, 404/401/403/429/5xx, red ausente, intervalo diario,
  versión ignorada, progreso, validación de tamaño/SHA-256/firma/paquete y
  nombres de archivo. Total: **1357 pruebas**.

## [1.28.0] — 2026-12-20

**Mejoras en herramientas que ya existían.** Se estudiaron DolphyX y
Dolphy Enhanced (GPL-3.0) solo como referencia de comportamiento; no se copió
código, recursos, textos ni listas. Todo se reimplementó con código propio en
la arquitectura actual. Sin herramientas nuevas, sin rediseño, sin permisos ni
dependencias nuevas. `versionCode` pasa a **41** y `versionName` a **1.28.0**;
Room sigue en **34**, con **20 secciones** y **128 herramientas**.

### Bluetooth y BLE

- **Escáner BLE**: muestra el fabricante por prefijo OUI cuando el anuncio no
  trae datos de empresa, y marca los dispositivos ya emparejados, que aparecen
  primero y después por señal.
- **Inspector GATT**: interpreta más características estándar al leer o recibir
  notificaciones: ritmo cardíaco (8 y 16 bits), temperatura (medición con
  unidad, ambiental y Celsius/Fahrenheit), humedad y presión. Se suman a
  batería, nombre, modelo, serie, firmware, hardware y fabricante.

### NFC

- **Lector**: muestra ATQA, SAK y System Code cuando Android los expone (sin
  conectar con la etiqueta) y propone la familia probable con la base offline
  de tarjetas, teniendo en cuenta ATQA, SAK y tecnología. Esos datos también
  quedan en el texto que se guarda y se comparte.
- **Historial**: buscador por texto, UID (con o sin dos puntos), tipo,
  tecnologías y contenido, sin distinguir mayúsculas ni tildes y exigiendo que
  aparezcan todas las palabras.

### WiFi y red

- **WiFi**: nuevo filtro «Solo 6 GHz» junto a 2,4 y 5 GHz en la lista de redes
  cercanas.
- **Escáner de puertos**: en los puertos 443 y 8443 lee el certificado TLS y
  muestra titular, emisor o «autofirmado» y fecha de caducidad. No valida la
  cadena ni el nombre y no envía datos de aplicación; los tiempos están
  acotados.

### Fuera de alcance

- No se añadieron herramientas nuevas. Bluetooth clásico no existe como
  herramienta en AsvTools y añadirlo sería una herramienta nueva.
- Se dejaron fuera fuerza bruta, wordlists, escritura de tarjetas, cambios en
  dispositivos ajenos, HID/BLE spam, jammers y plugins. Nada de esos repos se
  pudo aprovechar como código por la licencia GPL-3.0; solo se usaron ideas de
  comportamiento.

### Pruebas

- 27 pruebas JVM nuevas: orden de dispositivos BLE emparejados, decodificación
  GATT, identificación NFC por ATQA/SAK/tecnología, filtro del historial, filtro
  de 6 GHz y resumen de certificado TLS. Total: **1330 pruebas**.

## [1.27.0] — 2026-12-20

**Red, NFC y root.** Cuatro herramientas nuevas, reimplementadas desde cero con
código propio a partir de estándares públicos (sin copiar código, recursos ni
textos de otros proyectos): el hub pasa a **20 secciones** y **128 herramientas**.
`versionCode` pasa a **40** y `versionName` a **1.27.0**; Room sigue en **34**.
Sin dependencias nuevas y sin permisos nuevos.

### Red

- **Cámaras en la red**: descubre cámaras RTSP/ONVIF por WS-Discovery
  (239.255.255.250:3702), mDNS (`_rtsp._tcp` y `_onvif._tcp`) y sondeo TCP de
  los puertos 554, 8554 y 80 donde tiene sentido. Muestra IP, nombre,
  fabricante y modelo si el servicio los da, puertos abiertos, fuentes, si RTSP
  pide credenciales (solo lee el OPTIONS sin autenticar) y URLs RTSP probables
  que se pueden copiar o abrir en un reproductor o navegador. Solo lectura y
  descubrimiento: no prueba contraseñas ni modifica nada.
- **Dispositivos DLNA/UPnP**: SSDP (M-SEARCH en 239.255.255.250:1900) para
  MediaRenderer y MediaServer, descarga de la descripción por HTTP local y
  ficha con nombre, tipo (TV, altavoz, reproductor o servidor), IP, puerto,
  servicios y URL de descripción para copiar o abrir. Si el dispositivo ofrece
  AVTransport, permite enviar una URL de vídeo, audio o imagen con
  SetAVTransportURI y Play por SOAP y pararla con Stop.

### NFC

- **Tarjetas NFC y RFID**: consulta offline de 14 familias (MIFARE Classic 1K y
  4K, Ultralight, Ultralight C, Plus, DESFire, NTAG21x, ICODE SLIX, ISO 15693,
  FeliCa, ISO 14443-B, EMV, iCLASS y 125 kHz) con búsqueda por nombre, alias,
  estándar, frecuencia o ATQA/SAK (acepta con o sin `0x` y bytes invertidos).
  Cada ficha explica qué es, estándar, frecuencia, ATQA/SAK, si el móvil puede
  leerla (por ejemplo, 125 kHz no) y sus riesgos.

### Seguridad

- **Detección de root**: comprueba paquetes de Magisk, KernelSU, APatch, SuperSU
  y otros gestores, rutas habituales y `su -v` con un tope de 1,5 segundos para
  no colgar la app; también mira la firma del sistema. Muestra veredicto, gestor
  probable, pruebas encontradas y una explicación en lenguaje llano. Aclara que
  un root oculto puede no aparecer.

### Pruebas

- 37 pruebas JVM nuevas: análisis de respuestas WS-Discovery, mDNS, OPTIONS de
  RTSP y URLs probables; SSDP, descripción XML, clasificación y SOAP de DLNA;
  lectura HTTP local; búsqueda en la base de tarjetas; reglas de detección de
  root; y catálogo del hub. Total: **1303 pruebas**.

## [1.26.0] — 2026-12-20

**Valores libres en todas las listas cerradas.** `versionCode` pasa a **39** y
`versionName` a **1.26.0**; Room sigue en **34**, con **20 secciones** y
**124 herramientas**. Sin dependencias nuevas ni cambios en los datos guardados.
Cada lista de opciones sigue como atajo y se añade un campo para escribir otro
valor, con validación y aviso claro si el formato o el rango no valen.

### Herramientas ampliadas

- **Agua:** objetivo de 1 a 40 vasos e intervalo de 1 a 24 horas.
- **Pausas activas:** duración de 1 a 60 minutos e intervalo de 5 a 240 minutos.
- **Ruido blanco:** temporizador de 1 a 480 minutos.
- **Meditación:** duración de 1 a 180 minutos; **Respiración:** de 1 a 60 minutos.
- **Ayuno:** duración de 4 a 48 horas.
- **Escáner de puertos:** puertos propios sueltos, con comas o rangos, de 1 a
  65535 y hasta 2048 puertos.
- **Estabilidad:** intervalo de 1 a 60 segundos.
- **Velocidad programada:** intervalo de 1 a 24 horas (cualquier hora, no solo
  1, 2, 3, 6, 12 y 24).
- **Comprimir imagen:** porcentaje de 1 a 100.
- **Imágenes a PDF:** ancho y alto propios de 10 a 2000 mm, con decimales.
- **QR y código de barras:** tamaño de imagen de 128 a 4096 px.
- **Escáner de documentos:** ancho propio de 400 a 6000 px.
- **Presupuestos:** IVA entero de 0 a 100.
- **UUID:** cantidad de 1 a 100.
- **JSON:** sangrado de 0 a 8 espacios.
- **Cuentas de cliente:** palabras de la contraseña de 1 a 8.

### Fuera de alcance

- Se quedan sin valor libre las listas que identifican algo real o del sistema
  (redes WiFi, dispositivos Bluetooth, contactos, apps instaladas, archivos y
  códigos escaneados) y los catálogos cerrados por definición (tipos de QR o
  código de barras, protocolos, materiales y formatos).
- **Test de pantalla** mantiene los colores primarios fijos porque sirve para
  detectar píxeles muertos y uniformidad; un color libre no aporta diagnóstico.

### Pruebas

- 14 pruebas JVM nuevas: reglas de los campos libres, agua, mente, ayuno,
  puertos, estabilidad, IVA, JSON, QR, escáner y PDF; se ajustan las de
  velocidad programada y palabras de cuentas de cliente. Total: **1266
  pruebas**.

## [1.25.1] — 2026-12-19

**Panel único con modos.** `versionCode` pasa a **38** y `versionName` a
**1.25.1**; Room sigue en **34**, con **20 secciones** y **124 herramientas**.
Sin dependencias nuevas y sin cambios en el escaneo, los permisos, la lógica de
negocio ni los datos guardados. Pendiente de publicar en GitHub; el commit y la
APK firmada quedan en local.

### Rediseño de herramientas individuales (prototipo 4)

- Cabecera nueva: volver, punto del color de la sección junto al título,
  estrella de favorita (las mismas favoritas del hub) y engranaje de ajustes.
- Fila de modos deslizable con chips redondeados: el modo activo usa el color
  de la sección y texto oscuro; los demás van en gris oscuro con borde.
- Panel de trabajo único con etiqueta ENTRADA o CUENTA, separador, etiqueta
  RESULTADO o TOTAL A PAGAR en el color de la sección, resultado grande,
  separador y acciones: Copiar relleno, compartir y limpiar.
- Tarjeta aparte de opciones con interruptores. En «Texto y datos» se usa
  #9C8CFF y en «Cálculo y medida» #48C6E8; los demás modos conservan su color
  de sección. Se mantiene el tema claro y oscuro.
- Conversor de texto: chips para MAYÚSCULAS, minúsculas, Título, Oración,
  Alternar e Invertir; interruptores «Quitar tildes» y «Quitar espacios
  extra»; se mantienen las 8 conversiones, el encadenado y la edición del
  resultado.
- Calculadora multiuso: los modos Propina, Porcentajes, Regla de tres,
  Unidades y Tallas pasan a ser chips; cada calculadora conserva campos,
  teclados, resultados, copiar y compartir. Se añade «Redondear a céntimos» en
  Propina y Porcentajes (descuento y aumento); se mantienen el redondeo por
  persona, el IVA y la regla inversa como interruptores.
- Mismo patrón extendido a Generador de tonos (Tono, Ruido, Barrido), Conversor
  de coordenadas (5 modos), Morse (3 modos), Historial de códigos (2 pestañas;
  sin estrella porque no es herramienta del catálogo) y Apps y permisos
  (2 pestañas). Analizador de red, Test de velocidad, Sensores, Impresoras 3D
  y Texto y datos no tienen pestañas ni modos, así que se quedan como estaban.

### Pruebas

- 3 pruebas JVM nuevas: opciones del panel en el conversor (tildes, espacios,
  vacío y emoji) y claves de favorita de las herramientas con panel. Total:
  **1252 pruebas**.

## [1.25.0] — 2026-12-18

**Conversor de texto.** `versionCode` pasa a **37** y `versionName` a **1.25.0**;
Room sigue en **34**, con **20 secciones** y **124 herramientas**. Sin
dependencias nuevas y sin cambios en el escaneo, los permisos ni los datos
guardados. Pendiente de publicar en GitHub; el commit y la APK firmada quedan
en local.

### Texto y datos

- Nueva herramienta **Conversor de texto** en la sección «Texto y datos». Tiene
  un campo multilínea para escribir o pegar y una caja de resultado editable con
  botón de copiar y de compartir.
- Conversiones: MAYÚSCULAS, minúsculas, tipo título, tipo oración, alternar
  may/min (vIcEvErSa), invertir texto, quitar espacios duplicados y recortar
  extremos, y quitar acentos y tildes.
- Funciona con Unicode: acentos, ñ/Ñ, ü/Ü, ç, ¿ ¡, emoji, banderas, emoji
  compuestos y otros alfabetos. Invertir respeta puntos de código y grupos
  visibles; mayúsculas y minúsculas usan Locale.ROOT.
- Se pueden encadenar varias conversiones seguidas, editar el resultado antes
  de copiar y compartir con el selector de Android. El texto vacío o solo de
  espacios no falla.

### Pruebas

- 10 pruebas JVM nuevas del conversor (mayúsculas, minúsculas, título, oración,
  alternar, invertir con emoji y compuestos, espacios, tildes, vacío y
  encadenado) y 1 de catálogo. Total: **1249 pruebas**.

## [1.24.5] — 2026-12-18

**Calculadoras con datos limitados: escribe el número y compara.** `versionCode`
pasa a **36** y `versionName` a **1.24.5**; Room sigue en **34**, con **20
secciones** y **123 herramientas**. Sin herramientas nuevas, sin dependencias
nuevas y sin cambios en el escaneo, los permisos ni los datos guardados.
Pendiente de publicar en GitHub; el commit y la APK firmada quedan en local.

### Calculadora multiuso: Tallas

- La talla ya no se elige en un desplegable: se escribe en un campo de texto,
  en la unidad elegida (EU, US, UK o cm). Los chips de tipo, público y unidad
  se mantienen.
- Si coincide con una fila de la tabla, se ven sus equivalencias como antes.
- Si no coincide, se muestran la talla inmediatamente inferior y la superior
  con su diferencia; si queda fuera del rango, se indica la más cercana.
- Acepta coma y punto decimal (26,5 y 26.5) y valores de US/UK como «2T» o
  «3-4». El texto vacío o no numérico se avisa con un mensaje claro.

### Otras calculadoras revisadas

- **Calculadora de fuerza**: el peso de la barra se puede escribir a mano
  (además de los chips) y se sugiere la barra estándar más cercana. Si el peso
  objetivo no se puede montar exacto con los discos, se muestran el peso
  montable más cercano por abajo y por arriba con sus discos.
- **Analizador de G-code y STL**: el diámetro de filamento se escribe a mano
  (acepta coma o punto) y se sugiere el estándar más cercano (1,75 o 2,85 mm).
  El material sigue siendo un selector de categorías.
- Los selectores de categorías reales (tipo, unidad, público, sexo,
  actividad, material) se mantienen. El resto de campos numéricos ya se
  escribían a mano.

### Pruebas

- 8 pruebas JVM nuevas de tallas, coma/punto decimal, valores no numéricos y
  fuerza (barra y pesos montables más cercanos). Total: **1238 pruebas**.

## [1.24.4] — 2026-12-17

**Acceso al cuadro de mando junto a Ajustes.** `versionCode` pasa a **35** y
`versionName` a **1.24.4**; Room sigue en **34**, con **20 secciones** y **123
herramientas**. Sin herramientas nuevas, sin dependencias nuevas y sin cambios
en el escaneo, los permisos ni los datos guardados. Sin pruebas nuevas: siguen
**1230 en total**, sin fallos.

### Hub

- Se quita la tarjeta destacada «Cuadro de mando» de la parte superior del hub.
- El cuadro de mando se abre con un botón de icono en la barra superior, justo
  al lado de Ajustes, con el mismo estilo, tamaño y alineación, y descripción
  accesible «Cuadro de mando».
- El acceso desde Utilidades → Cuadro de mando se mantiene. La app sigue
  abriendo siempre en el hub y sin opción «Cuadro de mando al abrir».

## [1.24.3] — 2026-12-17

**El hub abre siempre; el cuadro de mando se elige.** `versionCode` pasa a **34**
y `versionName` a **1.24.3**; Room sigue en **34**, con **20 secciones** y **123
herramientas**. Sin herramientas nuevas, sin dependencias nuevas y sin cambios
en el escaneo, los permisos ni los datos guardados. Sin pruebas nuevas: siguen
**1230 en total**, sin fallos.

### Inicio

- Al abrir la app se entra directamente al hub, con buscador, favoritas,
  recientes y secciones. El cuadro de mando ya no se abre solo al arrancar.
- El cuadro de mando tiene un acceso destacado arriba del hub, con su icono y
  el color de Utilidades. También sigue en la sección Utilidades.
- El cuadro de mando añade una flecha para volver y conserva su botón de
  Ajustes.

### Ajustes

- Se quita la opción «Cuadro de mando al abrir». El valor antiguo guardado en
  DataStore se ignora sin borrar nada y el resto de ajustes no cambia.

## [1.24.2] — 2026-12-16

**Red conectada plegable y marca del router.** `versionCode` pasa a **33** y
`versionName` a **1.24.2**; Room sigue en **34**, con **20 secciones** y **123
herramientas**. Sin herramientas nuevas, sin dependencias nuevas y sin cambios
en el escaneo, los permisos ni los datos guardados. Hay **12 pruebas nuevas**
(JVM) y **1230 en total**, sin fallos.

### WiFi

- La tarjeta de la red conectada se pliega y se despliega con un toque. Plegada
  queda una fila con el nombre de la red, la señal y la banda, y una flecha; la
  lista de redes visibles ocupa su sitio. Se recuerda el estado en DataStore.
- Animación suave al plegar y desplegar, con tema claro y oscuro.

### Marca del router

- La tarjeta de la red conectada y el detalle de cada red muestran la marca del
  fabricante deducida de los 3 primeros bytes de la MAC o BSSID, con la tabla OUI
  que ya usaba el analizador de red, ampliada con más routers habituales.
- Si Android no entrega el BSSID real se indica «Marca del router no disponible
  en este móvil». Si la OUI no está en la tabla se muestra «Fabricante
  desconocido» con la OUI en hexadecimal, y una nota aclara que la marca puede
  ser del fabricante de la placa o chip.

## [1.24.1] — 2026-12-16

**Herramientas a juego con el hub.** Solo cambia la parte gráfica: `versionCode`
pasa a **32** y `versionName` a **1.24.1**; Room sigue en **34**, con **20
secciones** y **123 herramientas**. Sin herramientas nuevas, sin dependencias
nuevas y sin cambios de comportamiento ni de datos. Hay **3 pruebas nuevas**
(JVM) y **1218 en total**, sin fallos.

### Aspecto común

- Todas las pantallas de herramientas y de sección usan el mismo armazón: barra
  superior con volver y nombre, franja con el color, icono y frase corta de su
  sección, y contenido con los mismos márgenes, scroll y tipografía.
- Tarjetas suaves con los radios del hub, botones principales y secundarios más
  altos y cómodos, campos y chips con la misma forma, y hojas de ajustes
  redondeadas con los ajustes de siempre.
- Las pantallas especiales (cámara y QR, mapas, brújula, HUD, radar BLE, visor
  STL, monitor de impresora, test de pantalla, tonos y otras) conservan su
  función completa y comparten barras, botones, tarjetas, hojas y avisos.
- Tema claro y oscuro respetados, con el color de cada sección intacto. Los
  cálculos, permisos, claves de DataStore, tablas de Room, flujos y textos de
  ayuda no cambian.

## [1.24.0] — 2026-12-16

**Utilidades de verdad.** Cuatro herramientas nuevas, offline y sin cuentas: el
hub pasa a **20 secciones** y **123 herramientas**. `versionCode` pasa a **31** y
`versionName` a **1.24.0**; Room sube a **34** con las tablas de presupuestos y
clientes guardados. Hay **37 pruebas nuevas** (JVM) y **1215 en total**, sin
fallos. Sin dependencias nuevas y sin `MANAGE_EXTERNAL_STORAGE`.

### Códigos

- **Generador de códigos de barras**: Code 128, Code 39, EAN-13, EAN-8 e ITF.
  Valida longitud, caracteres y dígito de control con un mensaje corto; en
  EAN se puede escribir sin el dígito de control y se añade solo. Vista previa
  en blanco y negro, texto opcional debajo, tamaño, PNG en Pictures/AsvTools y
  compartir. Respeta el tema claro y oscuro.

### Batería y sistema

- **Analizador de almacenamiento**: resumen por tipo (imágenes, vídeos, audio,
  documentos, apps y otros) con barras y tamaños, archivos más grandes con
  abrir o borrar con confirmación del sistema, y duplicados por tamaño y huella
  SHA-256 (primero un trozo y luego el archivo completo), agrupados y con
  selección. Lee con MediaStore y StorageStatsManager; si falta permiso de
  lectura o acceso de uso lo dice en pantalla y ofrece abrirlo. No usa Room.

### Imágenes y privacidad

- **Imágenes a PDF**: elige varias imágenes con el selector del sistema,
  reordena, quita y ve la vista previa de cada página. Tamaño A4 o carta,
  ajuste encajar o rellenar, calidad baja, media o alta, hasta 50 páginas con
  progreso. Genera el PDF con `PdfDocument`, lo guarda en Descargas/AsvTools y
  lo comparte.

### Clientes

- **Presupuestos y recibos**: datos del negocio una sola vez, cliente a mano o
  guardado, líneas con concepto, cantidad y precio, descuento e IVA
  configurable (21 % por defecto, otros tipos o exento). Totales en céntimos
  con redondeo correcto, serie y numeración automática por tipo, fecha, estado
  (borrador, enviado o cobrado) y notas. Se guardan en Room 34 con migración
  33 → 34, se exportan a PDF, se copia el resumen como texto, se buscan, se
  ordenan por fecha, se ven en detalle y se duplican.

- Las cuatro salen en el hub con su sección, icono, color y palabras clave, y
  funcionan en el buscador, favoritas y recientes como las demás.
- Compilación debug y release con R8 en verde; la APK firmada se publica en el
  Release del tag con el certificado de siempre.

## [1.23.1] — 2026-12-15

**Hub más práctico.** Cambia solo la parte gráfica del hub: siguen las **20
secciones** y **119 herramientas**, sin herramientas ni permisos nuevos.
`versionCode` pasa a **30** y `versionName` a **1.23.1**; Room sigue en **33**.
Hay **15 pruebas nuevas** (JVM) y **1178 en total**, sin fallos.

- **Buscador arriba**: escribe «Buscar herramienta» y busca en las 119 por
  nombre, sección y palabras de la descripción, sin importar mayúsculas ni
  tildes. Mientras escribes salen los resultados en lista con su icono, su
  sección debajo y la estrella; tocar abre la herramienta. Si no hay
  resultados, un mensaje corto y el botón de borrar.
- **Favoritos**: fila con hasta 4 herramientas. Se marcan y desmarcan con la
  estrella de cada sección (y del resultado del buscador). Al marcar una
  quinta sale la más antigua y un aviso corto lo dice. Si no hay ninguna, se
  enseña una pista de cómo añadirlas. Se guardan en DataStore
  (`hub_favorite_tool_keys`); las favoritas de atajos y widget siguen igual.
- **Recientes**: hasta 3 chips con lo último de `tool_history`, sin inventar
  datos si está vacío.
- **Secciones en tarjetas**: dos columnas con el icono en un cuadro teñido, el
  nombre y «N herr.», con fondo suave del color de cada sección. El modo
  «Ordenar» con asa, flechas y restablecer sigue en la barra superior.
- **Pantalla de sección**: al tocar una tarjeta se abre con volver, nombre,
  buscador propio y una cabecera teñida con el icono grande y una frase corta
  de la sección. Debajo, la cuadrícula de herramientas con icono, nombre y
  estrella de favorita. Tocar una herramienta abre lo mismo que antes.
- Se respetan el tema claro y oscuro y el acento de cada sección. Sin
  dependencias nuevas y sin cambios en Room.
- Compilación debug y release con R8 en verde; la APK firmada se publica en el
  Release del tag con el certificado de siempre.

## [1.23.0] — 2026-12-15

**Impresoras 3D y STL.** Dos secciones nuevas con trece herramientas: el hub
pasa a **20 secciones** y **119 herramientas**. `versionCode` pasa a **29** y
`versionName` a **1.23.0**; Room sube a **33** con la tabla de cálculos de
coste guardados. Hay **170 pruebas nuevas** (JVM) y **1163 en total**, sin
fallos. Todo sigue sin cuentas, sin anuncios y sin nube.

### Impresoras 3D

- **Impresoras y monitor**: perfiles locales con nombre, tipo (OctoPrint o
  Klipper/Moonraker), dirección, volumen, material y webcam opcional. La clave
  de API se guarda cifrada con el Android Keystore y nunca se muestra.
- **Descubrimiento en la red local**: busca por mDNS, SSDP y sondas a los
  puertos 80 y 4408, con tope de tiempo y botón para cancelar; lo encontrado se
  añade con un toque o se escribe a mano.
- **Monitor en vivo**: estado, trabajo, progreso y temperaturas; pausar,
  reanudar y cancelar; webcam por foto o stream MJPEG; avisos locales al
  terminar o fallar con servicio en primer plano. El http se limita a la red
  local; https fuera no envía la clave en claro.
- **Analizador de G-code**: lee un `.gcode` o `.gco` del móvil o de una
  impresora guardada, en streaming y sin subirlo. Da tiempo del slicer y
  estimación propia, filamento en metros y gramos, capas, altura de capa,
  material, boquilla, tamaño del modelo y avisos de seguridad; el resultado se
  puede pasar a la calculadora de coste.
- **Calculadora de coste**: material, luz, máquina, precio y margen. Guarda los
  cálculos en Room 33 (`print_cost_estimates`), permite borrarlos y exportarlos
  a CSV. Incluye migración explícita 32 → 33.
- **QR WiFi para la placa**: genera un QR `WIFI:` con SSID, contraseña y tipo
  de seguridad; se guarda como PNG, se comparte o se copia el texto.

### STL y modelos

- **Visor y medidas**: abre `.stl` y `.3mf`, gira la pieza, muestra medidas,
  peso estimado y si cabe en el volumen y material del perfil de impresora.
- **Reparar**: suelda vértices, tapa agujeros simples, quita triángulos malos y
  arregla las normales.
- **Escalar y girar**: cambio de tamaño por porcentaje o por medida, giro,
  centrado y apoyo sobre la cama.
- **Cortar**: corte por un plano X, Y o Z, guarda una mitad o las dos y tapa el
  corte si se quiere.
- **Convertir**: STL binario y ASCII, STL a 3MF, 3MF a STL y STL a OBJ, sin
  librerías externas.
- **Generar desde imagen**: litofanía (grises a grosor, inversión, base, altura,
  suavizado y contraste), heightmap con marcha de cubos propia y silueta o logo
  por alfa o umbral de brillo.
- **Generar desde texto**: texto extruido con fuentes del sistema, tamaño,
  altura, centrado y apoyo en la cama, con apertura directa en «Reparar STL».
- **Generar desde QR**: QR extruido con ZXing, tamaño, altura y relieve, placa
  opcional con texto debajo y aviso si se elige menos del tamaño recomendado.
- **Generar paramétrico**: caja o contenedor, cilindro o tubo, arandela, soporte
  en L, organizador de cajones, separador, llavero con agujero y prueba de
  tolerancias, con validación y vista previa en vivo.
- Los generadores trabajan fuera del hilo principal, muestran progreso y se
  pueden cancelar; respetan un límite de 200 000 triángulos con aviso. Todo se
  guarda como archivo nuevo con el selector de Android y se reutiliza el mismo
  visor, escritor STL, resumen y peso.

### Build, CI y documentación

- Compilación debug y release con R8 en verde; la APK firmada se publica en el
  Release del tag con el certificado de siempre.
- README con las 20 secciones, 119 herramientas y los datos de la APK publicada.

## [1.22.0] — 2026-12-15

**Test de velocidad con servidor cercano.** El selector del test añade la opción
**«Cercano (lista propia)»** junto a «Automático» y «Personalizado». La lista
son servidores propios verificados (pocos, sin servidores de Ookla) que se
descargan de `config/speedtest-servers.json` en la rama main y se guardan en
caché: se actualiza sin publicar versión con el botón «Actualizar lista» de la
hoja de ajustes. Al iniciar el test se sondean con unas pocas sondas TCP y un
tope de tiempo, se elige el de menor latencia y se comprueba por HTTPS con
certificado válido; sirve para descarga, subida y ping. Si falla o tarda
demasiado, el test sigue con Cloudflare y lo indica en pantalla. `versionCode`
pasa a **28** y `versionName` a **1.22.0**; Room sigue en **31**, las
herramientas en **106** y hay **29 pruebas nuevas** de validación, JSON,
selección por latencia, caída a Cloudflare, caché y refresco (**993 en total**).

- El archivo publicado va con la lista vacía hasta que Alex apruebe servidores
  propios; la app descarta cualquier entrada sin HTTPS, con host mal escrito o
  con puerto fuera de 1–65535.
- Si la descarga de la lista falla, se sigue usando la caché anterior o
  Cloudflare. Nada se envía: solo se lee el archivo fijo del repositorio.
- El resto del test (catálogo de siempre, «Personalizado», historial y
  resultados) sigue igual. Sin claves nuevas de Room ni cambios de base de datos.

## [1.21.0] — 2026-12-14

**Utilidades.** Cuatro herramientas nuevas que cierran el documento de ideas: el
**cuadro de mando de inicio** (accesos rápidos con favoritas y lo más usado,
estado de la red, última velocidad y rachas de salud, con la parrilla del hub
como respaldo mientras carga), la **copia de seguridad completa** (todas las
tablas y los ajustes en un archivo cifrado con contraseña, exportado e
importado con el selector de Android, sin nube), las **notas rápidas** (título,
texto, etiquetas, buscador y fijadas) y el **mapa de calor WiFi** (señal medida
en una cuadrícula simple, con leyenda y zonas flojas). `versionCode` pasa a
**27** y `versionName` a **1.21.0**; Room sube de **30 a 31** con las tablas
`quick_notes` y `wifi_heat_points`. Pasan a **106 herramientas** y hay **pruebas
nuevas** de las rachas, el cifrado de la copia, las etiquetas de las notas, los
cortes de señal y la migración.

- Todo funciona sin conexión y sin cuentas. La copia usa el selector de archivos
  de Android y se escribe y lee por bloques: no bloquea la interfaz aunque ocupe
  mucho.
- El cuadro de mando se puede apagar en Ajustes para quien prefiera la parrilla
  del hub. Respeta el orden de secciones y las favoritas que ya guarda la app.
- Si la contraseña de la copia no es correcta o el archivo no es válido, se dice
  claro y no se toca ningún dato. El historial de velocidad, el PDF, el
diagnóstico del router, el modo entrega y los recordatorios siguen igual.

## [1.20.0] — 2026-12-14

**Clientes.** Tres herramientas nuevas para el trabajo puerta a puerta: el
**modo entrega** (asistente de cuatro pasos para dejar un Chromecast listo,
con datos del cliente y resumen para compartir en texto o QR), las **visitas
en la ficha** (fecha, qué se hizo y qué aparato se dejó, con una lista global
de todas las visitas) y los **recordatorios sueltos** (una fecha y una nota,
con aviso local, edición y borrado). `versionCode` pasa a **26** y
`versionName` a **1.20.0**; Room sube de **29 a 30** con las tablas
`client_visits` y `reminders`. Pasan a **102 herramientas** y hay **pruebas
nuevas** de las fechas de visita, el resumen de entrega, el tamaño del QR y la
hora del recordatorio.

- Todo funciona sin conexión: el QR se genera en el móvil con ZXing y nada se
  sube a ningún sitio. Si el resumen no cabe en un QR, se comparte como texto.
- El permiso de notificaciones se pide solo al guardar el primer recordatorio,
  no al abrir la app. Sin permiso, el recordatorio se guarda pero no suena.
- Las visitas cuelgan de su cliente con borrado en cascada; el historial de
  velocidad, el informe PDF y el diagnóstico del router de la 1.19.0 siguen
  igual.

## [1.19.0] — 2026-12-13

**Red a fondo.** Tres herramientas nuevas de Red: el **historial de velocidad**
(con la red de cada test, medias de 7 y 30 días, gráfica, filtro, borrado y
CSV), el **informe de red en PDF** (vista previa con casillas, encabezado con
nombre y compartir con el selector de Android) y el **diagnóstico del router**
(doble NAT, redirecciones UPnP y prueba de un puerto, con semáforo y pasos).
`versionCode` pasa a **25** y `versionName` a **1.19.0**; Room sube de **28 a
29** con la tabla `speed_tests`. Pasan a **99 herramientas** y hay **pruebas
nuevas** del historial, las medias, el filtro por red, el texto del PDF, el
doble NAT y el semáforo.

- El historial guarda cada test al terminar; los anteriores a esta versión no
  estaban en la tabla y la lista empieza vacía, sin datos inventados.
- El informe dice qué falta (sin test de velocidad, sin dispositivos, router sin
  respuesta) en vez de dejar el hueco vacío.
- El diagnóstico no cambia nada del router: explica lo que ve y cómo abrir un
  puerto desde su página de configuración. Sin permisos nuevos.

## [1.18.0] — 2026-12-13

**Analizador de red.** Ahora intenta leer la MAC, reúne pistas sin root (DNS
inverso, mDNS, SSDP/UPnP, puertos y cabecera `Server`) y da un **tipo probable
con su motivo**. Android 10+ bloquea la tabla ARP: cuando no hay MAC, se dice en
pantalla y no se inventa ninguna. La lista se guarda **por red**, marca los
dispositivos **nuevos**, conserva el nombre puesto a mano y añade buscador y
filtro por tipo. `versionCode` pasa a **24** y `versionName` a **1.18.0**; Room
sube de **27 a 28** con la tabla `network_devices`. Siguen **96 herramientas** y
hay **868 pruebas** en verde.

- Escaneo por fases, con progreso por fase y botón de cancelar.
- Fabricante por prefijo OUI con la tabla local; sin descargar nada.
- Ficha con IP, MAC o «no disponible», tipo, motivo, fabricante, servicios,
  puertos y servidor; el nombre a mano manda sobre el detectado.

## [1.17.0] — 2026-12-12

**Seguridad práctica.** Sección nueva con **6 herramientas**: auditoría de apps,
ficha, firmas parecidas, enlaces, huellas e historial. `versionCode` pasa a
**23** y `versionName` a **1.17.0**; Room sube de **26 a 27** con la tabla
`security_queries`. El hub pasa a **17 secciones** y **96 herramientas**.
**843 pruebas** en verde.

- Auditoría de apps: todas las instaladas, con buscador y filtros, ordenadas por
  riesgo de 0 a 100 y con el motivo principal al lado de la barra. Resumen en la
  cabecera y exportar CSV.
- Ficha de una app: versión, instalador, fechas, tamaño, target y min SDK,
  firma SHA-256 con copia, avisos de fuera de tienda y accesibilidad, y permisos
  en dos grupos explicados.
- Firmas y nombres parecidos: apps con el mismo certificado y pares con nombre
  muy parecido y firma distinta, marcados para revisar.
- Analizar enlace: reglas locales (esquema, credenciales, IP, punycode,
  subdominios, acortadores, palabras de engaño, puerto y ejecutables) y
  reputación opcional con URLhaus sin clave o VirusTotal con clave.
- Huella de un archivo: SHA-256 en streaming con progreso, comparación con un
  hash pegado y consulta opcional de la huella. El archivo nunca se sube.
- Historial de análisis: las últimas 100 consultas, con borrar una o todas.
- Ajustes de la sección: clave de VirusTotal guardada en el móvil, interruptor de
  reputación apagado por defecto y consumo de la hora y del día.
- Widget: en 1x1 solo el icono, franjas de 1 de alto o de ancho con un mínimo de
  cuatro iconos de las favoritas, y bloques con icono y nombre sin recortar.
- Sin permisos nuevos: se usa `QUERY_ALL_PACKAGES`, que la app ya tenía.

## [1.16.0] — 2026-12-12

**Widget flexible y accesos directos.** `versionCode` pasa a **22** y `versionName`
a **1.16.0**. Room sigue en **26** y no hay herramientas nuevas: las 90 siguen
igual. **784 pruebas** en verde.

- El widget se redimensiona libremente: 1x1 con una herramienta grande, 2x2 con
  cuatro accesos y 4x4 con los ocho del límite. Sin scroll: manda el tamaño.
- Modo herramienta única o lista de 2 a 8, con buscador en su configuración.
- Cada toque abre su herramienta aunque la app ya esté abierta (`singleTask` y
  `onNewIntent`), y atrás vuelve al hub. Enlace `asvtools://tool/<toolId>`.
- Acceso «Añadir widget al escritorio» en Ajustes > Uso.

## [1.15.2] — 2026-12-12

**Ajustes más suaves y coherentes.** `versionCode` pasa a **21** y `versionName` a
**1.15.2**. Solo cambia la parte gráfica: mismas herramientas, mismas claves y
mismos valores por defecto. **771 pruebas** en verde.

## [1.15.1] — 2026-12-12

**Salud.** Sección nueva «Salud» con **19 herramientas** en tres grupos: Deporte,
Alimentación y Mente. `versionCode` pasa a **20** y `versionName` a **1.15.1**;
Room sube de **25 a 26** con su migración y no hay permisos nuevos. **771 pruebas**
en verde. El hub ya tiene 16 secciones y 90 herramientas.

Desde esta versión el segundo número es la versión de las herramientas y el
tercero la de la parte gráfica.

### Deporte

- Temporizador de intervalos: HIIT 40/20, Tabata 20/10, 4x4 y personalizado con
  series extra. Voz, pitido, vibración, pantalla encendida y aviso.
- Diario de entrenamiento con sesiones, ejercicios, récords y gráfica.
- Calculadora de fuerza: Epley, Brzycki, tabla del 50 al 100 % y discos.
- Metrónomo de 30 a 220 BPM con clic generado y vibración.
- Prueba de forma física: marcha de 6 minutos y escalón de Harvard.
- Estiramientos guiados de 3 a 6 minutos con voz, pausa y saltar.

### Alimentación

- Diario de comidas por comida del día con totales y objetivo.
- Macros e IMC: Mifflin-St Jeor, gasto total y reparto por objetivo.
- Lector de códigos de barras con base local que se llena al escanear.
- Recordatorio de agua con historial y avisos cada 1, 2 o 3 horas.
- Planificador de comidas y lista de la compra que se comparte.
- Temporizador de ayuno 14:10, 16:8, 18:6 y propio, con racha.
- Recetario con macros por ración y alta al diario.

### Mente

- Respiración guiada 4-7-8, caja y 4-6, con círculo, voz y cuenta.
- Meditación de 3 a 30 minutos con sesiones, racha y calendario.
- Diario de ánimo del 1 al 5 con etiquetas, notas y medias.
- Ruido blanco, rosa, marrón y lluvia generados en el móvil.
- Higiene del sueño con ciclos de 90 minutos, aviso y hábitos.
- Pausa activa con recordatorio y guía de 1 a 3 minutos.

### Datos

- Room **26** con ocho tablas de alimentación en la 25 y cuatro de mente en la
  26. Migraciones explícitas 24 → 25 y 25 → 26, con claves foráneas en cascada.
- Todo local: sin cuenta, sin nube y sin dependencias de pago.

## [1.14.0] — 2026-12-11

**Altas de clientes.** Sección nueva «Clientes» para preparar la cuenta de Google
de cada cliente y guardarla con su Chromecast. `versionCode` pasa a **19** y
`versionName` a **1.14.0**; Room sube de **22 a 23** con una migración y no hay
permisos nuevos. **697 pruebas** en verde.

### Clientes

- Sección nueva **Clientes** con la herramienta **Altas y cuentas de clientes**.
  El hub ya tiene 15 secciones y 71 herramientas.
- Alta con nombre del cliente, etiqueta o número del Chromecast (opcional) y
  correo. El correo se propone solo: prefijo configurable, nombre en minúsculas
  sin tildes ni espacios y número de dos cifras si el nombre se repite
  (`asv.juanperez01@gmail.com`). Se puede editar siempre.
- Contraseña simple y dictable: de 2 a 4 palabras cortas en minúsculas y dos
  cifras opcionales (`faro-mesa-73`). «Otra» genera una nueva y el campo se puede
  escribir a mano.
- «Copiar correo» y «Copiar contraseña» con un toque y aviso breve.
- «Añadir cuenta» copia el correo y abre la pantalla del sistema para añadir la
  cuenta de Google (`ACTION_ADD_ACCOUNT` con `com.google`, luego el selector de
  cuentas y, si no hay, el registro en el navegador). La cuenta se crea allí, no
  en AsvTools; la app no automatiza el registro.
- «Guardar» deja el alta como **Pendiente** y vuelve a la lista.
- Lista con cliente, correo, etiqueta y estado; el estado cambia con un toque
  (**Pendiente → Creada → Entregada**), con contador de pendientes y creadas.
- Buscador por cliente, correo o etiqueta, sin acentos ni mayúsculas.
- Detalle para ver los datos, mostrar la contraseña, copiar correo o contraseña,
  editar y borrar con confirmación.
- Exportar a CSV las cuentas elegidas con FileProvider y el selector del sistema.
  Por defecto no lleva contraseñas; hay una casilla aparte para incluirlas.
- Ajustes de la herramienta: prefijo del correo, dominio (`gmail.com` por
  defecto), 2, 3 o 4 palabras y si lleva cifras.

### Datos y seguridad

- `client_accounts` con id, cliente, correo, etiqueta, estado, notas, fecha de
  creación y fecha de cambio de estado. Migración **22 → 23** explícita, sin
  tocar ninguna tabla anterior.
- La contraseña se guarda cifrada con AES-256-GCM y una clave propia del Android
  Keystore. Nunca en claro ni en los logs; se descifra solo al mostrarla o
  copiarla. Si el Keystore falla, el alta no se guarda.
- Todo local: sin cuentas, sin nube, sin permisos nuevos y sin subir la APK de
  forma notable.
- 25 pruebas JVM nuevas: correo con tildes y nombres repetidos, contraseña,
  validación, cifrado y descifrado con clave de prueba, y migración 22 → 23.

## [1.13.0] — 2026-12-11

**Ajustes finos y README simple.** El test de velocidad deja de pedir direcciones a
mano, Ajustes explica cada opción y el README cabe en una pantalla. `versionCode`
pasa a **18** y `versionName` a **1.13.0**; Room sigue en **22** y no hay permisos
nuevos. **672 pruebas** en verde.

### Test de velocidad

- La hoja de ajustes lista los servidores con un toque: Cloudflare, Clouvider y
  Sharktech, con región y ping. «Automático» usa el de menor ping.
- «Personalizado» mantiene las cuatro direcciones a mano, con las mismas claves de
  DataStore. Sin claves nuevas.
- Validación por campo, con el aviso junto al campo: URL con `https://` y host,
  host sin esquema, barras ni puerto, y puerto entre 1 y 65535. Nada se guarda mal.
- Una línea en la pantalla del test muestra el servidor activo.
- Si el servidor no responde, el aviso lo dice claro y ofrece «Revisar servidor»,
  que abre la hoja de ajustes. Nada de errores genéricos.

### Ajustes y documentación

- Ajustes generales explica cada opción en una línea, incluida la caché con su
  tamaño.
- README corto y visual: una frase, la tabla de las 14 secciones con su número de
  herramientas, la descarga y cómo compilar.
- Los Releases de GitHub pasan a notas de 3 o 4 líneas, con el enlace a la APK. El
  detalle se queda en este CHANGELOG.
- 23 pruebas JVM nuevas para URL, host, puerto, servidor personalizado y resolución
  del servidor activo.

## [1.12.0] — 2026-12-11

**Más claro y a tu orden.** El hub se rediseña para buscar, plegar y reordenar,
y Ajustes se queda solo con lo que afecta a toda la app. `versionCode` pasa a **17**
y `versionName` a **1.12.0**; Room sigue en **22** y no hay permisos nuevos.

### Diseño

- Tokens centralizados en `core/theme/DesignTokens.kt`: espaciado de 4, 8, 12,
  16 y 24 dp, radios de 12, 16 y 24, movimiento de 150 a 220 ms y un acento
  sobrio por sección para claro y oscuro.
- Componentes compartidos para buscador, cabecera de sección, fila de herramienta,
  fila de dato, estado vacío, aviso y botón de icono de 48 dp.
- Superficies planas con filetes finos, menos texto por pantalla y transiciones
  cortas que respetan la escala de animación del sistema.
- Tamaño de letra de la app: normal, grande (1,15×) y muy grande (1,3×).

### Hub

- Cabecera compacta con nombre, buscador, ordenar y ajustes.
- Buscador de las **70 herramientas** por nombre y descripción, sin acentos,
  agrupado por sección y con estado vacío.
- Fila de favoritas reutilizando atajos y widget, con pulsación larga, vibración
  corta y aviso.
- Fila de las **5 últimas acciones** leída de `tool_history`; si está vacía, no se
  muestra.
- **14 secciones plegables** con icono, nombre, contador y sus herramientas; el
  estado se guarda en `hub_collapsed_sections`.
- Modo **Ordenar** con asa de arrastre, flechas arriba/abajo de 48 dp y
  «Restablecer orden». El orden vive en `hub_section_order` y una sección nueva
  se añade al final sin perder lo elegido.

### Ajustes

- Ajustes generales cortos en cinco grupos: Aspecto, Uso, Almacenamiento,
  Privacidad y Acerca de. Fuera los servidores del test de velocidad.
- Aspecto: tema, tamaño de letra y restablecer orden de secciones.
- Uso: historial global, favoritas y atajos, borrar recientes y borrar historial.
- Almacenamiento: caché con tamaño real y borrado con confirmación.
- Privacidad: todo local, sin cuentas ni nube, qué herramientas usan red y estado
  de permisos. Acerca de: versión, firma, actualización manual y licencias.
- Los servidores del test de velocidad pasan a la hoja «Ajustes del test de
  velocidad», con las **mismas claves** de DataStore y los mismos valores por
  defecto. El resto de ajustes de herramienta siguen en su pantalla, sin copias
  en Ajustes.
- **649 pruebas JVM**, 6 nuevas de la lógica de ajustes y 10 del orden del hub.
- Sin claves renombradas: solo se añade `app_font_scale`. Room 22 no cambia.

## [1.11.0] — 2026-12-11

**Todo lo que queda.** Cuatro secciones nuevas, quince herramientas más y Room 22.
`versionCode` pasa a **16** y `versionName` a **1.11.0**; la base sube de **20 a 22**
con dos migraciones explícitas. Ya está todo lo planificado: red, dispositivos,
imágenes, texto, audio, documentos y diagnóstico en una sola app local.

### Audio

- **Tonos y ruido** con `AudioTrack`: tono de 20 Hz a 20 kHz, ruido blanco y rosa,
  barrido lineal o logarítmico, volumen con deslizador y foco de audio.
- **Silbato y sirena** de emergencia, con antorcha intermitente opcional y aviso
  de volumen alto.
- **Morse** con texto a puntos y rayas, reproducción por tono, linterna o ambos.

### Batería y sistema

- **Diagnóstico de carga** con corriente, voltaje, potencia, temperatura y %/hora
  a partir de muestras reales; comparación de dos cargadores con marca de cambio.
- **Test de pantalla** con seis colores, píxeles muertos, uniformidad y multitáctil;
  brillo al 100 % y restauración al salir.
- **Atajos y widget**: favoritas con estrella, hasta cuatro atajos dinámicos y un
  widget `RemoteViews` 2×2 que abre la herramienta elegida.
- **Historial global** de todas las herramientas, con búsqueda sin acentos, filtros
  por tipo y fecha, salto a la herramienta y borrado con confirmación.

### Documentos

- **Escáner** con cámara o galería, detección local de esquinas, ajuste manual,
  recorte en perspectiva y mejora en grises con contraste y vista previa.
- **Varias páginas** con reordenación, nombre editable y resolución de 1240,
  1653 o 2480 px.
- **PDF A4** con `PdfDocument`, guardado en el almacenamiento propio y compartido
  con FileProvider, sin permisos de almacenamiento.
- **Biblioteca** con miniatura, páginas, fecha y tamaño; abrir, compartir, renombrar
  y borrar con confirmación, más búsqueda por nombre.

### Diagnóstico del dispositivo

- **Sensores en vivo** con lista completa y gráficas de acelerómetro, giroscopio,
  magnetómetro y luz, pausa y reinicio.
- **Batería real** con salud, capacidad estimada, temperatura, voltaje, tecnología
  y ciclos cuando el sistema los publica; gráficas de nivel y temperatura.
- **Almacenamiento y hardware** con disco, RAM, núcleos, frecuencias, ABI, modelo,
  Android, parche, kernel, densidad, resolución y huella.
- **Altavoz y micrófono**: barrido por canal y grabación con nivel en vivo.
- **Benchmark ligero** de CPU y RAM con nota orientativa y comparación.
- **Apps y permisos**: lista con versión, tamaño y permisos, exportación del APK
  con el selector del sistema y revisión de permisos peligrosos con salto a ajustes.

### Datos y privacidad

- **Room 22** con dos migraciones: **20→21** crea `tool_history` y **21→22** crea
  `scanned_documents`; ninguna tabla anterior cambia.
- **633 pruebas JVM**, 54 nuevas en esta versión, sin emulador.
- Nuevo permiso `QUERY_ALL_PACKAGES`, explicado en la app y usado solo para listar
  apps y exportar su APK. `RECORD_AUDIO` y `CAMERA` amplían su uso al test de
  micrófono, el escáner y la antorcha.
- Sin cuentas, sin nube, sin OCR y sin telemetría: todo se queda en el móvil.

## [1.10.0] — 2026-12-10

**Red, todo en uno.** Esta versión reúne en **Herramientas de Red** el WiFi y el
test de velocidad y añade trece herramientas nuevas: alertas de red, consumo de
datos, IP pública, whois, consultas DNS, calculadora de subred, traceroute con
MTU, Wake-on-LAN, ping a juegos, monitor de velocidad programado, calidad por
operador, cobertura WiFi por habitaciones y puertos del propio móvil.
`versionCode` pasa a **15** y `versionName` a **1.10.0**; la base de datos Room
sube de **16 a 20**.

### Herramientas de Red

- WiFi y test de velocidad dejan el hub y pasan a **Herramientas de Red**, sin
  tarjetas duplicadas y manteniendo sus rutas e historiales.
- Cinco grupos con orden estable: **WiFi**, **Velocidad y estabilidad**,
  **Dispositivos y red local**, **Internet y DNS** y **Herramientas avanzadas**.
- El hub sigue mostrando el estado real de cada herramienta.

### Alertas de red

- Dispositivos conocidos y avistamientos con Room 17
  (`network_known_devices` y `network_sightings`).
- Aviso local opcional cuando aparece un equipo nuevo; el aviso en pantalla
  funciona aunque no haya permiso de notificaciones.

### Consumo de datos e IP pública

- Consumo por app con `NetworkStatsManager` y `PACKAGE_USAGE_STATS`, separado
  en móvil y WiFi, con el permiso explicado en pantalla.
- IP pública con país, ciudad, ASN y proveedor, más el estado de VPN del
  sistema y el aviso de CGNAT.

### Whois, DNS y subred

- **Whois/RDAP** propio para dominios e IP con respuesta en bruto copiable.
- **Consultas DNS** por UDP/53 a Cloudflare, Google, Quad9, OpenDNS y el DNS de
  la red, con A, AAAA, MX, TXT, NS, CNAME, SOA y PTR, y comparación de
  propagación.
- **Calculadora de subred** IPv4 e IPv6 con máscara, rango, hosts y subredes,
  sin red.

### Traceroute y Wake-on-LAN

- **Traceroute** con socket ICMP sin privilegios, TTL creciente, máximo de
  saltos configurable, cancelación y parada al salir.
- **MTU estimado** con el bit de no fragmentar y búsqueda binaria, con aviso de
  que en Android es una estimación.
- **Wake-on-LAN** con equipos guardados en Room 18 (`wol_devices`), paquete
  mágico estándar por UDP al 9 o al 7, puerto propio y difusión calculada de la
  red WiFi actual.

### Ping a juegos y monitor de velocidad

- **Ping a juegos** con TCP connect a diez servicios populares y servidores
  propios, mínimo, mediana, media, jitter y pérdida, tabla ordenada y mejor
  destacado.
- **Monitor de velocidad programado** cada X horas o una vez a una hora, con
  umbrales opcionales de descarga, subida y ping, historial y gráfica en Room
  19 (`speed_schedules` y `speed_schedule_results`).
- Aviso solo al cruzar un umbral o si la prueba falla, con WorkManager y aviso
  del consumo de datos.

### Calidad, cobertura y puertos propios

- **Calidad por operador y roaming** con historial agrupado, orden por calidad,
  gráfica de latencia, descarga opcional y borrado por operador en Room 20
  (`carrier_quality_samples`).
- **Cobertura WiFi por habitaciones** con señal media, colores de buena,
  regular y mala, mejor y peor habitación y canal menos saturado en 2,4 y
  5 GHz (`wifi_rooms` y `wifi_room_scans`).
- **Puertos del propio móvil** en 127.0.0.1 y las IPv4 locales, con rango
  configurable, servicio probable e interfaz, sin escanear otras máquinas.

### Base de datos

- **Room 20** con cinco migraciones nuevas y explícitas: **16→17** alertas de
  red, **17→18** Wake-on-LAN, **18→19** monitor de velocidad, **19→20**
  calidad por operador y cobertura WiFi. No se toca ninguna tabla anterior y
  no hay borrado destructivo.
- Esquemas exportados `17.json`, `18.json`, `19.json` y `20.json`.

### Build, CI y documentación

- `versionName` 1.10.0 y `versionCode` 15; el workflow publica
  `AsvTools-1.10.0.apk` firmada en el Release del tag.
- Dependencia nueva: `androidx.work:work-runtime-ktx` 2.9.1, gratuita. Sin
  cuentas, sin claves de API y sin servicios de pago.
- Pruebas JVM: **486 en total**, 0 fallos (186 nuevas desde la 1.9.0).
- README con las 21 herramientas de red, Room 20, los permisos nuevos y los
  datos de la APK publicada.

## 1.9.0 — 2026-12-10

**Sensores.** Esta versión añade la sección **Sensores** con cuatro herramientas:
nivel de burbuja, altímetro y barómetro, velocímetro HUD y afinador. Todo se
calcula en el móvil, sin cuentas y sin conexión. `versionCode` pasa a **14** y
`versionName` a **1.9.0**; la base de datos Room sube a **16**.

### Sección Sensores

- Nuevo índice en el hub con `ToolId.SENSORS` y un grupo, **Movimiento y
  entorno**, con las cuatro herramientas activas.
- Sin dependencias nuevas: usa `SensorManager`, `LocationManager`, `AudioRecord`
  y Canvas del sistema.

### Nivel de burbuja

- Burbuja circular con `TYPE_GRAVITY` o, si no existe, `TYPE_ACCELEROMETER`.
- Lectura de los ejes X e Y y de la inclinación total en grados.
- **Sensibilidad y amortiguación** por niveles y **calibración** que guarda el
  cero actual en DataStore; al volver a abrir se mantiene.
- Aviso **«¡Centrado!»** con texto y color; pitido corto con `ToneGenerator` y
  vibración al entrar en el centro, con interruptor.
- Sin acelerómetro, aviso claro y pantalla inerte. La matemática pura de
  `BubbleMath` tiene pruebas JVM.

### Altímetro y barómetro

- Presión con `TYPE_PRESSURE` en hPa y mmHg.
- **Altitud barométrica** con referencia al nivel del mar ajustable (1013,25 hPa
  por defecto) y botón para restablecerla.
- **Tendencia** de los últimos 15 minutos con flecha y texto: sube, baja,
  estable o caída rápida (posible tormenta), con la tasa en hPa/h.
- **Gráfica** de la presión de los últimos 15 minutos con Canvas.
- **GPS opcional**: altitud del GPS junto a la barométrica y botón «Ajustar
  referencia con el GPS». Sin permiso o sin señal, el barómetro funciona solo.
- **Historial** con guardar ahora, nota opcional y toma automática cada 30 s.
  Lista con borrado por lectura y borrado total con confirmación.
- Room **15→16**: la migración crea `pressure_readings` y exporta `16.json`.

### Velocímetro HUD

- Velocidad por GPS con `LocationManager`; si el proveedor no la da, se calcula
  con la distancia y el tiempo entre posiciones y se suaviza con media móvil.
- Cifra grande en **km/h o mph**, con selector guardado en DataStore.
- **Máximo, media y distancia** del viaje, con botón de reiniciar.
- **Pantalla encendida**, **orientación apaisada** y **modo espejo** para el
  parabrisas, guardados en DataStore.
- Estado de la señal (buscando, buena o débil) con la precisión en metros.
- Se para al salir: sin servicios ni notificaciones nuevas.

### Afinador

- Captura con `AudioRecord` mono a 44,1 kHz y permiso `RECORD_AUDIO` como el
  sonómetro. El micrófono se libera al parar o salir.
- **Detección de tono propia** (YIN simplificado) con umbral de volumen y de
  confianza; cubre de 82 Hz a 2 kHz.
- Nota y octava, frecuencia y **desviación en cents**, con aguja de −50 a +50.
- **«Afinado»** dentro de ±5 cents con icono y texto, no solo color.
- Referencia **A4 de 415 a 466 Hz** (440 por defecto) en DataStore.
- Modos **cromático, guitarra y bajo**, con las cuerdas y la más cercana.
- Barra de volumen de entrada e iniciar/parar.

### Base de datos

- **Room 16**: la migración **15→16** crea `pressure_readings` (`id`,
  `pressureHpa`, `altitudeM`, `note`, `recordedAt`). No se toca ninguna tabla
  anterior y las migraciones previas siguen igual.
- Esquema exportado `16.json`.

### Build, CI y documentación

- `versionName` 1.9.0 y `versionCode` 14; el workflow publica
  `AsvTools-1.9.0.apk` firmada en el Release del tag.
- Sin dependencias nuevas: `SensorManager`, `LocationManager`, `AudioRecord` y
  Canvas ya estaban disponibles. Sin cuentas, sin claves de API y sin servicios
  de pago.
- Pruebas JVM: **78 nuevas** (burbuja, altímetro, velocímetro y afinador);
  **300 pruebas en total**, 0 fallos.
- README con la sección Sensores, Room 16, las cuatro herramientas y los datos
  de la APK publicada.

## 1.8.0 — 2026-12-09

**Mapas y GPS.** Esta versión añade la sección **Mapas y GPS** completa:
conversor de coordenadas, waypoints guardados en Room y mapa sin conexión con
brújula al waypoint y medidas de distancia y superficie. `versionCode` pasa a
**13** y `versionName` a **1.8.0**; la base de datos Room sube a **15**.

### Sección Mapas y GPS

- Nuevo índice en el hub con `ToolId.MAPS_GPS` y tres herramientas en tres
  grupos: **Coordenadas**, **Mapas** y **Navegación**.
- Las tres herramientas están activas: conversor, waypoints y mapa sin conexión.
- Todo funciona sin cuentas y sin servicios de pago. El mapa usa teselas de
  OpenStreetMap y la ubicación del móvil, sin Google Play Services.

### Conversor de coordenadas

- Conversión en las dos direcciones entre **decimal**, **GMS** (grados, minutos
  y segundos), **GDM** (grados y minutos decimales), **UTM** y **MGRS**.
- Resultados grandes y seleccionables, con botón de copiar en cada formato.
- Validación de latitud, longitud, zona UTM y banda MGRS; los valores fuera de
  rango muestran un error concreto en vez de un resultado inventado.
- Sin red: toda la matemática se ejecuta en el dispositivo.
- Botón **Guardar como waypoint** con las coordenadas del resultado actual.

### Waypoints

- Tabla nueva `waypoints`: `id`, `name`, `notes`, `latitude`, `longitude`,
  `createdAt` y `updatedAt`.
- Alta desde el conversor, desde la ubicación actual o escribiendo las
  coordenadas a mano. Nombre obligatorio de hasta 80 caracteres y notas
  opcionales.
- Lista con búsqueda por nombre o notas, orden por fecha o nombre, edición y
  borrado con confirmación.
- Detalle con coordenadas en decimal y GMS, distancia y rumbo desde la
  ubicación actual, copiar cada formato y compartir un enlace
  `geo:0,0?q=lat,lon(nombre)`.
- **QR** del enlace con ZXing, para verlo en pantalla o compartirlo como imagen.
- Ubicación con `LocationManager` y permiso comprobado; sin permiso, la pantalla
  pide concederlo y el resto sigue disponible.

### Mapa sin conexión

- Mapa con **osmdroid 6.1.20** y teselas Mapnik de OpenStreetMap, centrado en
  la ubicación actual o en la última conocida.
- Botones de **mi ubicación**, acercar y alejar, y barra de escala. La
  atribución a OpenStreetMap queda siempre visible.
- **Caché de teselas en disco** (hasta 100 MB, privada de la app): lo ya visto
  se puede consultar sin datos. Aviso claro cuando no hay conexión.
- Permiso de ubicación como en el rastreador de 1.5.0; la pantalla sigue siendo
  útil sin permiso para ver el mapa y medir.
- Selector de waypoint guardado, marca en el mapa y distancia y rumbo en vivo.
- Botón **Ir a este waypoint** desde el detalle del waypoint.

### Brújula y medidas

- **Flecha** desde la ubicación actual al waypoint, orientada con
  `TYPE_ROTATION_VECTOR` y respaldo de acelerómetro + magnetómetro.
- Si el móvil no tiene brújula, el mapa queda con el **norte arriba**, se oculta
  la flecha y la pantalla lo explica.
- **Medir distancia**: toques sobre el mapa, línea y longitud total en metros o
  kilómetros.
- **Medir área**: polígono cerrado y superficie en m², hectáreas o km².
- **Deshacer** el último punto y **borrar** toda la medida.
- La matemática de distancias y áreas vive en un archivo puro, con pruebas JVM,
  separada de la pantalla.

### Base de datos

- **Room 15**: la migración **14→15** crea `waypoints` y su índice. No se toca
  ninguna tabla anterior y las migraciones previas siguen igual.
- Esquema exportado `15.json`.

### Build, CI y documentación

- `versionName` 1.8.0 y `versionCode` 13; el workflow publica
  `AsvTools-1.8.0.apk` firmada en el Release del tag.
- Sin dependencias nuevas: osmdroid y ZXing ya estaban en el proyecto. Sin
  cuentas, sin claves de API y sin servicios de pago.
- Pruebas JVM: **90 nuevas** (conversor, waypoints, medidas y formatos);
  **222 pruebas en total**, 0 fallos.
- README con la sección Mapas y GPS, Room 15, el mapa sin conexión y las
  medidas.

## 1.7.0 — 2026-12-09

**Cálculo y medición.** Esta versión añade la sección **Cálculo y medición**
completa: calculadora multiuso con cinco pestañas, sonómetro con calibración,
medidor de luz y generador de tonos, ruido blanco/rosa y barridos. `versionCode`
pasa a **12** y `versionName` a **1.7.0**; la base de datos Room **no cambia** y
sigue en **14**.

### Sección Cálculo y medición

- Nuevo índice en el hub con `ToolId.CALC_MEASURE` y cuatro herramientas en tres
  grupos: **Calculadoras**, **Sensores** y **Audio**.
- Todas las herramientas están activas; ya no queda ninguna como «Próximamente».
- Todo funciona sin conexión y sin servicios en la nube.

### Calculadora multiuso

- Una pantalla con cinco pestañas: **Propina y cuenta**, **Porcentajes**,
  **Regla de tres**, **Unidades** y **Tallas**, con resultados grandes,
  seleccionables y botón de copiar.
- Propina con atajos 5/10/15/20 %, número de personas y redondeo hacia arriba
  por persona; el total y la propina se ajustan para que las partes cuadren.
- Porcentajes: X % de Y, qué % es X de Y, variación porcentual, descuento y
  aumento con IVA opcional (21/10/4 % o importe propio).
- Regla de tres directa e inversa.
- Unidades de longitud, masa, temperatura, datos en base 1024 y 1000, área,
  volumen, velocidad y tiempo; la temperatura usa su fórmula real y los datos
  indican la base. Dos campos que se actualizan entre sí.
- Tallas de ropa y calzado para hombre, mujer y niño en EU/US/UK/cm con tablas
  reales; si una combinación no existe se avisa en vez de inventar un número.
- DataStore recuerda la última categoría y unidades de cada pestaña. Sin
  historial ni Room.

### Sonómetro

- Captura con `AudioRecord`: PCM 16 bits, mono, 44,1 kHz y bloques de 50 ms;
  RMS por bloque, dBFS y nivel aproximado en dB con desfase de calibración
  ajustable (±30 dB) guardado en DataStore.
- Número grande con colores por tramos, gráfica de 30 s con Canvas, mínimo,
  media, máximo y pico retenido, iniciar/parar y reiniciar estadísticas.
- `RECORD_AUDIO` se pide al entrar con una explicación; sin permiso no se abre
  el micrófono y la pantalla ofrece abrir los ajustes.
- El micrófono se libera al pausar o salir: no hay captura en segundo plano.
- Aviso visible de que no es un instrumento profesional.

### Medidor de luz

- Lux en vivo con `Sensor.TYPE_LIGHT`, sin permisos.
- Gráfica de 30 s con escala logarítmica, mínimo, media y máximo, y botón de
  reiniciar.
- Tabla orientativa de referencia (noche, interior, oficina, nublado y sol
  directo) y aviso claro si el móvil no tiene el sensor.

### Generador de tonos, ruido y barrido

- Tono senoidal de 20 Hz a 20 kHz con campo numérico, deslizador logarítmico y
  atajos 100 Hz, 440 Hz, 1 kHz, 5 kHz, 10 kHz y 15 kHz; la fase es continua y
  no hay clic al cambiar de frecuencia.
- Ruido blanco y ruido rosa real (filtro de Paul Kellet).
- Barrido de 20 Hz a 20 kHz con desde/hasta configurables, duración de 1 a 60 s,
  lineal o logarítmico, frecuencia actual en pantalla, ascendente/descendente,
  bucle opcional y parada en cualquier momento.
- Audio con `AudioTrack` en streaming: PCM 16 bits, mono, 48 kHz y atributos de
  música. Pide foco de audio y, si otra app lo toma, pausa y avisa. Un fallo de
  AudioTrack muestra un error legible.
- Volumen con deslizador (35 % al empezar) y aviso de que un volumen alto mucho
  tiempo daña el oído y el altavoz. El audio se para al pausar o salir.
- DataStore guarda la última frecuencia, el volumen y los ajustes del barrido.

### Permisos

- Permiso nuevo: **`RECORD_AUDIO`**, solo para el sonómetro. Se declara el
  micrófono como hardware opcional (`uses-feature required="false"`).
- El sensor de luz se declara opcional y no necesita permisos.

### Base de datos

- **Room sigue en 14**: la 1.7.0 no añade tablas ni migraciones. La calculadora,
  el sonómetro, el medidor de luz y el generador guardan sus ajustes en
  DataStore.

### Build, CI y documentación

- `versionName` 1.7.0 y `versionCode` 12; el workflow publica
  `AsvTools-1.7.0.apk` firmada en el Release del tag.
- Sin dependencias nuevas: Canvas, AudioRecord, AudioTrack y el sensor de luz
  son APIs del sistema. Sin red ni servicios de pago.
- Pruebas JVM: **73 nuevas** (calculadora, unidades, tallas, dB y estadísticas
  del sonómetro, tramos de lux, frecuencia y fase, ruido blanco y rosa, barrido
  y muestras PCM); **132 pruebas en total**.
- README con la sección Cálculo y medición, el permiso nuevo, el árbol de
  paquetes y la tabla de versiones.

## 1.6.0 — 2026-12-08

**Imágenes y privacidad.** Esta versión añade la sección **Imágenes y
privacidad** completa: limpiar metadatos EXIF, redimensionar y comprimir,
comparar archivos por hash y códigos 2FA TOTP con el secreto cifrado en el
Android Keystore. `versionCode` pasa a **11** y `versionName` a **1.6.0**; la
base de datos Room sube a **14**.

### Sección Imágenes y privacidad

- Nuevo índice **Imágenes y privacidad** en el hub con cuatro herramientas en
  cuatro grupos: **Limpiar metadatos**, **Redimensionar y comprimir**,
  **Comparar archivos por hash** y **Códigos 2FA (TOTP)**.
- Todo se procesa en el dispositivo: las fotos y los archivos no se suben ni se
  copian a ningún servidor, y no se añaden permisos de almacenamiento porque se
  usan los selectores del sistema y el FileProvider existente.
- Bandeja única de archivos compartidos: una foto recibida con `ACTION_SEND`
  abre **Limpiar metadatos** y cualquier otro tipo abre **Comparar archivos por
  hash**.

### Limpiar metadatos

- Lectura del EXIF con **androidx.exifinterface 1.3.7**: fecha, cámara, software,
  orientación, ISO, exposición, distancia focal y ubicación GPS, con aviso cuando
  la foto no lleva metadatos legibles.
- Elección de qué quitar (ubicación, fecha, dispositivo, software o todo el EXIF)
  y vista previa del tamaño antes y después.
- La copia corrige la **orientación** de los píxeles para que se vea igual sin el
  tag `Orientation`; el original nunca se modifica.
- Recepción por **compartir desde otra app** o con el selector de fotos; la copia
  se guarda en `Pictures/AsvTools` con MediaStore.

### Redimensionar y comprimir

- Tamaño por **porcentaje**, **ancho máximo** o **libre**, conservando la
  proporción y sin ampliar nunca la foto.
- Salida **JPEG con calidad 40-100**, **WebP con pérdida** o **WebP sin pérdida**,
  con opción de quitar los metadatos al recomprimir (activada por defecto).
- **Peso estimado** calculado comprimiendo en memoria antes de escribir nada, más
  el resultado final tras guardar.
- Guardar en `Pictures/AsvTools` o compartir la copia con el FileProvider; el
  original se conserva.

### Comparar archivos por hash

- Dos huecos con el selector de documentos del sistema o recibiendo archivos
  compartidos de cualquier tipo, sin pedir permisos.
- **MD5, SHA-1 y SHA-256** en un solo recorrido por bloques de 64 KiB, sin cargar
  el archivo en memoria, con progreso por archivo y botón de **cancelar**.
- Si los tamaños ya difieren se avisa al instante sin hashear, con la opción de
  calcularlos igualmente; el resultado dice «Son idénticos» o «Son distintos» y
  muestra nombre, tamaño, fecha, los tres hashes y botón de copiar.

### Códigos 2FA (TOTP)

- Alta de cuentas pegando un enlace `otpauth://totp/…` o **escaneando su QR** con
  el lector CameraX + ZXing que ya usaba la sección Códigos, sin duplicarlo.
- Parseo de emisor, cuenta, secreto Base32, **6 u 8 dígitos**, periodo de **30 o
  60 s** y algoritmo **SHA-1, SHA-256 o SHA-512**, con errores concretos para
  enlaces que no son TOTP, secretos inválidos y valores no admitidos.
- Generación con **RFC 6238** y `javax.crypto.Mac`, refresco cada 250 ms con
  cuenta atrás del periodo y copia del código al portapapeles.
- Búsqueda por emisor o cuenta, orden manual con flechas arriba/abajo y borrado
  con confirmación.
- El secreto se cifra con **AES-GCM** y una clave no exportable del **Android
  Keystore**; en Room solo se guardan el texto cifrado y su IV. Si el Keystore
  falla o se invalida se muestra un error claro y **nunca** se guarda en claro.
- La exportación/importación de cuentas queda documentada como TODO comentado,
  sin implementar y sin nube.

### Base de datos

- **Room 14**: la migración **13 → 14** crea `totp_accounts` (`id`, `emisor`,
  `cuenta`, `secretoCifrado`, `iv`, `digitos`, `periodo`, `algoritmo`, `orden`,
  `creado`), sin migración destructiva y conservando historiales, rutas y
  ajustes anteriores.

### Build, CI y documentación

- `versionName` 1.6.0 y `versionCode` 11; el workflow publica
  `AsvTools-1.6.0.apk` en el Release del tag.
- Dependencia nueva: **androidx.exifinterface 1.3.7**. No se añaden librerías de
  pago ni servicios en la nube.
- Pruebas JVM nuevas: vectores de la **RFC 6238** para SHA-1, SHA-256 y SHA-512,
  parseo de `otpauth://` con sus errores y comparación de hashes con archivos
  temporales (59 pruebas en total).
- README con la sección Imágenes y privacidad, el árbol de paquetes, la
  dependencia nueva, la tabla de versiones y el esquema de Room 14.

## 1.5.0 — 2026-12-08

**Brújula y ruta.** Esta versión añade la sección **Brújula y ruta** completa:
brújula de sensores y rastreador GPS con mapa OpenStreetMap, filtro de Kalman,
estadísticas con gráficas y exportación GPX/CSV. `versionCode` pasa a **10** y
`versionName` a **1.5.0**; la base de datos Room sube a **13**.

### Sección Brújula y ruta

- Nuevo índice **Brújula y ruta** en el hub con dos herramientas: **Brújula** y
  **Rastreador de ruta**.
- La brújula no usa permisos; el rastreador guarda las rutas solo en el
  dispositivo y no envía nada fuera en su uso normal.

### Brújula

- Rumbo con `TYPE_ROTATION_VECTOR` y respaldo de acelerómetro + magnetómetro con
  filtro de paso bajo de 0,15; la aguja se anima sin saltos.
- Rumbo en grados, punto cardinal de 16 posiciones, precisión del sensor,
  inclinación del móvil y aviso de calibración en ocho.
- Norte verdadero opcional con la declinación de `GeomagneticField` y la última
  ubicación conocida; sin permiso de ubicación se queda en norte magnético y la
  pantalla lo explica.
- Pantalla encendida opcional mientras la pantalla está visible. El norte
  verdadero y la pantalla encendida se guardan en DataStore.

### Rastreador de ruta

- Grabación con `LocationManager` (GPS y red, sin Google Play Services) y
  servicio en primer plano de tipo `location`, con notificación que muestra
  distancia y tiempo y permite terminar.
- Mapa con **osmdroid 6.1.20** y teselas Mapnik de OpenStreetMap, con atribución
  visible y caché privada limitada.
- Iniciar, pausar, reanudar y terminar; la pausa no suma distancia ni tiempo en
  movimiento.
- Recuperación de una ruta interrumpida con el id en DataStore y los puntos en
  Room, sin romper la grabación en curso.
- Historial de rutas terminadas y detalle con mapa, métricas, gráficas y borrado
  en cascada de los puntos.

### Filtro Kalman y estadísticas

- Filtro de **Kalman 1D** de posición y velocidad por eje, en un plano local en
  metros y sin librerías nuevas; el punto guardado en `route_points` es el
  filtrado.
- Se descartan los fixes con precisión peor de **30 m** y los saltos que
  implicarían más de **45 m/s** (unos 162 km/h); la puerta de calidad sigue
  activa aunque el suavizado esté apagado.
- Ajuste del filtro en la pantalla de ruta con DataStore, **activado por
  defecto** y aplicable en caliente.
- Estadísticas completas: distancia, duración total y en movimiento, ritmo medio
  y mejor ritmo (kilómetro más rápido), velocidad media, máxima y final,
  desnivel positivo y negativo, altitud mínima y máxima, precisión media y
  porcentaje de tiempo sin señal.
- Las velocidades se calculan con el tiempo entre puntos, no con el campo
  `speed` del GPS; los huecos de más de 10 s cuentan como pérdida de señal.
- Dos gráficas con **Canvas de Compose** en el detalle: perfil de altitud y
  velocidad a lo largo de la ruta.

### Exportación GPX y CSV

- **GPX 1.1** con `ele`, `time` y extensiones propias `asv:speed` y
  `asv:accuracy`; **CSV** con `timestamp`, `latitud`, `longitud`, `altitud`,
  `velocidad` y `precisión`.
- Botones en el detalle para compartir con el FileProvider existente y para
  guardar en `Download/AsvTools` con MediaStore; hasta Android 9 se pide
  `WRITE_EXTERNAL_STORAGE`.
- Nombres `AsvTools-ruta-YYYYMMDD-HHmm.gpx` y `.csv`; si la ruta no tiene
  puntos, los botones se desactivan y la pantalla lo avisa.

### Snap a vías opcional

- Ajuste **apagado por defecto** con aviso de que requiere conexión y de que
  enviaría los puntos a un servidor público de Valhalla.
- Endpoint `trace_route` y clave propios configurables en DataStore, con cliente
  HTTP mínimo y mapeo de la polilínea de respuesta.
- La estructura queda preparada sin llamar a la red en el uso normal: no hay
  peticiones ni trabajo en segundo plano.

### Base de datos

- **Room 13**: la migración **11 → 12** crea `routes` y `route_points` con clave
  foránea en cascada e índices por ruta y tiempo; la **12 → 13** añade a
  `routes` los agregados de estadísticas con `ALTER TABLE`, sin tocar los puntos.
- Sin migración destructiva: escaneos, tests, estabilidad, bufferbloat,
  etiquetas NFC, códigos, Bluetooth y rutas anteriores se conservan.

### Build, CI y documentación

- `versionName` 1.5.0 y `versionCode` 10; el workflow publica
  `AsvTools-1.5.0.apk` en el Release del tag.
- Dependencia nueva: **osmdroid 6.1.20** (Apache 2.0, sin clave de API). Se añade
  **JUnit 4.13.2** solo para pruebas JVM.
- Prueba JVM de los exportadores (genera, relee y cuenta los puntos del GPX y
  del CSV), de las estadísticas y del filtro de Kalman.
- README con la sección Brújula y ruta, permisos, árbol de paquetes,
  dependencias, tabla de versiones y esquema de Room 13.

## 1.4.0 — 2026-12-07

**Bluetooth.** Esta versión añade la sección **Bluetooth** completa: escáner
BLE, detector de rastreadores, buscador de dispositivos por señal, inspector
GATT y emulador de beacons. `versionCode` queda en **9** y `versionName` en
**1.4.0**; la base de datos Room sube a **11**.

### Sección Bluetooth

- Nuevo índice **Bluetooth** en el hub con cinco herramientas: **Escáner BLE**,
  **Detector de rastreadores**, **Buscar dispositivo**, **Inspector GATT** y
  **Emulador de beacon**.
- Todo el escaneo, la conexión y el anuncio funcionan solo con la app abierta y
  la pantalla encendida; no hay servicio en segundo plano ni escaneo oculto.
- Se añaden `BLUETOOTH_SCAN`, `BLUETOOTH_CONNECT` y `BLUETOOTH_ADVERTISE` para
  Android 12+, manteniendo `BLUETOOTH` y `BLUETOOTH_ADMIN` con
  `maxSdkVersion=30` y la ubicación precisa en Android 6–11. No se declara
  `neverForLocation`, porque el escáner muestra beacons y anuncios BLE.

### Escáner BLE

- Escaneo de hasta 60 s con nombre, dirección, RSSI, tendencia, fabricante,
  servicios y si el dispositivo es conectable.
- Filtros por nombre, dirección y señal mínima; historial de dispositivos y
  avistamientos en Room, favoritos, borrado de no favoritos y limpieza de
  avistamientos de más de 30 días.
- Detalle del anuncio con datos de fabricante, servicios y anuncio en bruto
  cuando está disponible durante la sesión.
- Límite real: el RSSI depende de la orientación, el cuerpo, la funda y los
  obstáculos; la dirección MAC puede ser privada y rotar. No se puede probar el
  escaneo real sin hardware BLE.

### Detector de rastreadores

- Vigilancia por sesiones de **30 s de escaneo y 30 s de descanso**, con máximo
  de 60 min o parada manual, pantalla encendida y parada al pasar a segundo
  plano.
- Puntuación local de 0 a 9 basada en sesiones vistas, tiempo presente, RSSI
  estable y correlación entre la señal y el movimiento del móvil. Estados
  *observando*, *sospechoso* y *probable rastreador* sin inventar porcentajes.
- Pistas orientativas para iBeacon, Eddystone, Find My, Tile, Chipolo, SmartTag
  y fabricantes habituales de etiquetas.
- Aviso en pantalla y notificación local si hay permiso; botones **Es mío** y
  **Dejar de vigilar**. Los ignorados y las sesiones de vigilancia se guardan en
  `bt_ignored` y `bt_watch_sessions`.
- Límites: la puntuación es una heurística, no una prueba; muchas etiquetas
  cambian de MAC; el ahorro de energía y la ubicación apagada pueden ocultar
  anuncios; no funciona en segundo plano.

### Buscar dispositivo por señal

- Descubrimiento de 15 s con filtro por nombre o dirección, selección de un
  dispositivo detectado o de uno guardado en el historial.
- Búsqueda por dirección MAC con radar, barra, dBm, máximo/mínimo, tiempo y
  tendencia. La tendencia compara los últimos 5 s con los 5 s anteriores, con
  histéresis de 3 dB para entrar y 1 dB para volver a estable.
- Señal suavizada con mediana móvil de 3 muestras y EMA `0,7 × anterior +
  0,3 × mediana`; pitido cuya cadencia aumenta al acercarse, sonido y vibración
  opcionales.
- Se detiene al salir o pasar a segundo plano; si el dispositivo deja de
  anunciarse más de 10 s, avisa sin terminar la sesión. No guarda la última
  búsqueda. Límite: es una pista de cercanía, no una distancia exacta.

### Inspector GATT

- Selección de un dispositivo detectado o del histórico y conexión
  `connectGatt` con `TRANSPORT_LE`, MTU solicitado de 247 y descubrimiento de
  servicios al recibir el MTU, con respaldo de 2 s.
- Estados de conexión, descubrimiento, conectado y error; timeout de conexión y
  de descubrimiento de **15 s**; un solo `BluetoothGatt` abierto y cierre al
  salir, al pasar a segundo plano o ante cualquier fallo.
- **Error 133**: cierre, espera de 700 ms y **un único reintento automático**;
  si vuelve a fallar, se muestra un mensaje específico.
- Árbol con UUID completo, nombres estándar de servicios y características,
  propiedades y descriptores. Lecturas con hex, ASCII e interpretación de
  `0x2A00`, `0x2A19`, `0x2A24`, `0x2A25`, `0x2A26`, `0x2A27` y `0x2A29`.
- Notificaciones por CCCD `0x2902` (`0x0100` notificar, `0x0200` indicar),
  registro en vivo de hasta 500 entradas con hora, hex, ASCII, limpiar y
  copiar; escritura solo en características compatibles, con confirmación de
  riesgo y opción de respuesta o sin respuesta.
- Límites: depende del firmware y del stack Bluetooth del dispositivo; no se
  prueba el comportamiento real sin hardware; las escrituras pueden dejar el
  periférico en mal estado. Sin persistencia de sesiones en Room.

### Emulador de beacon

- **iBeacon** con manufacturer data de Apple `0x004C`, tipo `0x02`, longitud
  `0x15`, UUID de 16 bytes, major/minor de 0 a 65535 y TX power de calibración
  (por defecto −59 dBm).
- **Eddystone-UID** con servicio `0xFEAA`, trama `0x00`, namespace de 10 bytes,
  instance de 6 bytes y TX power; generación aleatoria de namespace e instance.
- **Eddystone-URL** con servicio `0xFEAA`, trama `0x10` y acortado básico de
  `http://`/`https://`, `www.` y sufijos habituales; URL ASCII y limitada al
  paquete.
- Anuncio con `BluetoothLeAdvertiser` en modo low latency, TX power alto y no
  conectable. Tamaños calculados con flags: iBeacon 30 bytes, Eddystone-UID 25
  bytes y Eddystone-URL 10 bytes más la URL codificada, con máximo BLE de 31
  bytes.
- Comprobación de `isMultipleAdvertisementSupported` y traducción de los
  `ADVERTISE_FAILED_*`; permisos con explicación y acceso a ajustes si se
  deniegan. Solo emite con la app abierta: parada en `onPause`, al salir y al
  destruir el ViewModel; pantalla encendida, contador y copia de valores.
- El formulario se guarda en DataStore para reaparecer, no en Room. Límites: no
  se puede probar el anuncio real sin un móvil con BLE; algunos adaptadores no
  admiten publicidad múltiple y los receptores pueden filtrar por MAC, formato
  o potencia.

### Base de datos

- **Room 11**: la migración **9 → 10** crea `bt_devices` y `bt_sightings` con
  índice por dirección y fecha; la **10 → 11** crea `bt_ignored` y
  `bt_watch_sessions` con índice por dirección.
- Sin migración destructiva: se conservan escaneos, tests, estabilidad,
  bufferbloat, etiquetas NFC, códigos y tablas anteriores.

### Build, CI y documentación

- `versionName` 1.4.0 y `versionCode` 9; agentes de usuario `AsvTools/1.4.0`.
- Release con R8 y `lintVitalRelease`; workflow `build-apk.yml` exige los cuatro
  secretos `SIGNING_*` en tags `v*`, verifica la firma con `apksigner` y adjunta
  `AsvTools-1.4.0.apk` al Release.
- README con la sección Bluetooth de las cinco herramientas, permisos, árbol de
  ficheros, tabla de versiones y esquema de Room 11.

## 1.3.0 — 2026-12-07

**Códigos y texto.** Esta versión añade el lector de QR y códigos de barras, el
generador de QR y la sección **Texto y datos**. `versionCode` pasa a **8** y
`versionName` a **1.3.0**; la base de datos Room sube a **9**.

### Sección Códigos

- Nuevo índice **Códigos** en el hub con el lector y el generador.
- **Lector de QR y códigos de barras** con CameraX y ZXing 3.5.3, sin ML Kit ni
  servicios de Google. Reconoce **13 formatos en total**: QR, Data Matrix,
  Aztec, PDF417, Code 39, Code 93, Code 128, Codabar, ITF, EAN-13, EAN-8, UPC-A
  y UPC-E (modo todos o solo QR).
- Vista previa con recuadro guía, linterna, permiso de cámara explicado antes
  de pedirlo y lectura desde una imagen de la galería. Al detectar, la cámara
  se congela, vibra brevemente y muestra la ficha del contenido.
- Guardado explícito en el historial, compartir, copiar y **exportar a CSV** los
  códigos escaneados.

### Generador de QR

- Ocho tipos: **texto, URL, WiFi, vCard, email, SMS, teléfono y ubicación**.
- WiFi con WPA/WPA2, WEP y red abierta, contraseña y aviso de red oculta.
- vCard con nombre, **puesto (`TITLE`)**, teléfono, email, empresa y sitio web
  (`URL`), reutilizando el mismo formato que el escritor NFC.
- Corrección de errores **L, M, Q y H** (M por defecto), PNG de **512, 1024 o
  2048 px** con margen de 4 módulos y vista previa en vivo con aviso de
  capacidad.
- Guardado en `Pictures/AsvTools` con MediaStore (en Android 9 y anteriores con
  `WRITE_EXTERNAL_STORAGE`), compartir con FileProvider, copiar el contenido y
  nombres como `qr-wifi-casa-20261207_183000.png`.
- Cada guardado o envío se registra en `qr_generated` y puede reabrirse,
  compartirse o borrarse desde el historial.

### Historial de códigos

- Pestañas **Escaneados** y **Generados**.
- Los escaneados se pueden ver, compartir, borrar y exportar a CSV; los
  generados se pueden reabrir en el formulario, compartir y borrar.
- La reapertura de un contacto recupera también su puesto y su sitio web.

### Texto y datos

- Ocho utilidades locales, sin permisos ni servicios externos:
  - **Base64 y URL**: estándar y URL-safe con o sin relleno; componentes y query;
    intercambio de entrada y salida.
  - **Hashes y HMAC**: MD5, SHA-1, SHA-256 y SHA-512 sobre UTF-8 en hex minúscula
    o Base64, más HMAC-SHA256 con clave opcional.
  - **JWT**: cabecera y payload en JSON indentado, `exp`/`iat`/`nbf` legibles y
    aviso de caducidad; **no verifica la firma**.
  - **JSON**: formateo con sangría 2/4, minificado y validación con línea,
    columna y posición del error.
  - **Contraseñas**: longitud 8–64, juegos de caracteres, exclusión de `0O1lI`,
    frases de palabras, entropía en bits y fortaleza con `SecureRandom`.
  - **UUID**: v4, uno o varios, con copia conjunta.
  - **Lorem ipsum**: párrafos, frases o palabras, cantidad e inicio clásico.
  - **Contador de texto**: caracteres con y sin espacios, palabras, líneas y
    tiempo de lectura.
- Todas las pantallas permiten copiar el resultado.

### Base de datos

- **Room 9**: la migración **7 → 8** crea `qr_scans` y la **8 → 9** crea
  `qr_generated`. Se mantienen las migraciones 5 → 6 (`nfc_tags`) y 6 → 7
  (`origin`), todas declaradas a mano y registradas en `DatabaseModule`.
- Sin `fallbackToDestructiveMigration`: escaneos, tests, estabilidad,
  bufferbloat, etiquetas y códigos anteriores se conservan.

### Build, CI y documentación

- `versionName` 1.3.0 y `versionCode` 8; agentes de usuario `AsvTools/1.3.0`.
- Release con R8; el lector sustituye ML Kit por ZXing y reduce el APK de forma
  notable respecto a la 1.2.0.
- README con las secciones **Códigos** y **Texto y datos**, los permisos de
  cámara y almacenamiento, la tabla de versiones, el árbol de paquetes y el
  esquema de Room 9.

## 1.2.0 — 2026-12-06

Esta versión añade las **Herramientas NFC** con lector, escritor y emulador de
etiquetas. `versionCode` pasa a **7** y `versionName` a **1.2.0**.

### Sección NFC

- Nuevo índice **NFC** en el hub con las tres herramientas y su estado.
- Permisos `NFC` y `uses-feature` de NFC opcional: el resto de la app sigue
  funcionando en móviles sin NFC.

### Lector de etiquetas

- Interpreta URI, texto (UTF-8/UTF-16 con idioma), Smart Poster, WiFi en formato
  WSC y en el formato propio de AsvTools, vCard y MIME genérico; lo desconocido
  se muestra con su TNF, tipo y tamaño.
- `enableReaderMode` con NFC-A/B/F/V, desactivado al salir de la pantalla.
- Guardado explícito en el historial, compartir, copiar y exportar a CSV.

### Escritor de etiquetas

- Contenidos: URL (normaliza el esquema a `https://`), WiFi WSC (WPA, WPA2, WPA3
  y abierta, con aviso de red oculta), vCard, texto plano y «Abrir AsvTools»
  mediante `asvtools://open`.
- Previsualización exacta construyendo el NDEF y parseándolo con el parser del
  lector, con tipo, tamaño y resumen.
- Confirmación previa con el contenido y aviso de sobrescritura; nunca escribe
  sin pulsar el botón y acercar la etiqueta.
- Escritura con `Ndef` (conexión, comprobación de `maxSize`, escritura y cierre
  en `finally`) y `NdefFormatable` cuando no hay NDEF; errores claros si no cabe
  o está bloqueada, con timeout y reintento manual.
- Bloqueo opcional como solo lectura, apagado por defecto y con doble
  confirmación irreversible.
- `enableForegroundDispatch` propio durante la espera, sin convivir con el
  reader mode.

### Emulador de etiqueta Type 4

- El móvil se comporta como una etiqueta **NFC Forum Type 4** con el NDEF
  elegido, mediante `HostApduService` y el AID `D2760000850101` en el grupo
  `other`.
- CC versión 2.0, MLe `003B`, MLc `0034` y escritura cerrada: se anuncia como
  solo lectura. READ BINARY con offset y longitud; el resto de comandos se
  rechazan y no se implementa escritura.
- SELECT del AID con solo `9000`, sin FCI, por compatibilidad con iOS.
- Hasta 1022 bytes de NDEF; solo con la app abierta, pantalla encendida, móvil
  desbloqueado y NFC activo. La pantalla muestra los SELECT recibidos.
- El último contenido emulado se guarda en DataStore y reaparece seleccionado.

### Historial y base de datos

- `nfc_tags.origin` distingue **leída** de **escrita** en el historial, el
  detalle y el CSV (`origen`).
- **Room 7**: la migración 5 → 6 crea `nfc_tags` y la 6 → 7 añade `origin` con
  valor por defecto `READ`. Sin migración destructiva; los historiales
  anteriores se conservan.

### Build, CI y documentación

- `versionName` 1.2.0 y `versionCode` 7; agentes de usuario de velocidad
  `AsvTools/1.2.0`.
- El workflow toma el nombre del APK del `versionName`
  (`AsvTools-1.2.0.apk`) y los tags `v*` exigen los cuatro secretos `SIGNING_*`.
- README con la sección NFC, sus límites reales y el esquema de Room 7.

## 1.1.0 — 2026-12-05

Esta versión añade las **Herramientas de Red** y cierra el tráfico en claro de
la app. `versionCode` pasa a **6** y `versionName` a **1.1.0**.

### Herramientas de Red (nuevo índice)

- Nuevo módulo **Herramientas de Red** en el hub, con acceso a las cinco
  herramientas y a sus últimos resultados.
- Navegación tipada para el índice y para cada herramienta.

### Escáner de puertos

- Analiza un host IPv4 o un nombre y comprueba los puertos TCP habituales.
- Muestra puertos abiertos, tiempos y progreso, con cancelación.
- Historico de análisis y exportación a CSV.
- Solo conexiones TCP normales: sin root, sin sockets raw y sin explotar
  servicios.

### mDNS/SSDP

- Descubre servicios y dispositivos anunciados en la red local con
  multidifusión (`CHANGE_WIFI_MULTICAST_STATE`).
- Lista nombre, host y dirección de cada servicio encontrado.
- Sin conexiones a los servicios ni cambios en los dispositivos.

### Monitor de estabilidad

- Servicio en primer plano con notificación (`FOREGROUND_SERVICE` y
  `FOREGROUND_SERVICE_SPECIAL_USE`).
- Registra latencia TCP, pérdida y jitter, y muestra el historial con
  exportación a CSV.
- Se puede detener desde la app o desde la notificación.

### Bufferbloat

- Mide la latencia base y la latencia bajo carga de descarga y subida.
- Calcula una nota **A–F** y muestra las tres fases, el historial y la
  exportación a CSV.
- Compara pruebas anteriores con flechas y color.

### Comprobador de DNS

- Comprueba el DNS del sistema, resolutores públicos por UDP/53 y DNS sobre
  HTTPS (DoH).
- Compara respuestas y avisa de posibles secuestros de DNS sin afirmarlo con
  certeza.
- Permite compartir el resultado como texto; no guarda las consultas.

### Seguridad de red

- **Retirado** `android:usesCleartextTraffic="true"` del manifiesto.
- Los servidores incluidos usan solo HTTPS; los personalizados de Ajustes deben
  ser HTTPS.
- Sin `networkSecurityConfig`: no se permiten dominios HTTP concretos ni
  excepciones globales.
- Los agentes de usuario de velocidad pasan a `AsvTools/1.1.0`.

### Base de datos

- **Room 5**: nuevas tablas `stability_sessions`, `stability_samples` y
  `bufferbloat_results`.
- Migraciones 2 → 3, 3 → 4 y 4 → 5 declaradas a mano; sin migración
  destructiva.
- Los historiales anteriores se conservan.

### Build, CI y documentación

- Workflow `build-apk.yml`: compila debug y release, decodifica el keystore
  desde `SIGNING_KEY_BASE64`, firma la release, la verifica con
  `apksigner verify` y la adjunta al Release como
  `AsvTools-1.1.0.apk`.
- Los tags `v*` **exigen** los secretos de firma; si faltan, el workflow falla
  y no publica una APK sin firmar.
- En `main` sin secretos se sube el release sin firmar como artifact y el
  workflow sigue en verde.
- README actualizado con las Herramientas de Red, los permisos, la versión 5 de
  Room, la firma y la tabla de versiones.
- Emulación NFC planificada para **1.2.0**; no se incluye en esta versión.

## 1.0.0 — 2026

Primera versión completa de AsvTools.

### Hub

- Cada tarjeta muestra su estado real: último escaneo (hora y dispositivos),
  último test de velocidad (descarga y subida) y red actual (SSID y señal).
- Estado vacío («Sin datos todavía») y versión de la app en un pie discreto.

### Analizador de red

- Escaneo real de la red local, progreso, cancelación y guardado en Room.
- Historial, detalle y comparación entre escaneos.
- **Exportar el historial a CSV** y compartirlo con `FileProvider`.

### Test de velocidad

- Latencia TCP, descarga y subida con velocímetro, fases y resultado.
- Servidores configurables y aviso de consumo de datos.
- Historial con comparación y **exportación a CSV**.

### WiFi

- Ficha de la red conectada: SSID, BSSID, IP, máscara, gateway, DNS, DHCP,
  enlace, frecuencia, canal, banda, ancho, seguridad, estándar y señal.
- Redes cercanas con filtros, agrupación mesh, congestión por canal y detalle.
- Cuenta atrás cuando Android limita los escaneos.

### Acabado

- Splash con `core-splashscreen` (color semilla e icono, sin pantalla blanca).
- Tema claro/oscuro, textos del sistema al 130 %, iconos con descripción y
  objetivos táctiles de 48 dp.
- Release con R8 y `isShrinkResources`, reglas para Room, Hilt y rutas
  `@Serializable`.
- README completo (herramientas, límites, permisos, compilación y aviso legal).
