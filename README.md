# MinepreggoTools

Helper tools for the **Minepreggo** Minecraft mod. It is a multi-module Gradle project with two independent applications. Each one has a graphical interface (JavaFX, Windows) and a command line (any system with Java).

## Subprojects

| Module | What it does | Generated jar |
|---|---|---|
| [`McLanguageTools`](McLanguageTools/README.md) | Compares Minecraft language (`lang`) files: finds missing keys and removes leftover ones in a translation. | `MCLanguageTools-1.0.0.jar` |
| [`MpTexturesTools`](MpTexturesTools/README.md) | Splits player textures (`.png`) into the two pieces the mod needs (top part and `_extra`). | `MPTextureTools-1.0.0.jar` |

### McLanguageTools

Works with two JSON files: `source` (the reference, e.g. `en_us.json`) and `target` (a translation, e.g. `es_mx.json`).

- `missing`: writes the keys that are in the source but not in the target (optionally with empty values).
- `prune`: writes the target without the keys the source no longer has, keeping existing translations (optionally in source order, or overwriting the file with `--in-place`).

```sh
java -jar MCLanguageTools-1.0.0.jar missing en_us.json es_mx.json missing.json
java -jar MCLanguageTools-1.0.0.jar prune en_us.json es_mx.json --in-place
```

### MpTexturesTools

Cuts every `.png` in a folder a third of the way down, without resizing and without touching the originals.

| Type | Input | Top part | Bottom part (`_extra`) |
|---|---|---|---|
| vanilla | 64x192 | 64x64 | 64x128 |
| hd | 128x384 | 128x128 | 128x256 |

It recognizes the names `dressed` and `naked` (with an optional `_pN` suffix) and prints a report at the end with `SKIPPED`, `WARNING` and `ERROR` entries.

```sh
java -jar MPTextureTools-1.0.0.jar <input folder> <output folder> <vanilla|hd>
```

See each module's README for all options, exit codes and caveats.