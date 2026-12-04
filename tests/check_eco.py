#!/usr/bin/env python3
from pathlib import Path
src=Path("app/src/main/java/com/demo/boldneticons/Hook.java").read_text()
provider=Path("app/src/main/java/com/demo/boldneticons/ConfigProvider.java").read_text()
ui=Path("app/src/main/java/com/demo/boldneticons/MainActivity.java").read_text()
assert '"onDraw"' not in src and '"layout",int.class' not in src
assert 'mobileTree(' not in src and 'input.getPixel(' not in src
assert 'if(!ecoMode){' in src
assert 'config.getBoolean("ecoMode",true)' in src
assert '!p.getBoolean("compatibility46",false)' in provider
assert 'if(!typeViewIds.contains(v.getId()))return;' in src
assert 'Bitmap nativeImage=rendered.get(renderKey)' in src
assert 'Bitmap fitted=nativeImage;' in src
assert 'if(!"roaming".equals(other))' in src
assert 'if(!choices.contains(dst))continue;' in src
assert 'FreePack.migrate(dst)' in src
assert 'IconCatalog.SYSTEMUI.equals(p.processName)' in src
assert 'store.discover(' not in src and 'IconCatalog.discover(' not in src
assert 'selectedByGroup.get(targetGroup)' in src
assert 'ss=2' in src and 'deviceBitmap(fitted,ss,densityDpi,deviceBitmaps)' in src
assert 'state.newDrawable(res).mutate()' in src
assert 'if(!ecoMode)wideIcons.add(image)' in src
assert 'attachHook.unhook()' in src
assert 'previews.getQueue().clear()' in ui and 'allowCoreThreadTimeOut(true)' in ui
assert 'previewActive=false' in ui
print("4.6 static regression guards passed; energy savings need device measurements")
