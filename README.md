# Septuaginta Interlineal (LXX + NT) — Android

Aplicación nativa para Android escrita en Kotlin y Jetpack Compose (Material Design 3) para el estudio interlineal griego–español de la Septuaginta (59 libros AT LXX) y el Nuevo Testamento griego (27 libros NT).

## Características principales

- **Lector Interlineal (`Interlineal`)**:
  - **Tanda 1: Génesis 1:1–5**: análisis completo con aparato crítico Wevers, notas de sintaxis griega, rasgos propios de la LXX, paralelo hebreo (Texto Masorético) y síntesis textual.
  - **Corpus completo (86 libros)**: navegación por testamento, libro, capítulo y versículo con glosas, transliteración, morfología CCAT/TAGNT y desglose estructural para principiantes.
  - **Inspector filológico**: panel de detalle (hoja inferior en móvil, barra lateral persistente en pantallas amplias) con lema reconstruido, control de neutralidad léxica, guía pedagógica, léxicos STEPBible TBESG y TFLSJ (carga perezosa por fragmentos), otros usos en el libro y variantes de manuscritos.
- **Aprender griego (`Aprender`)**: curso interactivo en 6 módulos (alfabeto y signos politónicos, composición de palabras, los 5 casos y el artículo, sistema verbal y decodificador de códigos CCAT/TAGNT, sintaxis bíblica y práctica guiada con puntuación).
- **Vista de manuscrito (`Manuscrito`)**: carga de facsímil local mediante Android Photo Picker sin permisos adicionales, enlace interactivo de palabras sobre la imagen y esquema diplomático uncial interactivo con *scriptio continua* y *nomina sacra*.
- **Búsqueda (`Buscar`)**: concordancia global sobre 16.056 lemas de los 86 libros y búsqueda profunda por lema, forma o código morfológico dentro de cualquier libro.
- **Verificación y datos (`Datos`)**: exportación y copia del JSON estructurado de Tanda 1, lista de discrepancias con CCAT, muestreador aleatorio de 20 versículos y visor de archivos `.mlxx` locales con conversión de Beta Code a Unicode politónico.
