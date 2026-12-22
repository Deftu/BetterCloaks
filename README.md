# Better Cloaks

Makes capes move like cloth, shows capes from other cape services, and adds an in-game cape editor.

---

[![Discord Badge](https://raw.githubusercontent.com/intergrav/devins-badges/v2/assets/cozy/social/discord-singular_64h.png)](https://s.deftu.dev/discord)
[![Ko-Fi Badge](https://raw.githubusercontent.com/intergrav/devins-badges/v2/assets/cozy/donate/kofi-singular_64h.png)](https://s.deftu.dev/kofi)

---

## What it does
In vanilla Minecraft, a cape is a flat board that tilts when you move. You also only see the capes Mojang gives out, so a cape from OptiFine or MinecraftCapes doesn't show up without another mod.

With Better Cloaks, capes bend, trail behind you when you run and swing when you turn. You can add other cape services and pick which one wins when a player has several capes. You can also paint a cape of your own in game.

Better Cloaks needs [OneConfig][oneconfig] and Fabric Language Kotlin. It runs on Fabric, or on Ornithe for 1.8.9. The settings are in the OneConfig menu, and so are the buttons that open the cape editor and the OptiFine cape designer.

### Choosing a look
There are four looks:

- Smooth, which bends like fabric
- Blocky, which gives each row of pixels its own flat tile
- Pixel, which does the same on a finer grid
- Voxel, which turns every pixel into a cube

You can also change how thick the cape is, how far it sits from your back and how far it leans out while you stand still.

### Changing how capes move
Capes start on the Vanilla+ preset. The others are Silk, Heavy, Stiff, Flowing, Cloth, Flag, Wavey and Billow. Pick Custom to set the weight, stiffness, sway and waves yourself, starting from the preset you had. There's a Wind setting too, which is off by default.

Capes more than 16 blocks away use less detail, and they stop moving at 48 blocks. You can change both distances.

### Bringing elytra to life
Elytra get their own tab, with looks and feels like capes have. This doesn't apply to 1.8.9, which has no elytra.

Feel is how the wings move. Vanilla+ is the default. It lifts the wings while you run so your arms and feet don't poke through, folds them a little in dives and dips one side in turns. Bird, Dragon, Butterfly and Angel also flap when you take off, climb or use a rocket. The Amount slider makes any of them stronger or more subtle, and Custom lets you set everything yourself.

Look is how the wings are drawn. The default is vanilla's own model. Smooth wings bend, Feathered ones spread their feathers as they open, and Voxel turns every pixel into a cube.

The wings also sit closer to your back than in vanilla. You can turn that off with Closer fit.

### Seeing capes from other services
Better Cloaks can load capes from OptiFine, MinecraftCapes, Cosmetica and LabyMod. All four are off until you add them in the Sources tab. Drag them into the order you want, and the highest one that has a cape for a player is the one you see. Remove Mojang from the list to hide vanilla capes.

Each service you add gets the name and UUID of each player you see, because that's how it looks up their cape. Services you haven't added get nothing.

Some services let players add an enchantment glint to their cape or turn themselves upside down. You can follow what the service says, always show the effect or turn it off, with separate settings for you and for everyone else.

### Painting your own cape
The cape editor shows your player in 3D, and you paint straight onto the cape or elytra. You can fade or hide the body to reach the inside of the cape. Press F1 for the shortcuts.

Add frames to animate your cape, then drag them into order and set the speed. Copy the cape or elytra from one frame to paste it on another, or on every frame at once.

You can import an image or GIF onto the cape or the elytra, or bring in a whole cape texture. Add it to the frames you have, or start over with it. Animated sheets work too, with up to 256 frames. You can also build a banner pattern and put it on the cape. Capes go up to 1024 × 512, and you can export yours as a PNG.

### Designing an OptiFine cape
If you own an OptiFine cape, you can design it in game and see it on your player first. Better Cloaks then opens OptiFine's site in your browser and shows you what to enter there. Your cape changes once you press Save on the site.

---

## Can other players see the cape I paint?
No, a cape from the cape editor only shows up on your own screen. For a cape other people can see, use one of the cape services. They'll need OptiFine, or a mod that loads capes from the service you picked.

---

## For mod developers
Better Cloaks has an API for mods that draw players themselves, such as in a lobby or a preview. It gives you the cape a player should wear, and can add cloth and a glow layer to capes you draw.

1. Compile against `dev.deftu:bettercloaks-api-<minecraft>-<loader>`.
2. Implement `BetterCloaksIntegration`, and keep everything that uses the API in that class.
3. List the class in your `fabric.mod.json`. Only Better Cloaks loads it, so your mod still works without it.

```json
"entrypoints": {
    "bettercloaks:integration": ["com.example.CloaksIntegration"]
}
```

To turn off the cape editor and the capes made with it while your mod is installed, add this too:

```json
"custom": {
    "bettercloaks:local_capes": false
}
```

---

## Credits

- [KGriffon](https://github.com/kgriff0n)
  - [Better Elytra Render](https://modrinth.com/mod/better-elytra-render) (MIT), which the closer fit and the lift while running are based on

---

[![BisectHosting](https://www.bisecthosting.com/partners/custom-banners/8fb6621b-811a-473b-9087-c8c42b50e74c.png)](https://s.deftu.dev/bisect)

---

**This project is licensed under [AGPL-3.0-or-later][agpl]**\
**&copy; 2026 Deftu**

[oneconfig]: https://polyfrost.org/projects/oneconfig
[agpl]: https://www.gnu.org/licenses/agpl-3.0.en.html
