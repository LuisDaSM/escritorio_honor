# Escritorio

Un launcher para tablets Android con experiencia de escritorio: dock, ventanas, widgets, carpetas y varias páginas. Pensado para usarse con teclado y mouse.

## Por qué existe

Mi Honor Pad 10 tiene el mismo procesador y la misma versión de MagicOS que otros modelos que sí incluyen el modo PC, pero en ella la función está desactivada por software. Después de intentar activarla por ADB sin éxito (sin root no encontré forma), decidí crear mi propio escritorio para trabajar con ventanas en la universidad.

Escritorio **no desbloquea ni modifica** el modo PC del fabricante. Es una app normal que usa las ventanas libres de Android.

## Funciones

- **Ventanas:** las apps se abren centradas con un tamaño según su tipo (compacta, vertical, mediana o amplia). Se puede cambiar para cada app, o abrir en pantalla completa.
- **Dock:** botón de apps, apps fijadas y hasta tres recientes. Se reordena arrastrando y se pueden mover iconos entre el dock y el escritorio.
- **Cajón de apps:** compacto, con buscador de apps. Con el permiso de superposición queda por encima de las ventanas abiertas.
- **Escritorio en cuadrícula:** los iconos se acomodan en casillas fijas. Soltar uno sobre el centro de otro crea una carpeta.
- **Páginas:** varias pantallas con sus propios iconos y widgets.
- **Widgets:** admite widgets del sistema e incluye reloj, calendario y reproductor de música propios.
- **Apariencia:** los colores se toman del fondo de pantalla cuando el sistema los proporciona, o se eligen a mano. Tiñe los iconos de las apps que incluyen versión temática.
- **Teclado y mouse:** atajos y menús con clic derecho.

## Cómo se usa

| Acción | Cómo |
|---|---|
| Abrir el cajón de apps | Botón azul o de color a la izquierda del dock |
| Opciones de una app, carpeta o widget | Mantener presionado o clic derecho |
| Opciones del escritorio | Mantener presionado o clic derecho en el fondo |
| Mover un icono del dock | Arrastrar |
| Mover un icono o widget del escritorio | Mantener presionado y arrastrar |
| Cambiar de página | Deslizar sobre el fondo o tocar el número |
| Enviar algo a otra página | Arrastrarlo hasta el número de la página |

### Atajos (con el escritorio enfocado)

| Atajo | Acción |
|---|---|
| `Ctrl` + `H` | Mostrar u ocultar el dock |
| `Ctrl` + `W` | Menú de widgets |
| `Ctrl` + `←` / `→` | Página anterior o siguiente |
| `Ctrl` + `1`…`9` | Ir a una página |

## Instalación

1. Descarga el APK desde la sección **Releases**.
2. Ábrelo en la tablet y permite instalar desde esa fuente.
3. Abre Escritorio y, si quieres usarlo como pantalla de inicio, elígelo en **Ajustes > Apps predeterminadas > Aplicación de inicio**.

Para volver al launcher original basta con elegirlo de nuevo en ese mismo ajuste.

## Permisos

La app no pide permiso de internet.

| Permiso | Para qué | ¿Obligatorio? |
|---|---|---|
| Mostrar sobre otras apps | Que el cajón y los menús no queden detrás de las ventanas | No |
| Acceso a notificaciones | Mostrar canción y carátula en el reproductor | No |

## Compatibilidad y límites

- Requiere Android 8.0 o superior. Probado también en un Samsung Galaxy A56 (Por lo que puede funcionar en modelos de Galaxy Tab sin funcion de escritorio nativa).
- Desarrollado para una Honor Pad 10 (MagicOS 10, Android 16). No lo he probado en otros equipos.
- Las ventanas libres dependen del fabricante. En algunos equipos hay que activarlas en las opciones de desarrollador, y en otros no están disponibles.
- Para abrir en ventana se usa una clave interna de Android (`android.activity.windowingMode`) que podría dejar de funcionar en versiones futuras.
- Los botones y la barra de cada ventana los dibuja el sistema; la app no puede cambiarlos.
- Se implementó compatibilidad con widgets pero estos pueden no funcionar del todo bien.

## Compilar

No usa Gradle ni bibliotecas externas: solo Java y las herramientas de Android. En Ubuntu:

```bash
sudo apt install default-jdk aapt apksigner zipalign dalvik-exchange android-sdk-platform-23
bash compilar.sh
```

El APK queda en `build/Escritorio.apk`. La primera vez se crea una clave de firma en `../clave.jks`, fuera del repositorio. Puedes usar otra con las variables `CLAVE` y `CLAVE_PASS`.

Se compila contra la API 23; las funciones más nuevas se llaman por reflexión.

## Estructura

```
AndroidManifest.xml
compilar.sh
res/                 estilo transparente e icono
src/cr/luis/escritorio/
```

| Archivo | Contenido |
|---|---|
| `Main.java` | Escritorio, dock, cajón, páginas, carpetas y widgets |
| `Lanzador.java` | Lista de apps y apertura en ventanas |
| `Tamano.java` | Tamaño de ventana según el tipo de app |
| `Item.java` | Elementos que se pueden arrastrar |
| `Cristal.java` | Menús y diálogos |
| `ClicDerecho.java` | Menús con el botón secundario del mouse |
| `Tema.java`, `Paleta.java` | Colores a partir del fondo |
| `Iconos.java` | Iconos temáticos |
| `Widget.java` | Reloj y calendario |
| `Musica.java` | Reproductor de música |
| `Escucha.java` | Servicio para leer la sesión de música |
| `Glifo.java`, `BotonApps.java` | Iconos dibujados por la app |
