# Qawam 3D (قوام 3D)

## Design Rationale (Community & UX Research Synthesis)
- **Gym-Floor Visual Ergonomics:** Based on UX findings across Strong, Hevy, Fitbod, and Reddit (`r/fitness`, `r/bodyweightfitness`), pure `#000000` causes OLED smearing and harsh glare in dim gyms, while purple-cyan neon gradients feel cluttered. Qawam 3D uses matte charcoal-slate surfaces (`#111317`, `#191C22`, `#22262E`), crisp off-white typography (`#F2F4F7`), and a restrained Volt Lime (`#C8F135`) + Ember (`#FF6B35`) accent system.
- **Anti-Boredom Active Logging:** Fast set-by-set steppers (`48.dp+` touch targets), `tabular-nums` (`JetBrains Mono` with `tnum`) for weights/reps/clocks so numbers never jitter, auto-starting rest countdown with audio/haptic cues, and zero social/marketing clutter during active sets.
- **Equipment-First Constraint Engine:** Inspired by Fitbod's equipment inventory model, every ready-made plan and BYO-API AI prompt filters against the user's active Home/Gym profile with 1-tap swaps.

## Swapping the Procedural 3D Rig for Production GLB/FBX Assets
1. **`BodyTwin3DEngine.kt` & `ThreeDBodyViewport.kt`** currently implement an offline procedural 17-joint articulated rig + shaded volumetric segments with a Wireframe/Solid toggle so the app works immediately out of the box with zero external downloads.
2. To upgrade to production `.glb` / `.gltf` assets (converted from Mixamo/Blender `.fbx`):
   - Add Google **Filament** / **SceneView** (`io.github.sceneview:sceneview`) to `app/build.gradle.kts`.
   - Map `ExerciseCatalog.all[].animationKey` (`AnimationKey` enum) to GLB animation clip names.
   - Replace the `Canvas` inside `ThreeDBodyViewport.kt` with a `SceneView` / `Filament` surface driven by `BodyProfile` morph targets (`heightCm`, `weightKg`, `muscleFactor`, `fatFactor`) without changing any ViewModel, Room, or Catalog contracts.
