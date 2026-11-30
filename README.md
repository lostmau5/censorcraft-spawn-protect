# CensorCraft for Paper

Paper port of [CensorCraft](https://github.com/FreshSupaSulley/CensorCraft) (MIT). Players are punished for
speaking (or typing) forbidden words. Instead of every client transcribing its own mic, **the server transcribes
voice chat audio itself** using Simple Voice Chat's server API and whisper.cpp.

## Requirements
- Paper 1.21.x, Java 21
- [Simple Voice Chat](https://modrinth.com/plugin/simple-voice-chat) **plugin** on the server, and the voice chat mod on each client
  (players do not need CensorCraft installed)
- A CPU that can keep up: every speaking player is transcribed on the server

## Build
```
gradle shadowJar        # needs JDK 21 and internet access to Paper's and Simple Voice Chat's Maven repos
```
The plugin jar is `build/libs/CensorCraftPaper-1.0.0.jar`. Drop it in `plugins/`.
If Gradle can't resolve `voicechat-api:2.5.0`, change that version in `build.gradle` to match your Simple Voice Chat release.

## Use
1. Start the server once; the Whisper model (`base.en`) downloads to `plugins/CensorCraft/models/`.
2. Edit `plugins/CensorCraft/config.yml`: set taboos and enable the punishments you want, then `/censorcraft reload`.
3. Test without a microphone: `/censorcraft simulate <player> boom`

Commands (`censorcraft.admin`): `enable`, `disable`, `reload`, `status`, `simulate`.
Permission `censorcraft.exempt` makes a player immune.

## Differences from the Forge mod
- Transcription runs on the server (shared model, worker pool) rather than on each client.
- `crash` (closes the client) can't be done from a server, so it's replaced by `kick`.
- Not ported: the client HUD / config screen, per-client model downloads, and the Forge plugin/event API.
- `commands` punishments run from the console as `execute as <player> at <player> run <cmd>`.
- `delete` matches Material names (e.g. "oak log") instead of translated block names.

## Tuning
- Lag or "queue is full" warnings: use a smaller model (`tiny.en`), lower `workers`, or raise `chunk_seconds`.
- Words missed at chunk edges: raise `overlap_seconds`.
- False positives from noise: raise `transcription.vad.threshold`.

## Privacy
Players' voice is transcribed on your server (audio is not saved to disk). Let your players know.

## Build without installing anything (GitHub Actions)
Push this folder to a GitHub repo (including the `.github` folder). The "Build plugin" workflow runs automatically;
open the Actions tab, click the latest run, and download the `CensorCraftPaper` artifact (a zip containing the jar).
