# Rzan Client (Fabric, Minecraft 1.21.11)

Keys (change in Controls > Rzan Client): Right Shift = menu, hold Left Alt = freelook, J = show today's profit for 6 s.

Modules (all toggle in the menu): freelook, FPS counter (draggable), auto FPS boost, FPS cap when unfocused,
money tracker (parses chat lines like "Name paid you $1.5K", daily total resets at midnight, regex editable in
`.minecraft/config/rzanclient.json` under `moneyRegex`).

Build: push to GitHub, Actions builds it, jar is in the run's Artifacts. Or `./gradlew build` (Java 21+).
NOT compiled yet - if the build fails, send the error log.

## Added in part 2
Block overlay (blue fill on targeted block), blue sky (best-effort mixin, silently skipped if the method differs),
chat grid (grid behind chat while the chat box is open), bundled Rzan texture pack with a menu toggle.
Each is its own file (BlockOverlay, mixin/Sky*Mixin, ChatGrid, PackToggle): if one fails to compile, delete that file
and the lines that reference it.
