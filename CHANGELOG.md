# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Changed

- Raised the minimum Fabric Loader version to 0.19.5
- Each hitbox type's settings other than Override General are grayed out while hitboxes are off (General's stay hidden), its visual settings are grayed out while its Show Condition is Never, and Show Grounded Arrows is grayed out while arrows are never shown

### Fixed

- An unknown Show Condition, Blend Mode, Line Style, or 2D Shape in the config file no longer makes hitboxes disappear or breaks the preview
- Hitboxes with the Held show condition no longer stay visible or disappear too early after the system clock changes
- Leaving a world or changing dimensions no longer keeps the old world in memory

## [1.5.1] - 2026-12-24

### Added

- Added a Held show condition that shows hitboxes while you hold chosen items

### Changed

- Line thickness sliders now go down to 1 pixel
- Slightly improved hitbox rendering performance

### Fixed

- Fixed Draw Over Entity turning off next to nearby blocks

## [1.5.0] - 2026-12-20

### Added

- Added Blend Modes
- Added Screen-Space hitbox rendering
- Added Corners Only to Line Style, in both 2D and 3D
- Added separate settings for Ender Pearls, Snowballs, Eggs, and Wind Charges
- Added a live preview
- Added support for Minecraft 26.4.1

### Changed

- Updated to OneConfig 1.12.1

## [1.4.8] - 2026-12-16

### Changed

- Improved hitbox rendering performance
- After-hit color now defaults to green
- Clarified the hover color setting (#29)

### Fixed

- Fixed hitboxes looking wrong with Cera shaders
- Fixed an empty END_CRYSTAL option showing on 1.8.9 (#64)

## [1.4.7] - 2026-12-16

### Changed

- F3+B now hides and shows hitboxes with default settings, like vanilla
- Hovered hitboxes are now red by default
- Clarified settings text

### Fixed

- Fixed hovered entity detection on 1.8.9
- Fixed hitboxes not matching vanilla's depth offset
- Fixed transparent hitbox parts hiding things behind them
- Fixed hitboxes not showing with Iris shaders

## [1.4.6] - 2026-12-09

### Added

- Added support for Minecraft 26.4

### Changed

- Updated to OneConfig 1.11.2

### Removed

- Dropped support for Minecraft 1.21.4–1.21.10

## [1.4.5] - 2026-11-21

### Changed

- Improved performance by reusing block bounds and uniform fog colors

## [1.4.4] - 2026-11-20

### Fixed

- Fixed a crash when Draw Over Entity was enabled and an entity was far from the camera, such as when requeuing on some servers

## [1.4.3] - 2026-11-17

### Changed

- Updated to OneConfig 1.8.0

## [1.4.2] - 2026-11-15

### Fixed

- Fixed hitboxes not being shown with Reduced Debug Info enabled on 1.8.9 (vanilla only hides them on 1.10 and above)

## [1.4.1] - 2026-11-15

### Changed

- Hitboxes are now culled in fog

## [1.4.0] - 2026-11-12

### Changed

- Revamped the config design

## [1.3.9] - 2026-11-05

### Added

- Added a section for End Crystals on relevant versions

## [1.3.8] - 2026-11-02

### Fixed

- Reverted "Fixed hitboxes looking faded out in front of water/glass on 1.8.9" because it crashed the game without Sarcio and didn't properly fix the issue

## [1.3.7] - 2026-10-30

### Fixed

- Fixed Draw Over Entity showing hitboxes through blocks

## [1.3.6] - 2026-10-28

### Fixed

- Fixed thinned hitbox lines dropping out at distance

## [1.3.5] - 2026-10-28

### Added

- Added an option to thin hitbox lines with distance to keep their width consistent

## [1.3.4] - 2026-10-28

### Changed

- Improved performance on 1.21.11 by skipping hitboxes outside the view

## [1.3.3] - 2026-10-26

### Changed

- Updated to OneConfig 1.5.0

### Fixed

- Fixed Draw Over Entity hitboxes flickering and partly disappearing into the entity (#35)
- Fixed hitboxes looking faded out in front of water/glass on 1.8.9

## [1.3.2] - 2026-10-06

### Added

- Re-added the Accurate Hitboxes option on 1.8.9

### Fixed

- Fixed hitbox lines thinning out up close and away from the screen center, which made distant hitboxes look too thick

## [1.3.1] - 2026-10-02

### Added

- Added support for Minecraft 1.8.9 on Ornithe
- Added an option to hide grounded arrow hitboxes (#5)

## [1.3.0] - 2026-09-15

### Added

- Added support for Minecraft 26.3

## [1.2.2] - 2026-09-10

### Fixed

- Fixed the mod not properly accounting for fog (including blindness) and reduced debug info (#30)
- Fixed a crash when drawing very long dashed lines

## [1.2.1] - 2026-08-21

### Fixed

- Fixed a rare crash on 1.21.10–26.1

## [1.2.0] - 2026-08-16

### Added

- Added the ability to customize the hitbox toggle keybind (#24)
- Added an option to keep the hitbox toggle state across restarts
- Added an option to draw hitboxes over the entity (#22)

### Changed

- Marked as incompatible with Combat Hitboxes

## [1.1.4] - 2026-08-09

### Added

- Added a first-party hitbox color API

## [1.1.3] - 2026-08-03

### Changed

- Normal mode now matches vanilla more closely

### Removed

- Removed Proportioned mode

## [1.1.2] - 2026-08-02

### Added

- Added per-i-frame colors (when the player is hit) (#23)
- Added hiding hitboxes with F1 (#10)

### Changed

- Improved performance significantly (#25)

## [1.1.1] - 2026-08-01

### Changed

- Moved the Projectile category before Arrow and Fireball for consistency (no change in priority)

### Fixed

- Fixed some crashes on 1.21.11–26.2

## [1.1.0] - 2026-07-16

### Added

- Initial release for Minecraft 1.21.1–26.2 on Fabric

### Removed

- Dropped support for Minecraft 1.8.9 on Forge

## [1.0.3] - 2024-08-07

### Fixed

- Fixed mob spawner hitbox
- Fixed compatibility with Skytils by changing how hitboxes are checked

## [1.0.2] - 2024-07-24

### Fixed

- Fixed arrows attached to players not rendering as a hitbox

## [1.0.1] - 2024-06-29

### Changed

- Updated the Gradle wrapper

### Fixed

- Fixed lighting and fog

## [1.0.0] - 2024-06-24

### Added

- Initial release
