# Double Ender Chest (Fabric, Minecraft 1.21.11)

Ender chests open with 54 slots. Slots 0-26 are the normal vanilla ender chest, slots 27-53 are extra.
Server-side: players join with a normal launcher, no mod needed on their side.

## Get the jar (no setup, free)
1. Make a free GitHub account, create a new repo, upload everything in this folder (including the .github folder).
2. Open the repo's "Actions" tab -> "Build mod jar" -> wait ~3-5 minutes.
3. Open the finished run, download the "DoubleEnder-jar" artifact, unzip it.
4. The jar is `doubleender-0.1.0.jar`.

## Or build locally
Install JDK 21 and Gradle 9.2.1, then in this folder run: `gradle build`
Jar: build/libs/doubleender-0.1.0.jar

## Install on your server
Fabric server for 1.21.11 + Fabric API (same version) + this jar, all in the server's `mods/` folder.
