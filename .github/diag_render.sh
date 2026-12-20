#!/bin/bash
# Diagnose: welche Render-Schnittstellen gibt es in dieser Minecraft-/Fabric-Version?
pickjar() {
  local j
  echo "jars:" >&2; find ~/.gradle mod26/.gradle -name "minecraft-*merged*.jar" ! -name "*sources*" 2>/dev/null >&2
  j=$(find ~/.gradle mod26/.gradle -name "minecraft-merged-deobf-*$1*.jar" ! -name "*sources*" 2>/dev/null | head -1)
  [ -z "$j" ] && j=$(find ~/.gradle mod26/.gradle -name "minecraft-merged-deobf-*.jar" ! -name "*sources*" 2>/dev/null | head -1)
  [ -z "$j" ] && j=$(find ~/.gradle -name "minecraft-*merged*$1*.jar" ! -name "*sources*" 2>/dev/null | head -1)
  [ -z "$j" ] && j=$(find ~/.gradle -name "minecraft-*merged*.jar" ! -name "*sources*" 2>/dev/null | head -1)
  echo "$j"
}
echo "=====R6 $1"
for FR in $(find ~/.gradle -name "fabric-rendering-v1*.jar" ! -name "*sources*" 2>/dev/null | head -2); do
  echo "## jar $FR"
  unzip -Z1 "$FR" | grep -E "^net/fabricmc/fabric/api/client/rendering/v1/.*\.class$" | grep -v '\$' | head -60
  for c in $(unzip -Z1 "$FR" | grep -E "(Level|World)Render(Events|Context|State)[^/]*\.class$" | grep -v '\$[0-9]' | sed 's/\.class$//;s#/#.#g' | head -12); do
    echo "## $c"; javap -p -cp "$FR" "$c" 2>&1 | cut -c1-220 | head -40
  done
done
J=$(pickjar "$1")
echo "## mc $J"
for c in $(unzip -Z1 "$J" | grep -E "^net/minecraft/client/(renderer/(ShapeRenderer|LevelRenderer|rendertype/RenderTypes|RenderType|OutlineBufferSource|MultiBufferSource)|render/(VertexRendering|WorldRenderer|RenderLayer))\.class$" | sed 's/\.class$//;s#/#.#g'); do
  echo "## $c"; javap -p -cp "$J" "$c" 2>&1 | grep -iE "outline|line|shape|renderBlockOutline|submit|extract|bufferSource|static .*RenderType|static .*RenderLayer" | cut -c1-230 | head -24
done
unzip -Z1 "$J" | grep -iE "client/renderer/(state/)?.*(Outline|BlockOutline|Level)RenderState|client/renderer/.*Collector|SubmitNodeCollector|OrderedSubmit" | head -12
echo "=====ENDR6"
# --- Teil 2: genaue Namen ---
echo "=====R7 $1"
for FR in $(find ~/.gradle -name "fabric-rendering-v1*.jar" ! -name "*sources*" 2>/dev/null | head -1); do
  for c in net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents net.fabricmc.fabric.api.client.rendering.v1.level.LevelTerrainRenderContext net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionContext net.fabricmc.fabric.api.client.rendering.v1.world.WorldTerrainRenderContext net.fabricmc.fabric.api.client.rendering.v1.world.WorldExtractionContext; do
    echo "## $c"; javap -p -cp "$FR" "$c" 2>&1 | grep -E "public (static final|abstract|default)" | cut -c1-230 | head -20
  done
done
J=$(pickjar "$1")
for c in net.minecraft.client.Camera net.minecraft.client.renderer.state.level.BlockOutlineRenderState net.minecraft.client.renderer.state.level.CameraRenderState net.minecraft.client.renderer.rendertype.RenderTypes net.minecraft.client.renderer.MultiBufferSource\$BufferSource; do
  echo "## $c"; javap -p -cp "$J" "$c" 2>&1 | grep -iE "position|pos\(|pos;|shape|lines|endBatch|getBuffer|rror|not found|(x|y|z)\(" | cut -c1-230 | head -16
done
for c in net.minecraft.client.renderer.entity.player.AvatarRenderer net.minecraft.client.renderer.entity.EntityRenderer net.minecraft.client.renderer.entity.LivingEntityRenderer net.minecraft.client.renderer.entity.state.AvatarRenderState net.minecraft.client.renderer.entity.state.EntityRenderState; do
  echo "## $c"; javap -p -cp "$J" "$c" 2>&1 | grep -iE "nameTag|nametag|label|displayName|scoreText|shouldShowName|rror|not found" | cut -c1-230 | head -14
