# Inventory Sensitivity (Fabric, Minecraft 1.21.11)

Scales your cursor speed while the inventory is open.

Build: install JDK 21 + Gradle 9.2+, then run `gradle build`. Jar is in build/libs/ (use the one WITHOUT -sources).
Or push this folder to a GitHub repo; the included Actions workflow builds it and uploads the jar.

Lunar Client: version selector -> 1.21.11 -> Fabric add-on -> gear icon -> drag the jar in.

Commands (in chat):
  /invsens              show current value
  /invsens 0.5          half speed (1 = normal, 2 = double; range 0.05-5)
  /invsens containers true   also apply to chests, furnaces, etc.
Config: config/inventory-sensitivity.json
