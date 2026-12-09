#!/usr/bin/env python3
from pathlib import Path
src=Path("app/src/main/java/com/demo/boldneticons/Hook.java").read_text()
provider=Path("app/src/main/java/com/demo/boldneticons/ConfigProvider.java").read_text()
ui=Path("app/src/main/java/com/demo/boldneticons/MainActivity.java").read_text()
catalog=Path("app/src/main/java/com/demo/boldneticons/IconCatalog.java").read_text()
assert '"onDraw"' not in src and '"layout",int.class' not in src
assert src.count('setLayoutParams(')==1 and 'setImageDrawable"' not in src and 'setImageResource"' not in src
assert 'parent.getOrientation()!=android.widget.LinearLayout.HORIZONTAL' in src
assert 'lp.weight!=0f||lp.width<=0' in src
assert 'if(centerLabels)for(int typeId:typeViewIds)' in src
assert 'DataIconGeometry.centered(w,h,ink.width(),ink.height()' in src
assert 'if(!fan&&targetId==from&&!hideArrows&&!dynamic)continue;' in src
assert 'installSizeHook' not in src and 'wideIcons' not in src
assert 'config.getBoolean("ecoMode",true)' in src
assert '!p.getBoolean("compatibility46",false)' in provider
assert 'boolean visibilityHook=!ecoMode&&hideArrows' in src
assert 'Bitmap nativeImage=rendered.get(renderKey)' in src
assert 'if(!"roaming".equals(other))' in src
assert 'if(!choices.contains(dst))continue;' in src
assert 'FreePack.migrate(dst)' in src
assert 'IconCatalog.SYSTEMUI.equals(p.processName)' in src
assert 'store.discover(' not in src and 'IconCatalog.discover(' not in src
assert 'selectedByGroup.get(targetGroup)' in src
assert 'ss=2' in src and 'state.newDrawable(res).mutate()' in src
assert 'attachHook.unhook()' in src
assert 'previews.getQueue().clear()' in ui and 'allowCoreThreadTimeOut(true)' in ui
assert 'StatusIconPolicy.protectedIcon(src)' in src
assert 'StatusIconPolicy.standaloneData(src)' in src
assert 'StatusIconPolicy.standaloneTraffic(n)' in catalog
assert 'fitStock(nativeImage,ink,w,h,slot,reserve)' in src
assert 'Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888)' in src
assert 'v.setScaleX(0f);v.setScaleY(0f)' in src
assert 'v instanceof android.widget.ImageView' in src
assert 'if("roaming".equals(group))continue;' in src
radio=Path("app/src/main/java/com/demo/boldneticons/N78Monitor.java").read_text()
assert 'requestCellInfoUpdate(' not in radio and 'getAllCellInfo(' not in radio
assert 'postDelayed(expiry,' in radio and 'removeCallbacks(expiry)' in radio
assert 'registerTelephonyCallback' in radio and 'unregisterTelephonyCallback' in radio
assert 'list.size()==1' in radio
assert 'boolean smartRequested=config.getBoolean("smartN78",false)' in src
assert 'boolean forceAdvanced=!smartRequested' in src
assert 'new N78Drawable.State' in src
assert 'DisplayInfoListener' in radio and 'getNetworkRegistrationInfoList()' in radio
assert 'recordLoss()' in radio and 'setAccessible(' not in radio
assert 'getServiceState()' not in radio
assert 'DataIconGeometry.commonWidth(' not in src
assert 'DataIconGeometry.centered(w,h,advancedInk.width(),advancedInk.height()' in src
drawable=Path("app/src/main/java/com/demo/boldneticons/N78Drawable.java").read_text()
assert 'view.getDrawable()==this' in drawable and 'view.setImageDrawable(replacement)' in drawable
assert 'allocatedAdvanced?advanced:normal' in drawable
assert '((N78Drawable)d).refresh(next)' in radio
assert 'geometry=4.8.1' in src
assert 'new N78Monitor(context,config.getBoolean("freePccRange",false))' in src
assert 'getter(PhysicalChannelConfig.class,"getFrequencyRange")' in radio
assert 'boolean nextHigh=nr&&allHigh&&!other&&!narrow' in radio
assert 'N78Policy.revokePcc(' in radio
assert 'if(regAt>=0)deadline=' in radio
assert 'views.remove(d)' not in radio
assert 'state.monitor.isN78Active()' in drawable
assert 'invalidateOlder(now)' in radio
assert 'N78Policy.deadline(' in radio
assert 'freeRangeFallback=new CheckBox' not in ui
assert 'Bitmap stock=' not in src  # prevent collision with boolean stock in applyIfReady
policy=Path("app/src/main/java/com/demo/boldneticons/N78Policy.java").read_text()
assert 'PHYSICAL_MAX_AGE_MS' not in radio and 'PHYSICAL_MAX_AGE_MS' not in policy
assert 'case PCC_RANGE_INFERRED:return physicalAt+INFERRED_MAX_AGE_MS;' in policy
assert 'case PCC_CONFIRMED:return UNTIL_NEXT_EVENT;' in policy
assert 'if(decision==N78Policy.PCC_RANGE_INFERRED)deadline=' in radio
assert 'boolean p=current(now,physicalAt,lossAt)' in policy
assert 'if(cellAt>=0)deadline=' in radio and 'if(regAt>=0)deadline=' in radio
print("4.9.10 explicit PCC persistence, bounded inference and legacy geometry guards passed")
