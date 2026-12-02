#!/usr/bin/env python3
from pathlib import Path
src=Path("app/src/main/java/com/demo/boldneticons/Hook.java").read_text()
assert '"onDraw"' not in src and '"layout",int.class' not in src
assert 'mobileTree(' not in src and 'input.getPixel(' not in src
assert 'if(!ecoMode){' in src
assert 'config.getBoolean("ecoMode",true)' in src
assert 'if(!typeViewIds.contains(v.getId()))return;' in src
assert 'Bitmap nativeImage=rendered.get(renderKey)' in src
assert 'Bitmap fitted=nativeImage;' in src
assert 'if(!"roaming".equals(other))' in src
assert 'if(!allowed.contains(dst))continue;' in src
assert 'FreePack.migrate(dst)' in src
assert 'IconCatalog.SYSTEMUI.equals(p.processName)' in src
print("4.2 static regression checks passed; runtime energy consumption requires device measurements")
