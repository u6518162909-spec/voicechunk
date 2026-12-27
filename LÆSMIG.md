# Voice Chunk (Fabric, Minecraft Java 1.21.1)

## Byg modet
1. Installer Java 21 (JDK).
2. Hent Fabrics skabelon "fabric-example-mod" (branch til 1.21) fra GitHub. Den indeholder `gradlew`.
3. Slet skabelonens `src`-mappe, og kopiér alle filer herfra ind over den.
4. Kør `gradlew build` (Windows) eller `./gradlew build` (Mac/Linux).
5. Modet ligger i `build/libs/voicechunk-1.0.0.jar`.

## Installer
1. Installer Fabric Loader til 1.21.1.
2. Læg modet og Fabric API i `.minecraft/mods`.
3. Hent `ggml-small.bin` (bedst til dansk) eller `ggml-base.bin` (hurtigere) fra
   `huggingface.co/ggerganov/whisper.cpp`, og læg den i `.minecraft/config/voicechunk/`.

## Brug
Tryk **K** for indstillinger. Stå på en blok, og sig dens navn, f.eks. "sten" eller "jord".
Virker i singleplayer (og for værten i en LAN-verden). Test i en kopi af din verden:
blokkene kommer ikke tilbage.
