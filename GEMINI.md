# Reglas Estrictas del Proyecto Mini-SO

1. **Idioma:** Todo el código fuente (paquetes, clases, interfaces, métodos, variables, constantes y mensajes de consola) debe estar estrictamente en español.
2. **Estilo y Limpieza:**
    - Código modular, orientado a objetos y sin código espagueti.
    - CERO emojis en el código, logs o mensajes de consola.
    - Sin comentarios innecesarios ni bloques de Javadoc redundantes; el código debe ser autoexplicativo y limpio.
    - Manejar todas las excepciones de forma controlada; nunca permitir que la aplicación se cierre abruptamente por errores de entrada o permisos.
3. **Entorno:** Windows 11, Java (Maven), librería OSHI (`com.github.oshi:oshi-core`).
4. **Control de Avance:**
    - Ejecutar únicamente la fase solicitada por el usuario. No adelantar clases de fases futuras.
    - Estado actual: FASE 4 (Concurrencia sincronizada con buscar_texto y diagnostico de memoria con mem_status).