done
echo "=====ENDR7"
echo "=====R8 $1"
J=$(pickjar "$1")
echo "## jar $J"
for c in $(unzip -Z1 "$J" | grep -E "^net/minecraft/(gizmos/.*|client/renderer/(ShapeRenderer|rendertype/RenderTypes|rendertype/RenderType)|client/Camera)\.class$" | grep -v '\$' | sed 's/\.class$//;s#/#.#g' | head -20); do
  echo "## $c"; javap -p -cp "$J" "$c" 2>&1 | grep -E "public" | cut -c1-200 | head -18
done
unzip -Z1 "$J" | grep -iE "gizmo" | head -30
for c in net.minecraft.gizmos.Gizmos net.minecraft.gizmos.GizmoStyle net.minecraft.gizmos.GizmoProperties net.minecraft.gizmos.GizmoCollector; do
  echo "## $c"; javap -p -cp "$J" "$c" 2>&1 | grep -E "public|rror" | cut -c1-220 | head -30
done
echo "=====ENDR8"
echo "=====R9 $1"
Y=$(find ~/.gradle -name "minecraft-merged-1.21.11-*yarn*.jar" ! -name "*sources*" 2>/dev/null | head -1)
echo "## yarn $Y"
if [ -n "$Y" ]; then
  for c in net.minecraft.client.render.RenderLayers net.minecraft.client.render.RenderLayer net.minecraft.client.render.VertexRendering; do
    echo "## $c"; javap -p -cp "$Y" "$c" 2>&1 | grep -iE "line|drawOutline|rror" | cut -c1-200 | head -12
  done
fi
echo "=====ENDR9"
echo "=====R10 $1"
J=""
for c in $(find / -name "*.jar" \( -path "*loom*" -o -path "*minecraft*" \) ! -name "*sources*" 2>/dev/null | head -200); do
  if unzip -Z1 "$c" 2>/dev/null | grep -q "^net/minecraft/client/render/entity/PlayerEntityRenderer.class$"; then J="$c"; break; fi
done
echo "named jar: $J"
for c in net.minecraft.client.render.entity.PlayerEntityRenderer net.minecraft.client.render.entity.EntityRenderer net.minecraft.client.render.entity.LivingEntityRenderer net.minecraft.client.render.entity.state.EntityRenderState net.minecraft.client.render.entity.state.PlayerEntityRenderState; do
  echo "## $c"; javap -p -cp "$J" "$c" 2>&1 | grep -iE "label|displayName|nameLabel|updateRenderState|hasLabel|renderLabel|rror|not found" | cut -c1-260 | head -16
done
echo "=====ENDR10"
echo "=====R11 $1"
J=$(pickjar "$1")
for c in net.minecraft.client.gui.screens.Screen net.minecraft.client.input.MouseButtonEvent net.minecraft.client.input.MouseButtonInfo net.minecraft.client.gui.GuiGraphicsExtractor net.minecraft.client.MouseHandler net.minecraft.client.gui.components.events.AbstractContainerEventHandler net.minecraft.client.gui.components.events.GuiEventListener; do
  echo "## $c"; javap -p -cp "$J" "$c" 2>&1 | grep -iE "mouse|click|release|drag|scroll|rror|not found|double|double |x\(|y\(|button|scale" | cut -c1-230 | head -24
done
echo "=====ENDR11"
echo "=====MIXVERIFY $1"
for d in mod26/src mod/src; do [ -d "$d" ] && python3 .github/verify_mixins.py "$d" 2>&1 | head -80; done
echo "=====ENDMIXVERIFY"
echo "=====R12 $1"
J=$(pickjar "$1")
for c in net.minecraft.gizmos.Gizmos net.minecraft.gizmos.GizmoCollector net.minecraft.gizmos.GizmoStyle net.minecraft.client.renderer.LevelRenderer net.minecraft.client.renderer.gizmos.DrawableGizmoPrimitives net.minecraft.client.renderer.GameRenderer; do
  echo "## $c"; javap -p -cp "$J" "$c" 2>&1 | grep -iE "gizmo|collector|withCollector|class |rror|not found" | cut -c1-240 | head -30
done
FA=$(find / -name "fabric-rendering-v1*.jar" ! -name "*sources*" 2>/dev/null | head -1)
echo "fabric-rendering: $FA"
for c in $(unzip -Z1 "$FA" 2>/dev/null | grep -E "client/rendering/v1/level/.*\.class$" | sed 's/\.class$//;s#/#.#g' | grep -v '\$' | head -12); do echo "## $c"; javap -p -cp "$FA" "$c" 2>&1 | grep -E "\(|;" | cut -c1-220 | head -16; done
echo "=====ENDR12"
