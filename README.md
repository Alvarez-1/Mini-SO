# Mini-SO

Interprete de comandos interactivo (shell) desarrollado en Java para Windows 11 como proyecto academico de Sistemas Operativos en `com.uniamazonia.miniso`. Permite navegar por el sistema de archivos, validar sintaxis y seguridad de instrucciones, ejecutar procesos externos reales con tuberias y redirecciones, gestionar trabajos en segundo plano, buscar texto de forma concurrente y consultar metricas de memoria del sistema operativo en tiempo real.

## Proposito del Proyecto

Mini-SO demuestra la implementacion modular y orientada a objetos de los componentes fundamentales de un interprete de comandos:

- Analisis lexico y sintactico mediante maquina de estados sin division simple de cadenas.
- Validacion preventiva contra inyeccion y encadenamientos de comandos no autorizados.
- Gestion de subprocesos del sistema operativo con `ProcessBuilder`, tuberias encadenadas y redireccion de flujos evitando interbloqueos por llenado de buferes.
- Concurrencia controlada mediante `ExecutorService` y exclusion mutua explicita con `ReentrantLock`.
- Monitoreo de memoria fisica, virtual y de la JVM mediante la libreria OSHI.

## Arquitectura por Paquetes

El codigo fuente se ubica en `src/main/java/com/uniamazonia/miniso/` y se organiza en los siguientes paquetes:

| Paquete | Responsabilidad | Clases Principales |
| :--- | :--- | :--- |
| `com.uniamazonia.miniso` | Punto de entrada y registro del gancho de cierre (`ShutdownHook`). | `Principal` |
| `com.uniamazonia.miniso.nucleo` | Estado de la sesion, directorio de trabajo, registro de trabajos y bucle interactivo. | `ContextoShell`, `MotorShell` |
| `com.uniamazonia.miniso.analizador` | Tokenizador por maquina de estados, modelos de comando y excepcion de sintaxis. | `AnalizadorComandos`, `NodoComando`, `TuberiaComandos`, `ExcepcionSintaxis` |
| `com.uniamazonia.miniso.seguridad` | Reglas de validacion sintactica y restricciones de caracteres y operadores en Windows. | `ValidadorSeguridad` |
| `com.uniamazonia.miniso.procesos` | Lanzamiento de procesos, conexion de tuberias, codificacion de consola y PCB. | `GestorProcesos`, `BloqueControlProceso`, `ConsumidorFlujo` |
| `com.uniamazonia.miniso.internos` | Interfaz comun, registro central e implementacion de comandos internos. | `ComandoInterno`, `RegistroComandos`, `ComandoNavegacion`, `ComandoTrabajos`, `ComandoMatar`, `ComandoBuscarTexto`, `ComandoEstadoMemoria` |

## Requisitos

- Sistema Operativo: Windows 11.
- Java Development Kit (JDK): Version 21 o superior.
- Apache Maven: Version 3.8 o superior.
- Dependencias gestionadas por Maven en `pom.xml`:
  - `com.github.oshi:oshi-core` (6.6.5)
  - `org.slf4j:slf4j-nop` (2.0.16)

## Compilacion y Ejecucion

### Desde IntelliJ IDEA

1. Abrir el directorio del proyecto (`mini-so`) en IntelliJ IDEA.
2. Cargar el proyecto como proyecto Maven para descargar las dependencias declaradas en `pom.xml`.
3. Ejecutar el metodo `main` de la clase `com.uniamazonia.miniso.Principal`.

### Desde Linea de Comandos con Maven

Compilar el proyecto:

```powershell
mvn clean compile
```

Ejecutar la aplicacion tras compilar:

```powershell
mvn exec:java -Dexec.mainClass="com.uniamazonia.miniso.Principal"
```

## Comandos Soportados

### Comandos Internos

| Comando | Sintaxis | Descripcion | Ejemplo |
| :--- | :--- | :--- | :--- |
| `pwd` | `pwd` | Muestra la ruta del directorio de trabajo actual. | `pwd` |
| `cd` | `cd [ruta]` | Cambia el directorio actual. Soporta rutas relativas, absolutas, `..` y `~`. | `cd ..` o `cd ~` |
| `clear` | `clear` | Limpia el contenido visible de la consola. | `clear` |
| `help` | `help` | Lista todos los comandos internos disponibles y su descripcion. | `help` |
| `exit` | `exit` | Finaliza la ejecucion de la shell. | `exit` |
| `jobs` | `jobs` | Lista los procesos lanzados en segundo plano con PID, estado y comando. | `jobs` |
| `kill` | `kill [-f] <pid>` | Termina un proceso activo y sus descendientes por PID (`-f` fuerza el cierre). | `kill -f 12345` |
| `buscar_texto` | `buscar_texto <patron> [ruta]` | Busca un patron de forma concurrente en archivos de texto usando hilos y `ReentrantLock`. | `buscar_texto MotorShell src` |
| `mem_status` | `mem_status` | Muestra metricas en tiempo real de memoria fisica, virtual/swap y heap de la JVM. | `mem_status` |

### Ejecucion Externa, Tuberias, Redirecciones y Segundo Plano

| Caracteristica | Operador | Descripcion | Ejemplo |
| :--- | :--- | :--- | :--- |
| Comandos nativos de Windows | N/A | Envuelve de forma segura intrinsecos (`dir`, `echo`, `type`, `copy`, `move`, `del`, `mkdir`, `rmdir`, `ver`, `vol`, `date`, `time`) con `cmd.exe /c` y salida en `CP850`. | `dir` o `time /t` |
| Ejecutables del sistema | N/A | Lanza programas disponibles en el `PATH` o rutas locales dentro del directorio actual. | `ping -n 2 127.0.0.1` |
| Tuberias encadenadas | `\|` | Conecta la salida estandar de un proceso con la entrada estandar del siguiente. | `dir \| findstr pom` |
| Redireccion de entrada | `<` | Toma la entrada estandar desde un archivo existente. | `findstr java < lista.txt` |
| Redireccion de salida | `>` | Escribe o sobrescribe la salida estandar en un archivo. | `dir > contenido.txt` |
| Anexado de salida | `>>` | Anexa la salida estandar al final de un archivo existente o nuevo. | `echo linea >> registro.txt` |
| Segundo plano | `&` | Ejecuta la instruccion sin bloquear el prompt y la registra para `jobs`. Debe ir al final de la linea. | `ping -n 10 127.0.0.1 &` |

### Restricciones de Seguridad

Por diseno, el analizador rechaza operadores de encadenamiento arbitrario o sustitucion fuera de comillas (`;`, `&&`, `||`, `` ` `` y `$()`), exige que `&` aparezca unicamente al final de la instruccion y valida que los nombres de archivo de redireccion no contengan caracteres invalidos en Windows.
