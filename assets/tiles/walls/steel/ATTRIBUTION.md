# Steel walls

Images copied without modifications from the local Space Station 14 checkout
(Corvax). All images in this directory are licensed under CC BY-SA 3.0:
https://creativecommons.org/licenses/by-sa/3.0/

## wall{0,1,2,5,6}.png and full.png

- Original: `Resources/Textures/Structures/Walls/solid.rsi/` (WallSolid).
- Attribution: rye-rice (GitHub) and 20nypercent, modified by AftrLite (GitHub).
- Source: https://github.com/rye-rice/Shiptest/blob/30760c66503e00e13c20c6cc714e9c7df1a52565/icons/turf/walls/wall.dmi
- Original RSI metadata, including full credits and source links, is preserved
  in `source_meta.json`.

The five corner states contain four 32×32 RSI directional frames each.
`full.png` is the original wall icon, used by the examination popup.

## atlas.png

Derived from the five original corner states above, under the same CC BY-SA 3.0
license and attribution. Composed into 47 connected wall tiles by
`tools/build_wall_tileset.gd`, using the directional overlay rules from the old
project's `MapRenderer`. Original source images are preserved unchanged.
