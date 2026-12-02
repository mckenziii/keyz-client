# KeYZ Client on Minecraft 1.8.9 and 1.12.2 (Legacy Fabric)

This directory is a separate copy of KeYZ Client, ported from the modern (1.20/1.21, Yarn names) code to Minecraft
1.12.2 and 1.8.9 on Legacy Fabric. One source tree builds both versions with Stonecutter; the code in git is the
**1.12.2** form, with `//?` version blocks for 1.8.9.

## Layout (why the Gradle projects live outside this folder)

Loom 1.16 (the newest Legacy Fabric supports) keeps big caches with long paths in `<root project>/.gradle/loom-cache`
and `<project>/.gradle/loom-cache`; it ignores `--project-cache-dir`. This folder is synced by OneDrive, which fails on
those paths, so `settings.gradle.kts` moves the Gradle root project and the two version projects to
`~/.keyz-legacy-projects`, and this folder is the Stonecutter project `:keyz` (its `src/`, `build.gradle.kts` and
`stonecutter.gradle.kts` are used from here). The empty `versions/1.8.9` and `versions/1.12.2` folders are made by
Stonecutter and stay empty. Build directories (and the dev game folder `run`) go to `~/.keyz-legacy-build/<project>`
(`tools/init.gradle`). Never put a `.gradle`, `build` or `run` folder in here: run Gradle only through `tools/gw.sh`.

## Build and check (Git Bash, from this folder)

- `tools/gw.sh <tasks>` runs Gradle on JDK 27 with the init script and `--project-cache-dir ~/.keyz-legacy-gradle`
  (it compiles with JDK 23 for Java 8). Only one Gradle run at a time; never `--stop`.
- Real build (slow): `tools/gw.sh :keyz:1.12.2:build` / `:keyz:1.8.9:build`. Jars:
  `~/.keyz-legacy-build/<ver>/libs/KeYZClient<mod>+<ver>.jar` (BseFndr is inside, see below).
- Fast error check (no Gradle, ~15 s, safe to run in parallel): `tools/jc.sh 1.12.2` and `tools/jc.sh 1.8.9` (it reads the
  classpaths from `~/.keyz-legacy-build/<ver>-paths.txt`, written by `tools/gw.sh :keyz:1.12.2:printPaths :keyz:1.8.9:printPaths`).
  After changing `loom:injected_interfaces` in fabric.mod.json run `tools/gw.sh :keyz:1.8.9:stonecutterGenerate`, then
  printPaths again.
  Set `TAG=<name>` so parallel runs don't share output: `TAG=render jc.sh 1.12.2` writes
  `tools/legacy-1.12.2-render.log` and `...-render-errsum.txt`. `python -I tools/errfiles.py <log> 50`
  counts errors per package/file. jc.sh runs 1.8.9 sources through `scratchpad/scproc.py`, a small Stonecutter
  stand-in (`tools/scproc.py`, same `//?` syntax as below).
- Decompiled Minecraft (Legacy Yarn names, the names to use): `scratchpad/mc1122/net/minecraft/...` and
  `scratchpad/mc189/net/minecraft/...`. `scratchpad/msig.sh <path under net/minecraft> [regex]` lists a class's
  members in both, e.g. `msig.sh entity/LivingEntity 'Absorption|Armor'`. Many 1.12.2 methods are unnamed
  (`method_13055`): read the body to see what it is.

(`scratchpad` = a scratch folder outside the repository with the decompiled Minecraft sources and helper scripts; not part of the repository)

## Java

The game runs on Java 8. The compiler accepts modern syntax (switch arrows, `var`, `instanceof` patterns, text
blocks) via Jabel, but **not** Java 9+ library methods: use `free.minced.compat.J8` (listOf, setOf, mapOf,
readAllBytes, readString, writeString, isBlank, repeat), `Collectors.toList()` instead of `Stream.toList()`,
`String.format` instead of `"".formatted`, `trim()` instead of `strip()`. **Records** must be annotated
`@com.github.bsideup.jabel.Desugar`. No Lombok (it was expanded into plain getters/setters).

## Version blocks (Stonecutter)

```java
//? if >=1.12 {
code for 1.12.2
//?} else {
/*code for 1.8.9
*///?}

//? if >=1.12 {
oneStatementFor1122();
//?} else
/*oneStatementFor189();*/
```
Keep blocks flat (no `//?` inside a commented branch). A whole class that can't exist on 1.8.9 (totems, offhand,
elytra, shields, end-crystal placing) is wrapped: everything after the `package` line in `//? if >=1.12 {` ... `//?}`.
Modules are registered by class name (`ModuleManager.MODULE_CLASSES`), so a class missing from a version is
simply skipped there. Code elsewhere must not reference a class that's missing on that version.

