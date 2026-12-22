#!/usr/bin/env python3
"""Build OneClient into an Eaglercraft 26.2 (U1) workspace.

    python3 client/patch/apply_oneclient.py <workspace>

1. Copies client/java/** into <workspace>/game/src/main/java (package eagler.oneclient).
2. Copies client/resources/** into <workspace>/game/src/main/resources.
3. Inserts the OneClient hooks into the game source (each edit is anchored on exact text and
   must match exactly the expected number of times, so a changed workspace fails loudly here
   instead of compiling into something subtly wrong).

Safe to run twice: files that already contain a hook are left alone.
"""
import pathlib
import shutil
import sys

HERE = pathlib.Path(__file__).resolve().parent
CLIENT = HERE.parent
MARK = "eagler.oneclient"

# (file, description, old, new, expected_count)
EDITS = [

    # ---------------------------------------------------------------- bundle mods (#3)
    ("net/minecraft/client/renderer/entity/LivingEntityRenderer.java", "PolyNametag own name",
     "entity != minecraft.getCameraEntity() && isVisibleToPlayer && !entity.isVehicle();",
     "(entity != minecraft.getCameraEntity() || eagler.oneclient.OneClientHooks.showOwnNametag()) && isVisibleToPlayer && !entity.isVehicle();", 1),
    ("net/minecraft/client/renderer/SubmitNodeCollection.java", "PolyNametag background",
     "int backgroundColor = ARGB.color(minecraft.gameRenderer.gameRenderState().optionsRenderState.getBackgroundOpacity(0.25F), -16777216);",
     "int backgroundColor = eagler.oneclient.OneClientHooks.nametagBackground(ARGB.color(minecraft.gameRenderer.gameRenderState().optionsRenderState.getBackgroundOpacity(0.25F), -16777216));", 1),
    ("net/minecraft/client/renderer/feature/NameTagFeatureRenderer.java", "PolyNametag shadow",
     "nameTag.color(), false, false, nameTag.backgroundColor())",
     "nameTag.color(), eagler.oneclient.OneClientHooks.nametagShadow(), false, nameTag.backgroundColor())", 1),
    ("net/minecraft/client/renderer/debug/DebugRenderer.java", "PolyHitbox enable",
     "if (minecraft.debugEntries.isCurrentlyEnabled(DebugScreenEntries.ENTITY_HITBOXES)) {",
     "if (minecraft.debugEntries.isCurrentlyEnabled(DebugScreenEntries.ENTITY_HITBOXES) || eagler.oneclient.OneClientHooks.hitboxesForced()) {", 1),
    ("net/minecraft/client/renderer/debug/EntityHitboxDebugRenderer.java", "PolyHitbox filter",
     "            if (!entity.isInvisible()\n",
     "            if (!entity.isInvisible() && eagler.oneclient.OneClientHooks.hitboxShow(entity)\n", 1),
    ("net/minecraft/client/renderer/debug/EntityHitboxDebugRenderer.java", "PolyHitbox color",
     "int mainColor = isServerEntity ? -16711936 : -1;",
     "int mainColor = isServerEntity ? -16711936 : eagler.oneclient.OneClientHooks.hitboxColor(entity, -1);", 1),
    ("net/minecraft/client/renderer/debug/EntityHitboxDebugRenderer.java", "PolyHitbox eye line",
     "      if (entity instanceof LivingEntity) {\n         AABB bb",
     "      if (entity instanceof LivingEntity && eagler.oneclient.OneClientHooks.hitboxEye()) {\n         AABB bb", 1),
    ("net/minecraft/client/renderer/debug/EntityHitboxDebugRenderer.java", "PolyHitbox look vector",
     "      Gizmos.arrow(eyePosition, eyePosition.add(viewVector.scale(2.0)), -16776961);",
     "      if (eagler.oneclient.OneClientHooks.hitboxLook()) Gizmos.arrow(eyePosition, eyePosition.add(viewVector.scale(2.0)), -16776961);", 1),
    ("net/minecraft/client/Options.java", "PolyBlur",
     "      return this.menuBackgroundBlurriness().get();\n",
     "      return eagler.oneclient.OneClientHooks.menuBlur(this.menuBackgroundBlurriness().get());\n", 1),
    ("net/minecraft/client/particle/ParticleEngine.java", "OverflowParticles filter",
     "      Particle particle = this.makeParticle(options, x, y, z, xa, ya, za);\n",
     "      if (eagler.oneclient.OneClientHooks.blockParticle(options)) {\n         return null;\n      }\n      Particle particle = this.makeParticle(options, x, y, z, xa, ya, za);\n", 1),
    ("net/minecraft/client/multiplayer/MultiPlayerGameMode.java", "attack (particles, combo, reach)",
     "      player.attack(entity);\n      player.resetAttackStrengthTicker();\n",
     "      player.attack(entity);\n      player.resetAttackStrengthTicker();\n      eagler.oneclient.OneClientHooks.onAttack(player, entity);\n", 1),
    ("net/minecraft/client/renderer/ItemInHandRenderer.java", "OverflowAnimations held item",
     "      poseStack.translate(invert * 0.56F, -0.52F + inverseArmHeight * -0.6F, -0.72F);\n",
     "      poseStack.translate(invert * 0.56F, -0.52F + eagler.oneclient.OneClientHooks.armHeight(inverseArmHeight) * -0.6F, -0.72F);\n      eagler.oneclient.OneClientHooks.heldItem(poseStack, invert);\n", 1),
    ("net/minecraft/client/Camera.java", "OverflowAnimations instant sneak",
     "(this.entity.getEyeHeight() - this.eyeHeight) * 0.5F;",
     "(this.entity.getEyeHeight() - this.eyeHeight) * eagler.oneclient.OneClientHooks.sneakLerp();", 1),
    ("net/minecraft/client/gui/Hud.java", "VanillaHUD score numbers",
     "            int scoreWidth = this.getFont().width(scoreString);\n",
     "            if (eagler.oneclient.OneClientHooks.hideScoreNumbers()) {\n               scoreString = Component.empty();\n            }\n            int scoreWidth = this.getFont().width(scoreString);\n", 1),
    ("net/minecraft/client/gui/Hud.java", "VanillaHUD title scale",
     "            graphics.pose().scale(4.0F, 4.0F);\n",
     "            graphics.pose().scale(4.0F * eagler.oneclient.OneClientHooks.titleScale(), 4.0F * eagler.oneclient.OneClientHooks.titleScale());\n", 1),
    ("net/minecraft/client/gui/Hud.java", "VanillaHUD subtitle scale",
     "               graphics.pose().scale(2.0F, 2.0F);\n               int subtitleWidth",
     "               graphics.pose().scale(2.0F * eagler.oneclient.OneClientHooks.titleScale(), 2.0F * eagler.oneclient.OneClientHooks.titleScale());\n               int subtitleWidth", 1),
    ("net/minecraft/client/gui/Hud.java", "VanillaHUD action bar",
     "   private void extractOverlayMessage(final GuiGraphicsExtractor graphics, final DeltaTracker deltaTracker) {\n",
     "   private void extractOverlayMessage(final GuiGraphicsExtractor graphics, final DeltaTracker deltaTracker) {\n      if (eagler.oneclient.OneClientHooks.hideActionBar()) {\n         return;\n      }\n", 1),
    ("net/minecraft/client/gui/Hud.java", "VanillaHUD boss bar",
     "      this.bossOverlay.extractRenderState(graphics);\n",
     "      if (!eagler.oneclient.OneClientHooks.hideBossBar()) {\n         this.bossOverlay.extractRenderState(graphics);\n      }\n", 1),
    ("net/minecraft/client/gui/Hud.java", "VanillaHUD scoreboard",
     "   private void extractScoreboardSidebar(final GuiGraphicsExtractor graphics, final DeltaTracker deltaTracker) {\n",
     "   private void extractScoreboardSidebar(final GuiGraphicsExtractor graphics, final DeltaTracker deltaTracker) {\n      if (eagler.oneclient.OneClientHooks.hideScoreboard()) {\n         return;\n      }\n", 1),
    ("net/minecraft/client/gui/Hud.java", "VignetteTweaks",
     "   private void extractVignette(final GuiGraphicsExtractor graphics, final @Nullable Entity camera) {\n",
     "   private void extractVignette(final GuiGraphicsExtractor graphics, final @Nullable Entity camera) {\n      if (eagler.oneclient.OneClientHooks.hideVignette()) {\n         return;\n      }\n", 1),
    ("net/minecraft/client/gui/Hud.java", "OverlayTweaks pumpkin",
     "                  this.extractTextureOverlay(graphics, equippable.cameraOverlay().get().withPath(p -> \"textures/\" + p + \".png\"), 1.0F);\n",
     "                  if (!eagler.oneclient.OneClientHooks.hidePumpkin()) {\n                     this.extractTextureOverlay(graphics, equippable.cameraOverlay().get().withPath(p -> \"textures/\" + p + \".png\"), 1.0F);\n                  }\n", 1),
    ("net/minecraft/client/gui/Hud.java", "OverlayTweaks powder snow",
     "         this.extractTextureOverlay(graphics, POWDER_SNOW_OUTLINE_LOCATION, player.getPercentFrozen());\n",
     "         if (!eagler.oneclient.OneClientHooks.hideFreeze()) {\n            this.extractTextureOverlay(graphics, POWDER_SNOW_OUTLINE_LOCATION, player.getPercentFrozen());\n         }\n", 1),
    ("net/minecraft/client/gui/Hud.java", "RenderTweaks nausea",
     "   private void extractConfusionOverlay(final GuiGraphicsExtractor graphics, final float strength) {\n",
     "   private void extractConfusionOverlay(final GuiGraphicsExtractor graphics, final float strength) {\n      if (eagler.oneclient.OneClientHooks.noNausea()) {\n         return;\n      }\n", 1),
    ("net/minecraft/client/gui/Hud.java", "AppleSkin",
     "         if (i * 2 + 1 == food) {\n            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, half, xo, yo, 9, 9);\n         }\n      }\n",
     "         if (i * 2 + 1 == food) {\n            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, half, xo, yo, 9, 9);\n         }\n      }\n      eagler.oneclient.OneClientHooks.foodOverlay(graphics, player, yLineBase, xRight);\n", 1),
    ("net/minecraft/client/gui/Hud.java", "Detail Armor Bar",
     "               graphics.blitSprite(RenderPipelines.GUI_TEXTURED, ARMOR_EMPTY_SPRITE, xo, yLineArmor, 9, 9);\n            }\n         }\n",
     "               graphics.blitSprite(RenderPipelines.GUI_TEXTURED, ARMOR_EMPTY_SPRITE, xo, yLineArmor, 9, 9);\n            }\n         }\n         eagler.oneclient.OneClientHooks.armorOverlay(graphics, player, yLineArmor, xLeft);\n", 1),
    ("net/minecraft/client/gui/Hud.java", "Better Mount HUD food",
     "         if (vehicleHearts == 0) {\n            Profiler.get().popPush(\"food\");",
     "         if (vehicleHearts == 0 || eagler.oneclient.OneClientHooks.foodWhileRiding()) {\n            Profiler.get().popPush(\"food\");", 1),
    ("net/minecraft/client/gui/Hud.java", "Better Mount HUD health row",
     "            int yLine1 = graphics.guiHeight() - 39;\n",
     "            int yLine1 = graphics.guiHeight() - 39 - eagler.oneclient.OneClientHooks.mountHealthOffset();\n", 1),
    ("net/minecraft/client/renderer/ScreenEffectRenderer.java", "OverlayTweaks fire height",
     "pose.translate(0.24F, -0.3F, 0.0F);", "pose.translate(0.24F, -0.3F - eagler.oneclient.OneClientHooks.fireOffset(), 0.0F);", 1),
    ("net/minecraft/client/renderer/ScreenEffectRenderer.java", "OverlayTweaks fire height 2",
     "pose.translate(-0.24F, -0.3F, 0.0F);", "pose.translate(-0.24F, -0.3F - eagler.oneclient.OneClientHooks.fireOffset(), 0.0F);", 1),
    ("net/minecraft/client/renderer/fog/FogRenderer.java", "RenderTweaks fog",
     "      fog.renderDistanceEnd = renderDistanceInBlocks;\n      return fog;\n",
     "      fog.renderDistanceEnd = renderDistanceInBlocks;\n      if (eagler.oneclient.OneClientHooks.noFog()) {\n         fog.renderDistanceStart = Float.MAX_VALUE;\n         fog.renderDistanceEnd = Float.MAX_VALUE;\n         fog.environmentalStart = Float.MAX_VALUE;\n         fog.environmentalEnd = Float.MAX_VALUE;\n      }\n      return fog;\n", 1),
    ("net/minecraft/client/renderer/entity/state/ItemEntityRenderState.java", "ItemPhysic state",
     "   public float bobOffset;\n", "   public float bobOffset;\n   public boolean oneclientOnGround;\n", 1),
    ("net/minecraft/client/renderer/entity/ItemEntityRenderer.java", "ItemPhysic ground flag",
     "      state.bobOffset = entity.bobOffs;\n", "      state.bobOffset = entity.bobOffs;\n      state.oneclientOnGround = entity.onGround();\n", 1),
    ("net/minecraft/client/renderer/entity/ItemEntityRenderer.java", "ItemPhysic",
     "         poseStack.translate(0.0F, bob + minOffsetY, 0.0F);\n         float spin = ItemEntity.getSpin(state.ageInTicks, state.bobOffset);\n         poseStack.mulPose(Axis.YP.rotation(spin));\n",
     "         float oneclientScale = eagler.oneclient.OneClientHooks.droppedItemScale();\n         if (oneclientScale != 1.0F) {\n            poseStack.scale(oneclientScale, oneclientScale, oneclientScale);\n         }\n         if (eagler.oneclient.OneClientHooks.itemPhysics() && state.oneclientOnGround) {\n            poseStack.translate(0.0F, 0.02F, 0.0F);\n            poseStack.mulPose(Axis.YP.rotation(state.bobOffset));\n            poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));\n         } else {\n         poseStack.translate(0.0F, bob + minOffsetY, 0.0F);\n         float spin = ItemEntity.getSpin(state.ageInTicks, state.bobOffset);\n         poseStack.mulPose(Axis.YP.rotation(spin));\n         }\n", 1),
    ("net/minecraft/client/renderer/entity/layers/CapeLayer.java", "WaveyCapes",
     "      if (!state.isInvisible && state.showCape) {\n",
     "      if (!state.isInvisible && state.showCape) {\n         eagler.oneclient.OneClientHooks.cape(state);\n", 1),
    ("net/minecraft/client/renderer/entity/EntityRenderDispatcher.java", "MountOpacity",
     "   public <E extends Entity> boolean shouldRender(final E entity, final Frustum culler, final double camX, final double camY, final double camZ) {\n",
     "   public <E extends Entity> boolean shouldRender(final E entity, final Frustum culler, final double camX, final double camY, final double camZ) {\n      if (eagler.oneclient.OneClientHooks.hideEntity(entity)) {\n         return false;\n      }\n", 1),
    ("net/minecraft/world/item/ItemStack.java", "ShulkerBoxTooltip (shared code: SharedHooks only)",
     "      return this.getItem().getTooltipImage(this);\n",
     "      Optional<TooltipComponent> oneclientImage = eagler.oneclient.SharedHooks.tooltipImage(this);\n      return oneclientImage != null ? oneclientImage : this.getItem().getTooltipImage(this);\n", 1),
    ("net/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipComponent.java", "ShulkerBoxTooltip render",
     "         default -> throw new IllegalArgumentException(\"Unknown TooltipComponent\");",
     "         case eagler.oneclient.mods.ShulkerTooltip.Data shulkerData -> new eagler.oneclient.mods.ShulkerTooltip.Client(shulkerData);\n         default -> throw new IllegalArgumentException(\"Unknown TooltipComponent\");", 1),
    ("net/minecraft/client/gui/GuiGraphicsExtractor.java", "Tooltip Scroll",
     "      int y = positionedTooltip.y();\n",
     "      int y = positionedTooltip.y() + eagler.oneclient.OneClientHooks.tooltipScrollY(h, this.guiHeight());\n", 1),
    ("net/minecraft/client/MouseHandler.java", "Tooltip Scroll input",
     "               this.minecraft.gui.screen().mouseScrolled(xm, ym, scaledXOffset, scaledYOffset);\n",
     "               if (!eagler.oneclient.OneClientHooks.tooltipScroll(scaledYOffset)) {\n                  this.minecraft.gui.screen().mouseScrolled(xm, ym, scaledXOffset, scaledYOffset);\n               }\n", 1),
    ("net/minecraft/client/gui/components/AbstractScrollArea.java", "Smooth Scrolling",
     "   public double scrollAmount() {\n      return this.scrollAmount;\n",
     "   public double scrollAmount() {\n      return eagler.oneclient.OneClientHooks.smoothScroll(this, this.scrollAmount);\n", 1),
    ("net/minecraft/client/Minecraft.java", "No Chat Restrictions",
     "      if (this.isMultiplayerServer()) {\n",
     "      if (this.isMultiplayerServer() && !eagler.oneclient.OneClientHooks.noChatRestrictions()) {\n", 1),
    ("net/minecraft/client/gui/components/ChatComponent.java", "ChatBlock + Compact Duplicates",
     "      GuiMessage message = new GuiMessage(this.minecraft.gui.hud.getGuiTicks(), contents, signature, source, tag);\n",
     "      if (eagler.oneclient.OneClientHooks.chatBlocked(contents)) {\n         return;\n      }\n"
     "      Component oneclientContents = contents;\n"
     "      if (eagler.oneclient.OneClientHooks.compactChat() && !this.allMessages.isEmpty()) {\n"
     "         String text = contents.getString();\n"
     "         if (text.equals(this.oneclientLastText)) {\n"
     "            GuiMessage last = this.allMessages.removeFirst();\n"
     "            this.trimmedMessages.removeIf(l -> l.parent() == last);\n"
     "            this.oneclientRepeat++;\n"
     "            oneclientContents = Component.empty().append(contents).append(Component.literal(\" (x\" + this.oneclientRepeat + \")\").withStyle(net.minecraft.ChatFormatting.GRAY));\n"
     "         } else {\n"
     "            this.oneclientRepeat = 1;\n"
     "         }\n"
     "         this.oneclientLastText = text;\n"
     "      } else {\n"
     "         this.oneclientLastText = contents.getString();\n"
     "         this.oneclientRepeat = 1;\n"
     "      }\n"
     "      GuiMessage message = new GuiMessage(this.minecraft.gui.hud.getGuiTicks(), contents, signature, source, tag);\n", 1),
    ("net/minecraft/client/gui/components/ChatComponent.java", "Compact Duplicates state",
     "   private final List<GuiMessage> allMessages = Lists.newArrayList();\n",
     "   private final List<GuiMessage> allMessages = Lists.newArrayList();\n   private String oneclientLastText;\n   private int oneclientRepeat = 1;\n", 1),
    ("net/minecraft/client/gui/screens/options/controls/KeyBindsList.java", "Controlling filter",
     "   public void resetMappingAndUpdateButtons() {\n",
     "   public void oneclient$filter(final String query) {\n"
     "      String q = query == null ? \"\" : query.trim().toLowerCase(java.util.Locale.ROOT);\n"
     "      this.clearEntries();\n"
     "      KeyMapping[] keyMappings = (KeyMapping[])ArrayUtils.clone(this.minecraft.options.keyMappings);\n"
     "      Arrays.sort(keyMappings);\n"
     "      KeyMapping.Category previousCategory = null;\n"
     "      for (KeyMapping key : keyMappings) {\n"
     "         Component name = Component.translatable(key.getName());\n"
     "         if (!q.isEmpty() && !name.getString().toLowerCase(java.util.Locale.ROOT).contains(q)\n"
     "            && !key.getTranslatedKeyMessage().getString().toLowerCase(java.util.Locale.ROOT).contains(q)) continue;\n"
     "         KeyMapping.Category category = key.getCategory();\n"
     "         if (category != previousCategory) {\n"
     "            previousCategory = category;\n"
     "            this.addEntry(new KeyBindsList.CategoryEntry(category));\n"
     "         }\n"
     "         this.addEntry(new KeyBindsList.KeyEntry(key, name));\n"
     "      }\n"
     "      this.refreshEntries();\n"
     "      this.setScrollAmount(0.0);\n"
     "   }\n\n"
     "   public void resetMappingAndUpdateButtons() {\n", 1),
    ("net/minecraft/client/gui/screens/options/controls/KeyBindsScreen.java", "Controlling search box",
     "      bottomButtons.addChild(this.resetButton);\n",
     "      if (eagler.oneclient.OneClientHooks.controlling()) {\n"
     "         net.minecraft.client.gui.components.EditBox oneclientSearch = new net.minecraft.client.gui.components.EditBox(this.font, 120, 20, Component.literal(\"Search\"));\n"
     "         oneclientSearch.setHint(Component.literal(\"Search key binds...\"));\n"
     "         oneclientSearch.setResponder(s -> this.keyBindsList.oneclient$filter(s));\n"
     "         bottomButtons.addChild(oneclientSearch);\n"
     "      }\n"
     "      bottomButtons.addChild(this.resetButton);\n", 1),

    # ---------------------------------------------------------------- more bundle mods
    ("net/minecraft/client/gui/screens/PauseScreen.java", "ConfirmDisconnect",
     "                  button.active = false;\n                  this.minecraft.disconnectFromWorld(ClientLevel.DEFAULT_QUIT_MESSAGE);\n",
     "                  if (eagler.oneclient.OneClientHooks.confirmDisconnect(this)) {\n                     return;\n                  }\n                  button.active = false;\n                  this.minecraft.disconnectFromWorld(ClientLevel.DEFAULT_QUIT_MESSAGE);\n", 1),
    ("net/minecraft/client/gui/screens/options/controls/KeyBindsScreen.java", "ConfirmResetKeys",
     "      this.resetButton = Button.builder(Component.translatable(\"controls.resetAll\"), button -> {\n",
     "      this.resetButton = Button.builder(Component.translatable(\"controls.resetAll\"), button -> {\n         if (eagler.oneclient.OneClientHooks.confirmResetKeys(this)) {\n            return;\n         }\n", 1),
    ("net/minecraft/client/gui/Hud.java", "EffectTimerPlus + Status Effect Bars",
     "               graphics.blitSprite(RenderPipelines.GUI_TEXTURED, getMobEffectSprite(effect), x + 3, y + 3, 18, 18, ARGB.white(alpha));\n",
     "               graphics.blitSprite(RenderPipelines.GUI_TEXTURED, getMobEffectSprite(effect), x + 3, y + 3, 18, 18, ARGB.white(alpha));\n               eagler.oneclient.OneClientHooks.effectOverlay(graphics, instance, x, y);\n", 1),
    ("net/minecraft/client/Camera.java", "FOV Changer",
     "      this.oldFovModifier = this.fovModifier;\n      this.fovModifier = this.fovModifier + (targetFovModifier - this.fovModifier) * 0.5F;\n",
     "      targetFovModifier = eagler.oneclient.OneClientHooks.fovModifier(targetFovModifier);\n      this.oldFovModifier = this.fovModifier;\n      this.fovModifier = this.fovModifier + (targetFovModifier - this.fovModifier) * 0.5F;\n", 1),
    ("net/minecraft/world/item/enchantment/Enchantment.java", "Numerical Enchantments (shared code: SharedHooks only)",
     "result.append(CommonComponents.SPACE).append(Component.translatable(\"enchantment.level.\" + level));",
     "result.append(CommonComponents.SPACE).append(eagler.oneclient.SharedHooks.enchantLevel(level));", 1),
    ("net/minecraft/client/renderer/GameRenderer.java", "Better Night Vision",
     "      return !nightVision.endsWithin(200) ? 1.0F : 0.7F + Mth.sin((nightVision.getDuration() - a) * (float) Math.PI * 0.2F) * 0.3F;\n",
     "      return !nightVision.endsWithin(200) ? 1.0F : eagler.oneclient.OneClientHooks.nightVision(nightVision, a, 0.7F + Mth.sin((nightVision.getDuration() - a) * (float) Math.PI * 0.2F) * 0.3F);\n", 1),
    ("net/minecraft/client/renderer/LevelRenderer.java", "Block Highlight color",
     "int outlineColor = state.highContrast() ? -11010079 : ARGB.black(102);",
     "int outlineColor = eagler.oneclient.OneClientHooks.outlineColor(state.highContrast() ? -11010079 : ARGB.black(102));", 1),
    ("net/minecraft/client/renderer/LevelRenderer.java", "Block Highlight width",
     "            this.gameRenderer.gameRenderState().windowRenderState.appropriateLineWidth,\n",
     "            this.gameRenderer.gameRenderState().windowRenderState.appropriateLineWidth * eagler.oneclient.OneClientHooks.outlineWidth(),\n", 1),
    ("net/minecraft/client/renderer/entity/EntityRenderer.java", "Nick Hider name tag",
     "            state.nameTag = this.getNameTag(entity);\n",
     "            state.nameTag = eagler.oneclient.OneClientHooks.nametagText(this.getNameTag(entity));\n", 1),
    ("net/minecraft/client/gui/components/DebugScreenOverlay.java", "hide Eaglercraft's fps readout under OneClient's FPS HUD",
     "\t\tString fps = this.minecraft.getFps() + \" fps\";\n\t\tthis.extractLines(graphics, java.util.Collections.singletonList(fps), true);\n",
     "\t\tString fps = this.minecraft.getFps() + \" fps\";\n\t\tif (!eagler.oneclient.OneClientHooks.hideEaglerFps()) {\n\t\t\tthis.extractLines(graphics, java.util.Collections.singletonList(fps), true);\n\t\t}\n", 1),
    # ---------------------------------------------------------------- main menu
    ("net/minecraft/client/gui/screens/TitleScreen.java", "bridge to add widgets",
     "   public static void registerTextures(final TextureManager textureManager) {\n",
     "   public void oneclient$add(final net.minecraft.client.gui.components.AbstractWidget widget) {\n"
     "      this.addRenderableWidget(widget);\n"
     "   }\n\n"
     "   public static void registerTextures(final TextureManager textureManager) {\n", 1),
    ("net/minecraft/client/gui/screens/TitleScreen.java", "OneClient main menu buttons",
     "      // Keep the title screen cold.",
     "      eagler.oneclient.gui.MainMenu.decorate(this);\n"
     "      // Keep the title screen cold.", 1),
    ("net/minecraft/client/gui/screens/TitleScreen.java", "OneClient main menu background",
     "   public void extractRenderState(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {\n"
     "      if (this.fadeInStart == 0L && this.fading) {\n",
     "   public void extractRenderState(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {\n"
     "      if (eagler.oneclient.gui.MainMenu.enabled()) {\n"
     "         this.extractPanorama(graphics, a);\n"
     "         eagler.oneclient.gui.MainMenu.renderBackdrop(this, graphics);\n"
     "         super.extractRenderState(graphics, mouseX, mouseY, a);\n"
     "         return;\n"
     "      }\n\n"
     "      if (this.fadeInStart == 0L && this.fading) {\n", 1),
    ("net/minecraft/client/gui/screens/PauseScreen.java", "OneClient pause menu button",
     "      gridLayout.visitWidgets(this::addRenderableWidget);\n",
     "      gridLayout.visitWidgets(this::addRenderableWidget);\n"
     "      if (eagler.oneclient.gui.PauseMenu.enabled()) {\n"
     "         this.addRenderableWidget(eagler.oneclient.gui.PauseMenu.button(this, this.disconnectButton));\n"
     "      }\n", 1),
    # ---------------------------------------------------------------- lifecycle
    ("net/minecraft/client/gui/Gui.java", "screen change",
     "   public void setScreen(@Nullable Screen screen) {\n",
     "   public void setScreen(@Nullable Screen screen) {\n"
     "      eagler.oneclient.OneClientHooks.onSetScreen(screen);\n", 1),
    ("net/minecraft/client/Minecraft.java", "client tick",
     "      this.gui.tick();\n",
     "      this.gui.tick();\n"
     "      eagler.oneclient.OneClientHooks.onClientTick(this);\n", 1),
    # ---------------------------------------------------------------- input
    ("net/minecraft/client/KeyboardHandler.java", "keybinds",
     "            if (action == 0) {\n"
     "               KeyMapping.set(key, false);\n"
     "            } else {\n"
     "               boolean didDebugAction = false;\n",
     "            if (handlesGameInput && eagler.oneclient.OneClientHooks.onKey(event, action)) {\n"
     "               return;\n"
     "            }\n\n"
     "            if (action == 0) {\n"
     "               KeyMapping.set(key, false);\n"
     "            } else {\n"
     "               boolean didDebugAction = false;\n", 1),
    ("net/minecraft/client/MouseHandler.java", "CPS clicks",
     "         MouseButtonInfo buttonInfo = this.simulateRightClick(rawButtonInfo, pressed);\n",
     "         MouseButtonInfo buttonInfo = this.simulateRightClick(rawButtonInfo, pressed);\n"
     "         eagler.oneclient.OneClientHooks.onMouseButton(buttonInfo.button(), pressed, this.minecraft.gui.screen() == null);\n", 1),
    ("net/minecraft/client/MouseHandler.java", "zoom scroll",
     "            } else if (this.minecraft.player != null) {\n"
     "               Vector2i wheelXY = this.scrollWheelHandler.onMouseScroll(scaledXOffset, scaledYOffset);\n",
     "            } else if (this.minecraft.player != null) {\n"
     "               if (eagler.oneclient.OneClientHooks.onScroll(scaledYOffset)) {\n"
     "                  return;\n"
     "               }\n\n"
     "               Vector2i wheelXY = this.scrollWheelHandler.onMouseScroll(scaledXOffset, scaledYOffset);\n", 1),
    ("net/minecraft/client/MouseHandler.java", "zoom sensitivity and freelook",
     "      this.minecraft.getTutorial().onMouse(xo, yo);\n",
     "      double oneclientScale = eagler.oneclient.OneClientHooks.turnScale();\n"
     "      xo *= oneclientScale;\n"
     "      yo *= oneclientScale;\n"
     "      if (eagler.oneclient.OneClientHooks.onTurn(\n"
     "         this.minecraft.options.invertMouseX().get() ? -xo : xo, this.minecraft.options.invertMouseY().get() ? -yo : yo\n"
     "      )) {\n"
     "         return;\n"
     "      }\n\n"
     "      this.minecraft.getTutorial().onMouse(xo, yo);\n", 1),
    # ---------------------------------------------------------------- camera
    ("net/minecraft/client/Camera.java", "zoom FOV",
     "      float fov = this.minecraft.options.fov().get().intValue() * Mth.lerp(partialTicks, this.oldFovModifier, this.fovModifier);\n"
     "      return this.modifyFovBasedOnDeathOrFluid(partialTicks, fov);\n",
     "      float fov = this.minecraft.options.fov().get().intValue() * Mth.lerp(partialTicks, this.oldFovModifier, this.fovModifier);\n"
     "      return this.modifyFovBasedOnDeathOrFluid(partialTicks, eagler.oneclient.OneClientHooks.modifyFov(fov, partialTicks));\n", 1),
    ("net/minecraft/client/Camera.java", "freelook rotation",
     "this.setRotation(this.entity.getViewYRot(partialTicks), this.entity.getViewXRot(partialTicks));",
     "this.setRotation(\n"
     "            eagler.oneclient.OneClientHooks.cameraYaw(this.entity, this.entity.getViewYRot(partialTicks)),\n"
     "            eagler.oneclient.OneClientHooks.cameraPitch(this.entity, this.entity.getViewXRot(partialTicks))\n"
     "         );", 2),
    ("net/minecraft/client/renderer/GameRenderer.java", "no hurt cam",
     "   private void bobHurt(final CameraRenderState cameraState, final PoseStack poseStack) {\n",
     "   private void bobHurt(final CameraRenderState cameraState, final PoseStack poseStack) {\n"
     "      if (eagler.oneclient.OneClientHooks.skipHurtShake() && !cameraState.entityRenderState.isDeadOrDying) {\n"
     "         return;\n"
     "      }\n\n", 1),
    # ---------------------------------------------------------------- world look
    ("net/minecraft/client/renderer/LightmapRenderStateExtractor.java", "gamma",
     "float brightnessOption = this.minecraft.options.gamma().get().floatValue();",
     "float brightnessOption = eagler.oneclient.OneClientHooks.gamma(this.minecraft.options.gamma().get().floatValue());", 1),
    ("net/minecraft/client/renderer/LightmapRenderStateExtractor.java", "fullbright",
     "            } else {\n"
     "               renderState.nightVisionEffectIntensity = 0.0F;\n"
     "            }\n",
     "            } else {\n"
     "               renderState.nightVisionEffectIntensity = 0.0F;\n"
     "            }\n"
     "            if (eagler.oneclient.OneClientHooks.nightVision()) {\n"
     "               renderState.nightVisionEffectIntensity = 1.0F;\n"
     "            }\n", 1),
    ("net/minecraft/client/ClientClockManager.java", "time changer",
     "      return this.getInstance(definition).totalTicks;\n",
     "      return eagler.oneclient.OneClientHooks.clockTicks(this.getInstance(definition).totalTicks);\n", 1),
    # Level is shared with the integrated-server worker: only WorldOverrides (no client classes) here.
    ("net/minecraft/world/level/Level.java", "weather changer (rain)",
     "      return Mth.lerp(a, this.oRainLevel, this.rainLevel);\n",
     "      return eagler.oneclient.WorldOverrides.rain(this.isClientSide(), Mth.lerp(a, this.oRainLevel, this.rainLevel));\n", 1),
    ("net/minecraft/world/level/Level.java", "weather changer (thunder)",
     "      return Mth.lerp(a, this.oThunderLevel, this.thunderLevel) * this.getRainLevel(a);\n",
     "      return eagler.oneclient.WorldOverrides.thunder(this.isClientSide(), Mth.lerp(a, this.oThunderLevel, this.thunderLevel)) * this.getRainLevel(a);\n", 1),
    # ---------------------------------------------------------------- HUD
    ("net/minecraft/client/gui/Hud.java", "HUD elements",
     "            this.extractBossOverlay(graphics, deltaTracker);\n"
     "         }\n",
     "            this.extractBossOverlay(graphics, deltaTracker);\n"
     "            eagler.oneclient.OneClientHooks.onHud(graphics, deltaTracker);\n"
     "         }\n", 1),
    ("net/minecraft/client/gui/Hud.java", "custom crosshair",
     "   private void extractCrosshair(final GuiGraphicsExtractor graphics, final DeltaTracker deltaTracker) {\n",
     "   private void extractCrosshair(final GuiGraphicsExtractor graphics, final DeltaTracker deltaTracker) {\n"
     "      if (eagler.oneclient.OneClientHooks.onCrosshair(graphics)) {\n"
     "         return;\n"
     "      }\n\n", 1),
    ("net/minecraft/client/gui/Hud.java", "potion HUD replaces vanilla icons",
     "   private void extractEffects(final GuiGraphicsExtractor graphics, final DeltaTracker deltaTracker) {\n",
     "   private void extractEffects(final GuiGraphicsExtractor graphics, final DeltaTracker deltaTracker) {\n"
     "      if (eagler.oneclient.OneClientHooks.hideVanillaEffects()) {\n"
     "         return;\n"
     "      }\n\n", 1),
    ("net/minecraft/client/gui/components/ChatComponent.java", "chat timestamps",
     "      GuiMessage message = new GuiMessage(this.minecraft.gui.hud.getGuiTicks(), contents, signature, source, tag);\n",
     "      GuiMessage message = new GuiMessage(\n"
     "         this.minecraft.gui.hud.getGuiTicks(), eagler.oneclient.OneClientHooks.chatMessage(oneclientContents), signature, source, tag\n"
     "      );\n", 1),
]


