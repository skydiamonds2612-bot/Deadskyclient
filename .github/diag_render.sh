#!/bin/bash
# Diagnose: welche Render-Schnittstellen gibt es in dieser Minecraft-/Fabric-Version?
echo "=====R6 $1"
for FR in $(find ~/.gradle -name "fabric-rendering-v1*.jar" ! -name "*sources*" 2>/dev/null | head -2); do
  echo "## jar $FR"
  unzip -Z1 "$FR" | grep -E "^net/fabricmc/fabric/api/client/rendering/v1/.*\.class$" | grep -v '\$' | head -60
  for c in $(unzip -Z1 "$FR" | grep -E "(Level|World)Render(Events|Context|State)[^/]*\.class$" | grep -v '\$[0-9]' | sed 's/\.class$//;s#/#.#g' | head -12); do
    echo "## $c"; javap -p -cp "$FR" "$c" 2>&1 | cut -c1-220 | head -40
  done
done
J=$(find ~/.gradle -name "minecraft-*merged*.jar" ! -name "*sources*" 2>/dev/null | head -1)
echo "## mc $J"
for c in $(unzip -Z1 "$J" | grep -E "^net/minecraft/client/(renderer/(ShapeRenderer|LevelRenderer|rendertype/RenderTypes|RenderType|OutlineBufferSource|MultiBufferSource)|render/(VertexRendering|WorldRenderer|RenderLayer))\.class$" | sed 's/\.class$//;s#/#.#g'); do
  echo "## $c"; javap -p -cp "$J" "$c" 2>&1 | grep -iE "outline|line|shape|renderBlockOutline|submit|extract|bufferSource|static .*RenderType|static .*RenderLayer" | cut -c1-230 | head -24
done
unzip -Z1 "$J" | grep -iE "client/renderer/(state/)?.*(Outline|BlockOutline|Level)RenderState|client/renderer/.*Collector|SubmitNodeCollector|OrderedSubmit" | head -12
echo "=====ENDR6"
