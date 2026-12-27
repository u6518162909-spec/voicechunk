# Voice Chunk (Fabric, Minecraft Java 1.21.1)

## Byg modet
1. Installer Java 21 (JDK).
2. Hent Fabrics skabelon "fabric-example-mod" (branch til 1.21) fra GitHub. Den indeholder `gradlew`.
3. Slet skabelonens `src`-mappe, og kopiér alle filer herfra ind over den.
4. Kør `gradlew build` (Windows) eller `./gradlew build` (Mac/Linux).
5. Modet ligger i `build/libs/voicechunk-1.0.0.jar`.

## Installer (Lunar Client)
1. Vælg Fabric og Minecraft 1.21.1.
2. Tilføj `voicechunk-1.0.0.jar` under profilens fane Mods.
3. Første gang henter modet selv sprogmodellen (ca. 470 MB). Følg status over hotbaren.

## Brug
Tryk **K** for indstillinger. Stå på en blok, og sig dens navn, f.eks. "sten" eller "jord".
Virker i singleplayer (og for værten i en LAN-verden). Test i en kopi af din verden:
blokkene kommer ikke tilbage.
