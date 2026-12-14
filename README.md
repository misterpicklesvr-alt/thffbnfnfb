# CustomAbilities (Paper 1.21.11)

A Paper plugin that gives each player one random power, with a rolling reveal animation the first time they join.

## Controls

- **F (swap hands):** Ability 1 — offensive/damage ability.
- **Sneak + F:** Ability 2 — movement or healing ability.
- `/abilities`: Show your power and its controls.
- `/abilities reroll`: Roll a new power (OP by default).

The plugin cancels the normal hand-swap action while a player has a power, because F is used as the ability key.

## The 10 powers

| Power | Passive | F — damage | Sneak + F — movement/healing |
|---|---|---|---|
| Ember | Fire Resistance | Flame Burst | Blazing Dash |
| Frost | Slow Falling | Glacial Nova | Frost Mend |
| Storm | Speed | Thunderclap | Wind Surge |
| Earth | Resistance | Seismic Slam | Stonebound Leap |
| Shadow | Night Vision | Umbral Burst | Shadowstep |
| Ocean | Water Breathing | Tidal Wave | Restorative Current |
| Nature | Regeneration | Thorn Ring | Nature's Grace |
| Void | Jump Boost | Void Pulse | Rift Step |
| Light | Absorption | Solar Flare | Radiant Renewal |
| Arcane | Haste | Arcane Bolt | Arcane Shift |

Each power has separate cooldowns. Cooldowns are shown in the action bar. Powers are saved by UUID in `plugins/CustomAbilities/config.yml`.

## Build the JAR locally

Requirements: **JDK 21** and **Maven**.

```bash
mvn clean package
```

The plugin JAR will be at:

```text
target/CustomAbilities.jar
```

Copy that JAR into your Paper server's `plugins` folder, then restart the server.

## Build the JAR on GitHub

1. Create a new GitHub repository.
2. Upload the contents of this project (keep the `.github/workflows/build.yml` file).
3. Push the files to the `main` branch.
4. Open the repository's **Actions** tab. The workflow automatically compiles the plugin.
5. Open the successful **Build CustomAbilities** run and download the `CustomAbilities` artifact. It contains `CustomAbilities.jar`.

You can also run it manually from **Actions → Build CustomAbilities → Run workflow**.

## Notes

- Target server: Paper 1.21.11; Java 21.
- This is a source project ZIP, not a precompiled JAR. GitHub Actions or `mvn clean package` builds the JAR.
- Abilities use Bukkit/Paper API only; no extra runtime dependencies are required.
- The F key is implemented with `PlayerSwapHandItemsEvent`, which is the server event fired by the Minecraft swap-hands key.