def copy_tree(src: pathlib.Path, dst: pathlib.Path) -> int:
    n = 0
    for f in src.rglob("*"):
        if f.is_file():
            out = dst / f.relative_to(src)
            out.parent.mkdir(parents=True, exist_ok=True)
            shutil.copy2(f, out)
            n += 1
    return n


def main() -> int:
    if len(sys.argv) != 2:
        print(__doc__)
        return 2
    ws = pathlib.Path(sys.argv[1]).resolve()
    java_root = ws / "game/src/main/java"
    res_root = ws / "game/src/main/resources"
    if not java_root.is_dir():
        print(f"error: {java_root} not found (is this an Eaglercraft 26.2 workspace?)", file=sys.stderr)
        return 1

    n_java = copy_tree(CLIENT / "java", java_root)
    n_res = copy_tree(CLIENT / "resources", res_root)
    print(f"copied {n_java} OneClient source files and {n_res} resources")

    by_file = {}
    for rel, desc, old, new, count in EDITS:
        by_file.setdefault(rel, []).append((desc, old, new, count))

    failures = 0
    for rel, edits in by_file.items():
        path = java_root / rel
        if not path.is_file():
            print(f"FAIL {rel}: file not found", file=sys.stderr)
            failures += 1
            continue
        text = path.read_text(encoding="utf-8")
        changed = False
        for desc, old, new, count in edits:
            if new in text and old not in text.replace(new, ""):
                print(f"skip {rel}: {desc} (already applied)")
                continue
            found = text.count(old)
            if found != count:
                print(f"FAIL {rel}: {desc}: anchor found {found} times, expected {count}", file=sys.stderr)
                failures += 1
                continue
            text = text.replace(old, new)
            changed = True
            print(f"ok   {rel}: {desc}")
        if changed:
            path.write_text(text, encoding="utf-8")

    if failures:
        print(f"{failures} hook(s) could not be applied", file=sys.stderr)
        return 1
    import subprocess
    subprocess.run([sys.executable, str(CLIENT / "compiler" / "apply_compiler.py"), str(ws)], check=True)
    print("OneClient hooks applied")
    return 0


if __name__ == "__main__":
    sys.exit(main())
