# Biblia Interlineal (LXX + NT) — Android

Aplicación nativa para Android escrita en Kotlin y Jetpack Compose (Material Design 3) para el estudio interlineal griego–español y la enseñanza sistemática del griego koiné sobre el canon bíblico de **66 libros**: **39 libros del Antiguo Testamento (Septuaginta LXX)** y **27 libros del Nuevo Testamento griego**.

## Características principales

- **Lector Interlineal (`Interlineal`)**:
  - **Tanda 1: Génesis 1:1–5**: análisis completo con aparato crítico Wevers, notas de sintaxis griega, rasgos propios de la LXX, paralelo hebreo (Texto Masorético) y síntesis textual.
  - **Corpus completo (66 libros canónicos: 39 AT LXX + 27 NT)**: navegación por libro, capítulo y versículo con glosas en español, transliteración, morfología CCAT/TAGNT, etiquetas de guía y filtro de ediciones NT (NA28 / Textus Receptus / TAGNT completo).
  - **Analizador de estructura oracional**: identifica en contexto verbos, sujetos en nominativo, objetos, preposiciones, construcciones anartras, partículas pospositivas y anotaciones sintácticas de MACULA Greek (SBLGNT) cuando están disponibles.
  - **Biblioteca de Gramática y Curso Progresivo (integrados en el lector)**: 40 temas de gramática griega koiné y curso progresivo en 6 módulos (alfabeto y signos politónicos, composición de palabras, casos y artículo, sistema verbal y códigos CCAT/TAGNT, sintaxis bíblica y práctica guiada con ejercicios razonados), accesibles desde el lector o desde cada palabra.
  - **Inspector filológico**: panel de detalle (hoja inferior en móvil, barra lateral en pantallas amplias) dividido en información léxica (Strong OpenScriptures, STEPBible TBESG y TFLSJ, concordancia en los 66 libros), morfología detallada (incluyendo STEPBible TEGMC), sintaxis contextual diferenciada de los datos fuente y explicación pedagógica.
- **Memoria de traducción y glosario terminológico**: persistencia local en SQLite de traducciones EN→ES con control de versión, hash del texto original, estado de revisión, corrección manual e historial de revisiones.
- **Vista de manuscrito (`Manuscrito`)**: carga de facsímil local mediante Android Photo Picker sin permisos adicionales, enlace interactivo de palabras sobre la imagen y esquema diplomático uncial interactivo.
- **Búsqueda (`Buscar`)**: concordancia global sobre 13.042 lemas de los 66 libros, búsqueda por lema/forma/código morfológico en cualquier libro y consulta al diccionario Strong integrado.
- **Notas de estudio (`Notas`)**: notas personales vinculadas a versículos con etiquetas, búsqueda y sincronización segura en Firebase Firestore tras iniciar sesión con Google.
- **Verificación y datos (`Datos`)**: exportación del JSON de Tanda 1, discrepancias documentadas con CCAT, muestreador aleatorio de 20 versículos, lector de archivos `.mlxx` locales y atribución de fuentes lingüísticas.
