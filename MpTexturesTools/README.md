# MpTexturesTools

A little tool for the **Minepreggo** mod. Point it at a folder of player textures and it chops each one into the two pieces the mod needs. No more doing it by hand in an image editor.

## What it does

It takes every `.png` in a folder and splits it a third of the way down:

| Texture | Input | Top part | Bottom part (`_extra`) |
|---|---|---|---|
| vanilla | 64x192 | 64x64 | 64x128 |
| hd | 128x384 | 128x128 | 128x256 |

Pixels are copied as they are (no resizing), and your originals are never touched.

### Naming

It expects `dressed` or `naked`, with an optional `_pN` at the end:

| You give it | You get |
|---|---|
| `dressed.png` | `dressed.png`, `dressed_extra.png` |
| `dressed_p0.png` | `dressed_p0.png`, `dressed_extra_p0.png` |
| `naked.png` | `naked.png`, `naked_extra.png` |
| `naked_p0.png` | `naked_extra_p0.png` only |

The mod only uses `naked.png` as the naked top part, so `naked_pN.png` doesn't get generated.

Got a different name? It still gets split, you'll just see a warning.

### The report

After each run you get a summary, so nothing fails silently:

- **SKIPPED**: left out on purpose.
- **WARNING**: it worked, but you might wanna double-check it.
- **ERROR**: something didn't get generated (wrong size, broken file, two textures fighting over the same output name, etc.). The rest of the folder still gets processed.

## How to run it

You'll need Java 17 or newer.

### With the window (Windows only)

Double-click the jar, or run:

```sh
java -jar MpTexturesTools-1.0.0.jar
```

Pick your input folder, change the output folder if you want (it defaults to `<input>/output`), and hit **Split**. The window handles both vanilla and hd textures.

### From the command line (any OS)

```sh
java -jar MpTexturesTools-1.0.0.jar <input folder> <output folder> <vanilla|hd>
```

For example:

```sh
java -jar MpTexturesTools-1.0.0.jar ./textures ./textures/output vanilla
```

All three arguments are required. Textures of the other type get skipped.

| Exit code | Meaning |
|---|---|
| `0` | All good (there may be skips or warnings) |
| `1` | The report has errors |
| `2` | Bad arguments |

## Heads up

- Subfolders aren't scanned.
- The output folder can't be the input folder.
- Files in the output folder with the same name get overwritten without asking.
- Old files aren't deleted, so clear out the output folder if you want a clean run.