## Stand-ins for modern Minecraft (`free.minced.compat`, shared, do not edit unless you own it)

- `DrawContext` (GUI draw context: getMatrices, fill, drawText(WithShadow), drawCenteredTextWithShadow, drawItem,
  drawItemInSlot, drawTexture, enable/disableScissor), `MatrixStack` (joml based; `applyToGl()`/`restoreGl()` puts
  its top on OpenGL's matrix for vanilla draws), `RotationAxis`, `GuiMatrix`, `ModernScreen` (screens with
  modern callbacks: render(DrawContext,...), mouseClicked(double,double,int), keyPressed(int,int,int) with GLFW codes,
  charTyped, mouseScrolled(x,y,amount), close(), shouldPause()).
- `GLFW` (GLFW key/mouse constants, glfwGetKey/glfwGetMouseButton; KeYZ keeps GLFW key codes everywhere,
  `GLFW.fromLwjgl/toLwjgl` convert), `RenderSystem` (blend/depth/cull/color through GlStateManager), `MemoryUtil`,
  `Window` (`mc.getWindow()`), `Option` (modern option objects: `mc.options.getMouseSensitivity().getValue()`).
- `SlotActionType` (KeYZ's own enum; `mc.interactionManager.clickSlot(syncId, slot, button, SlotActionType.X, player)`
  works on both versions), `EntityPose`, `Effects` (status effects by modern name; 1.9+ ones are null on 1.8.9),
  `FallDistance`, `MathUtil` (lerp, lerpAngleDegrees, RADIANS_PER_DEGREE, ofCenter, ofBottomCenter, ofFloored).
- `Vertex` + `DrawMode`: `BufferBuilder b = Vertex.begin(DrawMode.QUADS, VertexFormats.POSITION_COLOR);`
  `Vertex.add(b, matrix, x, y, z, argb)` ... `Vertex.draw();` (lines: DrawMode.LINES, `Vertex.lineWidth(w)`).
  World drawing happens under OpenGL's camera matrix, relative to `Compat.cameraPos()` (not the eye position).
- `Compat`: isEmpty/count/emptyStack (1.8.9 uses null stacks!), isFood, enchantments, potionEffects,
  effectInstance, selectedSlot, movePos/movePosRot packets, useItemPacket, profile/skin helpers, partialTick,
  cameraPos/cameraYaw/cameraPitch, score helpers, onCooldown, raycastBlocks (never null, MISS at the end point),
  raycastEntity (the ProjectileUtil.raycast replacement: ENTITY result or null), canHit, armor/armorSlot (feet..head),
  mainHand/offHand (offhand null on 1.8.9), ELYTRA/isElytra, armorPiece, miningSpeed, rootVehicle, glTextureId.
- `Enchants` (enchantments by modern name, 1.9+ ones null on 1.8.9; `EnchantmentHandler.getLevel(Enchants.X, stack)`),
  `J8`, `Vec2f`, `ChatHandler` (plain Text; `colored`/`styled` replace Text.formatted).
- Accessor mixins in `free.minced.mixin.accesors`: IClientPlayerEntity (iSendMovementPackets, last sprint/yaw/pitch),
  IExplosionS2CPacket, IHandledScreen, IInteractionManager, IKeyBinding, ILivingEntity, IMinecraftClient.
- Core hooks (`free.minced.mixin`): ticks, clicks and key/mouse binds (MinecraftClient), player tick and movement
  packets (ClientPlayerEntity), EventMove, EventFixVelocity, travel, jump, Render2DEvent (after InGameHud.render),
  Render3DEvent (GameRenderer.renderWorld at the "hand" profiler step), PacketEvent, EventKeyboardInput,
  EventFinishEat, EventBreakBlock, EventClickSlot.

## Self-test

