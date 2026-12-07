# Wordcraft (Minecraft Java 26.3, Fabric, solo cliente)

Aprende vocabulario en inglés mientras juegas, sin cambiar el Minecraft vanilla.

## Qué hace
- **Verbos irregulares según tus acciones** (barra de acción, discreto): romper un bloque → break–broke–broken, comer → eat–ate–eaten, nadar, dormir, caer, correr, volar con elytra, montar, disparar, recibir daño, arder, construir, golpear, cavar, encontrar minerales...
- **Palabras raras según el entorno**: lluvia (petrichor), tormenta, noche, atardecer, amanecer, cuevas, profundidad, altura, bajo el agua, fuego, poca vida, Nether y End.
- **4 niveles** (Aprendiz → Explorador → Lexicógrafo → Erudito, este último con palabras rarísimas): al subir, salen palabras y verbos más raros.
- **Diccionario** con lo que has visto (pasa el ratón por una entrada para ver el ejemplo) y **retos** con opciones clicables.

## Comandos (también /wc)
/wordcraft quiz · dictionary [pág] · last · status · on|off · interval <seg>

Si hacer clic en una opción del reto no responde, escribe `/wordcraft answer 1` (o 2, 3).

## Compilar
Requisitos: Java 25. Ejecuta `gradle wrapper` una vez (Gradle 9.6) y luego `./gradlew build`.
El JAR queda en build/libs/ (usa el que NO termina en -sources). Cópialo a la carpeta mods junto a Fabric API 26.3.

Si Gradle falla por el plugin o las versiones, genera un proyecto vacío en fabricmc.net/develop/template
para 26.3 y copia dentro la carpeta src/ de este proyecto (cambia el id del mod a "wordcraft" en fabric.mod.json).

## Personalizar
Todo el vocabulario está en src/main/resources/wordcraft/vocab.json: añade o cambia verbos y palabras sin tocar código.
El progreso se guarda en config/wordcraft.json.

## Compilar sin instalar nada (GitHub Actions)
1. Sube todo el contenido de esta carpeta a un repositorio nuevo de GitHub (incluida la carpeta .github).
2. Abre la pestaña Actions, espera a que termine "Compilar Wordcraft" (unos minutos).
3. Entra a esa ejecución y descarga el artefacto "wordcraft-mod": dentro está el .jar.
4. Copia el .jar y Fabric API a la carpeta mods.
