# SKUPPS JUMP !

SKUPPS JUMP ! is a black-and-white arcade platformer for Windows with a 16-bit-era pixel-art style. The playtest has five levels, from Signal Tower to Echo Core. Jump over patrol robots and collect every chip to activate each antenna. You have three lives for the run, and your remaining lives and score carry across levels.

## Install and play

1. [Download the five-level Windows x64 playtest installer](https://github.com/SkuppaCodes112/jump-man/releases/download/v0.1.6-playtest/SKUPPS-JUMP-0.1.6-Playtest-Windows-x64.exe). Java is included.
2. Open **SKUPPS-JUMP-0.1.6-Playtest-Windows-x64.exe** and follow the setup prompts.
3. Open **SKUPPS JUMP !** from the Windows Start menu and press **Enter** to watch the intro. Press **Esc** to skip it.

Skupps tunes to 13.7 FM looking for jazz and gets pulled through a portal into the radio. Collect signal chips and reach the antennas to tune your way home.

Collect three chips and reach the antenna in Signal Tower. Press **Enter** on the level-clear screen to start Relay Works, where you’ll jump across gaps and collect four chips.

Clear Relay Works to reach Steam Shaft. When a vent gives a warning puff, wait for the steam to stop before crossing.

Static Yard adds spikes and cracked platforms. Jump over the spikes and move off a cracked platform before it drops. Echo Core gives you less time on its cracked platform and combines it with steam and faster patrols.

### Controls

| Key | Action |
| --- | --- |
| Left / Right or A / D | Move |
| Up / Down or W / S | Climb at a ladder |
| Space | Jump |
| Esc or P | Pause or resume |
| Enter | Start, continue to the next level, resume, or play again |
| R | Restart |

### Static Yard playtest

![Skupps jumps over spikes, then leaves a cracked platform as it falls in Static Yard](docs/skupps-static-yard-playtest.gif)

[Try the five-level playtest](https://github.com/SkuppaCodes112/jump-man/releases/tag/v0.1.6-playtest)

### Radio portal preview

![Skupps tunes to 13.7 FM and tumbles into a portal that opens above the radio](docs/skupps-radio-portal.gif)

### Gameplay preview

![Jump Man v0.1.3 gameplay showing the runner jump over patrol robots, climb ladders, and cross Steam Shaft](docs/jump-man-v0.1.3-gameplay.gif)

### Screenshots

**Signal Tower**

![Jump Man gameplay showing ladders, patrol robots, and the player on the second deck](docs/jump-man-gameplay.png)

**Relay Works**

![Relay Works gameplay showing two gaps in the platforms, four signal chips, and the antenna](docs/relay-works-gameplay.png)

## Play in IntelliJ IDEA

1. Choose **File → Open**, select `pom.xml`, and open it as a project.
2. Set **Project SDK** to JDK 21 or later under **File → Project Structure → Project**. Temurin 25 works with this project.
3. Open `src/main/java/jumpman/Main.java` and click the green triangle next to `main`.
4. Press **Enter** to watch Skupps tune to 13.7 FM and get pulled into the radio. Use **Enter** or **Space** to advance, or press **Esc** to skip to the game.

## Build a Windows executable

Open PowerShell in the project folder. Use a Windows JDK with `javac`, `jar`, and `jpackage` on `PATH`.

```powershell
.\build-windows.ps1
```

The script prints the location of `SKUPPS JUMP !.exe`. The first build goes in `build/windows/SKUPPS JUMP !/`. Later builds use timestamped folders under `build/windows/`. Keep the whole `SKUPPS JUMP !` folder together when moving or sharing the game. It contains the bundled Java runtime.

To build a single installer file as well, put [WiX](https://docs.firegiant.com/wix/using-wix/) on `PATH`. If you use WiX 5, install its Util extension once. The commands below show the setup tested with WiX 5.0.2.

```powershell
dotnet tool install --global wix --version 5.0.2
wix extension add --global WixToolset.Util.wixext/5.0.2
```

Then build the installer. It bundles the game and its Java runtime.

```powershell
.\build-windows.ps1 -Installer
```

## Make your first change

Open `Game.java` and try changing `JUMP_SPEED` from `3.90` to `3.80`. Run the game again and jump over the first robot to feel the difference. `Level.java` holds the layouts and patrol routes. `Game.java` handles scoring and collision rules. `PixelArt.java` draws the sprites and the screen. `GamePanel.java` handles keyboard input and updates the game.

After editing, review and save your change in Git. Run `git push` once your GitHub repository is connected.

```powershell
git diff
git add src/main/java/jumpman/Game.java
git commit -m "Adjust Jump Man jump height"
git push
```