`tools/selftest.sh <1.12.2|1.8.9> [-PglobalChatUrl=ws://127.0.0.1:8787/ws]` runs `:keyz:<ver>:runClient -Pselftest` (muted,
1600x900, GUI scale 2, fresh KeYZ config) and prints the report (`~/.keyz-legacy-build/<ver>/run/selftest-report.txt`,
screenshots in `run/screenshots`; look at `selftest-clickgui.png`, not just the PASS count). Global chat is only tested
against a local relay (and BseFndr's chat gets the same test URL); without one it is skipped.

## BseFndr inside KeYZ

Like the modern versions, the jar bundles BseFndr (`dev.bsefndr:bsefndr:1.0.1+<ver>` from the repository's
`../libs/maven`, `modImplementation` + `include`). `free.minced.bsefndr.BseFndrBridge` (called from
`ModuleManager.initModules`) embeds it through `dev.bsefndr.api.BseFndrApi` and wraps its Base Finding and Donut
modules (and AutoReconnect, in Misc) as KeYZ modules (`BseFndrModule`: settings kept in step both ways). Modules
BseFndr doesn't have on a version (LegitTridentFly on both, AutoShulker on 1.8.9) simply aren't offered. BseFndr's own
global chat steps aside because KeYZ is loaded (one connection, ",message" handled by KeYZ). After rebuilding BseFndr's
legacy jars (`4e/legacy`), copy `~/.bsefndr-legacy-build/<ver>/libs/BseFndr1.0.1+<ver>.jar` to
`../libs/maven/dev/bsefndr/bsefndr/1.0.1+<ver>/bsefndr-1.0.1+<ver>.jar`. Dependency interface injection is off
(`loom.interfaceInjection`): BseFndr injects the same method names under its own interfaces, and its inject mixins
write them as real methods, so the two never clash at run time.

## Modern method names on Minecraft classes (`free.minced.compat.inject`)

Loom's interface injection adds these to the Minecraft classes at build time (mixins in `free.minced.mixin.inject`
add them at run time), so modern calls compile unchanged:
- Entity: getX/Y/Z, getBlockX/Y/Z, getPos, getEyePos, getEyeY, getStandingEyeHeight, getLerpedPos, getYaw/getPitch
  (also with tickDelta), setYaw/setPitch, getRotationVec, getVelocity/setVelocity/addVelocity(Vec3d), isOnGround,
  setOnGround, getId, getWidth/getHeight, isRemoved, getAge, isSubmergedInWater, isInLava, hasVehicle, getPose.
- LivingEntity: getAbsorptionAmount, getArmor, isDead, get/setBodyYaw, getHeadYaw, getAttributeValue,
  getStatusEffect, getActiveStatusEffects, isUsingItem, getActiveItem, getItemUseTime(Left), isFallFlying,
  isBlocking, getActiveHand (1.12.2), isHolding(Item).
- PlayerEntity: getInventory, getAbilities, getCurrentScreenHandler, getAttackCooldownProgress, resetLastAttackedTicks.
- MinecraftClient: getWindow, getEntityRenderDispatcher, isWindowFocused. World: getEntities, getPlayers,
  getOtherEntities, getWorldChunk, getDifficulty, getBottomY/getTopY. ItemStack: isOf, getName (Text),
  copyWithCount (+ isEmpty/getCount/setCount on 1.8.9). Vec3d: getX/Y/Z, negate, lengthSquared, horizontalLength,
  multiply(x,y,z), withY, lerp. Box: getX/Y/ZLength, getMin/getMax(Axis), raycast (+ getCenter on 1.8.9).
  BlockHitResult (old Minecraft's only hit result, `mc.result`): getType, getPos, getSide, getEntity.
  ClientPlayerInteractionManager: clickSlot(.., SlotActionType, ..), interactBlock/interactItem. ClientPlayNetworkHandler:
  getConnection, getServerInfo, sendChatMessage, sendChatCommand. PlayerInventory: getStack/setStack,
  get/setSelectedSlot. StatusEffectInstance: getEffectType. GameOptions: getMouseSensitivity, getGamma, getFov,
  getBobView, getViewDistance, getGuiScale, getFovEffectScale, getSprintToggled, getSwapHandsKey (1.12.2).
  KeyBinding: setPressed.
- Fields can't be added: `mc.result` (was crosshairTarget), `player.openScreenHandler`, `entity.prevTickX/Y/Z` (was
  lastRenderX), `entity.ticksAlive` (was age), `player.inventory`, `velocityX/Y/Z`, `prevYaw`, ...

If something you need is missing, put a helper in your own area (e.g. `free.minced.modules.impl.render.RenderCompat`)
rather than editing the shared files; list anything that belongs in the shared layer in your report.

## Mixins

Each group has its own config and package: `src/main/resources/minced-<group>.mixins.json`, package
`free.minced.mixin.<group>` (groups: combat, crystal, movement, render, misc). Target legacy names (see the
decompiled sources); a target whose name differs between versions goes in flat `//?` blocks around the annotation +
method. `@Inject` handlers take the target's parameters (or none) plus `CallbackInfo`/`CallbackInfoReturnable`.
MixinExtras is available (Fabric Loader bundles it). The modern mixins are in `../src/main/java/free/minced/mixin` for reference.

## Not possible on these versions

Respawn anchors (1.16), netherite, crossbows/tridents (1.13/1.14), slow falling, swimming pose, the 1.19 chat
signing/profile keys, and (1.8.9 only) offhand, totems, shields, elytra, attack cooldown, end crystal placing. Drop
those features or the setting that needs them, and note it in your report.
